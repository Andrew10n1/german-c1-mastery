"""Offline baseline on a fresh debug install; all learning actions go through visible UI."""
import json
import re
import sqlite3
import subprocess
import tempfile
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PKG = 'com.aistudio.germanc1.vxmqpl.debug'
OUT = Path('emulator-shots')
OUT.mkdir(exist_ok=True)
DUMP = '/sdcard/sonare-daily-journey.xml'
CTA = ('Jetzt eintauchen', 'Sitzung fortsetzen', 'Sitzung starten', 'Ziel erreicht · weiter üben?')
DOCK = {'Heute', 'Studio', 'Entdecken', 'Bibliothek'}
BEGIN = ('Beginnen',)
DEBRIEF = ('Sitzung geschafft',)
MAIN = ('Weiter zum nächsten Schritt',)


def adb(*args, timeout=20, check=True):
    return subprocess.run(['adb', *map(str, args)], capture_output=True, timeout=timeout, check=check).stdout


def launch():
    adb('shell', 'monkey', '-p', PKG, '-c', 'android.intent.category.LAUNCHER', 1)


def snapshot(stem=None):
    for _ in range(3):
        adb('shell', 'rm', '-f', DUMP)
        adb('shell', 'uiautomator', 'dump', DUMP, timeout=26, check=False)
        xml = adb('exec-out', 'cat', DUMP, check=False)
        try:
            root = ET.fromstring(xml)
        except ET.ParseError:
            time.sleep(1)
            continue
        if stem:
            (OUT / f'{stem}.xml').write_bytes(xml)
            (OUT / f'{stem}.png').write_bytes(adb('exec-out', 'screencap', '-p'))
        return list(root.iter('node'))
    raise AssertionError('Could not inspect current screen')


def label(n):
    return (n.get('text') or n.get('content-desc') or '').strip()


def labels(ns):
    return [label(n) for n in ns if label(n)]


def matching(ns, names):
    names = {x.casefold() for x in names}
    return next((n for n in ns if label(n).casefold() in names and n.get('enabled') == 'true'), None)



def cta(ns):
    # Compose may merge visible subtitle/text into the clickable node.
    for n in ns:
        if n.get('enabled') != 'true':
            continue
        for value in (n.get('text', ''), n.get('content-desc', '')):
            line = value.strip().casefold()
            if any(line == name.casefold() or line.startswith(name.casefold() + sep)
                   for name in CTA for sep in (' ·', '\n', ', ')):
                return n
    return None

def tap(n):
    x0, y0, x1, y1 = map(int, re.findall(r'\d+', n.get('bounds', '')))
    assert x1 > x0 and y1 > y0, 'Target has no visible bounds'
    print('TAP', label(n)[:100], flush=True)
    adb('shell', 'input', 'tap', (x0+x1)//2, (y0+y1)//2)
    time.sleep(1.2)


def scroll(ns, direction):
    _, _, w, h = map(int, re.findall(r'\d+', ns[0].get('bounds', '')))
    y0, y1 = (h * 7 // 10, h * 3 // 10) if direction == 'down' else (h * 3 // 10, h * 7 // 10)
    adb('shell', 'input', 'swipe', w//2, y0, w//2, y1, 390)
    time.sleep(0.7)


def wait(name, predicate, attempts=12):
    for _ in range(attempts):
        ns = snapshot()
        result = predicate(ns)
        # XML leaf nodes have false truthiness despite matching an enabled control.
        if result is True or isinstance(result, ET.Element):
            return snapshot(name)
        time.sleep(1)
    ns = snapshot(name + '-BLOCKED')
    raise AssertionError(f'{name}: {labels(ns)[:35]}')


def home(ns):
    return len(DOCK.intersection(labels(ns))) >= 3


def record_home_path(ns, stem):
    for i in range(5):
        if any('Als Nächstes' in x for x in labels(ns)):
            scroll(ns, 'down')
            ns = snapshot(stem + '-path')
            break
        scroll(ns, 'down')
        ns = snapshot()
    for _ in range(7):
        if cta(ns) is not None:
            break
        scroll(ns, 'up')
        ns = snapshot()
    return snapshot(stem + '-hero')


def open_today(ns):
    for _ in range(6):
        node = cta(ns)
        if node is not None:
            tap(node)
            return
        scroll(ns, 'down')
        ns = snapshot()
    snapshot('today-action-BLOCKED')
    raise AssertionError('No daily study action exposed on Heute')


def dismiss_debrief(ns):
    for _ in range(7):
        node = matching(ns, ('Weiter', 'Zurück zu Heute'))
        if node is not None:
            tap(node)
            return
        scroll(ns, 'down')
        ns = snapshot()
    snapshot('debrief-continue-BLOCKED')
    raise AssertionError('Could not continue from the real debrief')


def cover_signature(ns):
    return [x for x in labels(ns) if x not in {'Zurück', 'Beginnen', 'Sitzung verlassen'}]


def daily_db(stem):
    # Read-only copies on the isolated emulator; never alter Room or preferences.
    with tempfile.TemporaryDirectory() as directory:
        base = 'german_c1_diagnostic.db'
        files = Path(directory)
        for suffix in ('', '-wal'):
            content = adb('exec-out', 'run-as', PKG, 'cat', 'databases/' + base + suffix, check=False)
            if content and (suffix or content.startswith(b'SQLite format 3')):
                (files / (base + suffix)).write_bytes(content)
        assert (files / base).exists(), 'Could not read diagnostic database'
        with sqlite3.connect(files / base) as db:
            result = dict(
                active=[list(row) for row in db.execute('SELECT epochDay, activityCount FROM daily_activity ORDER BY epochDay')],
                progress=[list(row) for row in db.execute('SELECT minutesToday, totalXp FROM controller_config')],
                scored=db.execute('SELECT COUNT(*) FROM learning_observations WHERE isValid=1 AND scorePercent IS NOT NULL').fetchone()[0],
                observations=db.execute('SELECT COUNT(*) FROM learning_observations WHERE isValid=1').fetchone()[0],
            )
    (OUT / f'{stem}.json').write_text(json.dumps(result, indent=2))
    return result


def main():
    launch()
    for _ in range(20):
        ns = snapshot()
        if home(ns):
            break
        action = next((node for name in ('Später', 'Sonare öffnen', 'Beginnen', 'Überspringen', 'Fertig', 'Los', 'Weiter')
                       if (node := matching(ns, (name,))) is not None), None)
        if action is not None:
            tap(action)
        else:
            time.sleep(2)
    ns = record_home_path(wait('01-heute', home), '01')
    before = daily_db('01-progress-before')
    open_today(ns)
    ns = wait('02-initial-cover', lambda nodes: matching(nodes, BEGIN))
    first_cover = cover_signature(ns)
    tap(matching(ns, BEGIN))

    # First baseline pass: never fabricate an answer or count a bare Continue as scored practice.
    # Capture the real beat types and report unresolved practice evidence as a gap.
    moves = []
    for i in range(12):
        ns = snapshot(f'03-beat-{i:02d}')
        if matching(ns, DEBRIEF) is not None:
            break
        action = matching(ns, MAIN)
        if action is None:
            for j in range(3):
                scroll(ns, 'down')
                ns = snapshot(f'03-beat-{i:02d}-scroll-{j}')
                if matching(ns, DEBRIEF) is not None or matching(ns, MAIN) is not None:
                    break
            if matching(ns, DEBRIEF) is not None:
                break
            action = matching(ns, MAIN)
        if action is None:
            raise AssertionError(f'First unresolved lesson action: {labels(ns)[:35]}')
        moves.append(label(action))
        tap(action)
    ns = wait('04-debrief', lambda nodes: matching(nodes, DEBRIEF))
    dismiss_debrief(ns)
    ns = record_home_path(wait('05-heute-after-finish', home), '05')
    after = daily_db('05-progress-after')
    open_today(ns)
    ns = wait('06-next-cover-pre-restart', lambda nodes: matching(nodes, BEGIN))
    next_cover = cover_signature(ns)
    adb('shell', 'am', 'force-stop', PKG)
    assert not adb('shell', 'pidof', PKG, check=False).strip(), 'App process did not stop'
    launch()
    ns = record_home_path(wait('07-heute-cold-restart', home), '07')
    restored = daily_db('07-progress-restored')
    open_today(ns)
    ns = wait('08-next-cover-restored', lambda nodes: matching(nodes, BEGIN))
    cold_cover = cover_signature(ns)
    checks = dict(
        traversed_steps=len(moves),
        durable_progress=after == restored and after != before,
        scored_practice_recorded=after['scored'] > before['scored'],
        next_cover_changed=next_cover != first_cover,
        next_cover_matches_after_restart=cold_cover == next_cover,
        first_cover=first_cover, next_cover=next_cover, restored_cover=cold_cover,
    )
    (OUT / 'journey-checks.json').write_text(json.dumps(checks, ensure_ascii=False, indent=2))
    assert all(checks[k] for k in ('traversed_steps', 'durable_progress', 'scored_practice_recorded',
                                  'next_cover_changed', 'next_cover_matches_after_restart')), checks
    print('Daily journey checks passed; compare next plan content to the debrief before calling the recommendation correct.')


if __name__ == '__main__':
    try:
        main()
    except Exception as error:
        (OUT / 'journey_failure.txt').write_text(str(error))
        raise
