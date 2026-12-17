"""Offline scored study journey on a fresh debug install; all learning actions go through visible UI."""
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
    # A title-cased action (Verdichten) differs from the visually separate
    # uppercase deck stage (VERDICHTEN). Only tap the actual control label.
    names = set(names)
    return next((n for n in ns if label(n) in names and n.get('enabled') == 'true'), None)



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
        if cta(ns) is not None and any(re.match(r'Schritt \d+ von \d+ · ', x, re.I) for x in labels(ns)):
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
    for i in range(10):
        if any(x.casefold() == 'nächste session' for x in labels(ns)):
            snapshot(f'04-debrief-next-focus-{i}')
        node = matching(ns, ('Zurück zu Heute', 'Zurück'))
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
                scored_items=[list(row) for row in db.execute('SELECT observationId,taskType,itemVersion,scorePercent,skillId FROM learning_observations WHERE isValid=1 AND scorePercent IS NOT NULL ORDER BY observationId')],
            )
    (OUT / f'{stem}.json').write_text(json.dumps(result, indent=2))
    return result



def step(ns):
    return next(((int(m[1]), int(m[2])) for text in labels(ns)
                 if (m := re.match(r'Schritt (\d+) von (\d+)', text, re.I))), None)


def require_player(stem):
    return wait(stem, lambda ns: step(ns) is not None and not home(ns) and matching(ns, BEGIN) is None)



def scored_grammar(ns, phase):
    # This is the authored local fallback observed on the exact main device.
    # Require the actual prompt and the exact option to avoid treating generic advancement as an answer.
    prompt = 'Register im Meeting: Jemand unterbricht Sie. Sie möchten Ihren Gedanken beenden und danach auf den Einwand eingehen. Welche Antwort passt?'
    expected_feedback = 'Diese Antwort erkennt den Einwand an, hält den eigenen Gesprächsbeitrag offen und kündigt an, wann Sie darauf eingehen.'
    correct = 'Guter Punkt – lassen Sie mich den Gedanken kurz zu Ende führen, dann gehe ich direkt darauf ein.'
    deck_button = ('Verdichten', 'Falle zeigen', 'Weiter')
    reached_prompt = False
    for stage in range(9):
        for swipe in range(6):
            reached_prompt = reached_prompt or matching(ns, (prompt,)) is not None
            answer = matching(ns, (correct,))
            if answer is not None:
                # The prompt can scroll off the viewport, so keep its last visible frame as well.
                seen_prompt = any(prompt in p.read_text() for p in OUT.glob('03-grammar-*.xml'))
                assert seen_prompt or matching(ns, (prompt,)) is not None, 'Answer appeared without the expected local prompt'
                snapshot(f'03-grammar-{phase}-actual-answer')
                tap(answer)
                daily_db(f'03-grammar-{phase}-immediate-db')
                for k in range(5):
                    ns = snapshot(f'03-grammar-{phase}-feedback-{k}')
                    if any(x.startswith('Richtig · ') and expected_feedback in x for x in labels(ns)):
                        return ns
                    scroll(ns, 'down')
                raise AssertionError(f'Expected visible feedback after a first correct answer: {labels(ns)[:30]}')
            control = matching(ns, deck_button)
            if control is not None and not reached_prompt:
                snapshot(f'03-grammar-stage-{stage}')
                tap(control)
                ns = snapshot(f'03-grammar-post-{stage}')
                break
            scroll(ns, 'down')
            ns = snapshot(f'03-grammar-stage-{stage}-{swipe}')
        else:
            raise AssertionError(f'No actionable grammar checkpoint or deck controls: {labels(ns)[:38]}')
    raise AssertionError('Did not reach the authored grammar checkpoint within nine deck steps')

def bounds_center(node):
    x0, y0, x1, y1 = map(int, re.findall(r'\d+', node.get('bounds', '')))
    assert x1 > x0 and y1 > y0, 'Skip target has no visible bounds'
    return (x0 + x1) // 2, (y0 + y1) // 2


def arm_and_confirm_skip(target, stem):
    x, y = bounds_center(target)
    # Arm and retrieve just the new semantics in one adb call. Do not capture
    # pixels or add a round-trip to remove/read the dump inside the 4 s timer.
    confirmation_path = '/sdcard/sonare-skip-confirmation.xml'
    start = time.monotonic()
    command = (f'rm -f {confirmation_path} && input tap {x} {y} && '
               f'uiautomator dump --compressed {confirmation_path} && cat {confirmation_path}')
    try:
        payload = adb('shell', command, timeout=3.55)
    except subprocess.TimeoutExpired as exc:
        raise AssertionError(f'{stem}: no semantic dump within the skip confirmation window') from exc
    # adb shell can prepend a device warning even when a fresh dump succeeded.
    begin, end = payload.find(b'<?xml'), payload.rfind(b'</hierarchy>')
    assert begin != -1 and end > begin, f'{stem}: no fresh skip confirmation hierarchy'
    root = ET.fromstring(payload[begin:end + len(b'</hierarchy>')])
    confirm = matching(list(root.iter('node')), ('Wirklich überspringen?',))
    assert confirm is not None, f'{stem}: skip was not visibly armed'
    cx, cy = bounds_center(confirm)
    remaining = 3.9 - (time.monotonic() - start)
    assert remaining > 0.15, f'{stem}: confirmation window expired before the verified tap'
    print('TAP visible skip confirmation at its own bounds', flush=True)
    adb('shell', 'input', 'tap', cx, cy, timeout=remaining)


def deliberate_skip(ns, stem, verify_next=True):
    index = step(ns)
    target = matching(ns, ('Überspringen',))
    assert target is not None, f'{stem}: real skip action not visible: {labels(ns)[:30]}'
    arm_and_confirm_skip(target, stem)
    if verify_next:
        return wait(stem + '-advanced', lambda n: step(n) is not None and step(n) != index)
    return wait(stem + '-advanced', lambda n: (step(n) is not None and step(n) != index) or
                matching(n, DEBRIEF) is not None)


def home_signature(stem):
    def recorded(suffix):
        path = OUT / f'{stem}-{suffix}.xml'
        return labels(list(ET.parse(path).iter('node'))) if path.exists() else []
    path_labels, hero_labels = recorded('path'), recorded('hero')
    prefix = 'Als Nächstes: '
    title = next((x[len(prefix):] for x in path_labels if x.startswith(prefix)), '')
    assert title, f'{stem}: no actual next title in the path: {path_labels[:32]}'
    assert title in hero_labels, f'{stem}: title {title!r} not present in the hero: {hero_labels[:32]}'
    hero_step = next((x for x in hero_labels if re.match(r'Schritt \d+ von \d+ · ', x, re.I)), '')
    assert hero_step, f'{stem}: step and activity missing in hero: {hero_labels[:32]}'
    return dict(title=title, step=hero_step)


def stop_and_restart():
    adb('shell', 'am', 'force-stop', PKG)
    assert not adb('shell', 'pidof', PKG, check=False).strip(), 'App process did not stop'
    launch()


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
    fresh = home_signature('01')
    before = daily_db('01-progress-before')
    open_today(ns)
    ns = wait('02-initial-cover', lambda nodes: matching(nodes, BEGIN))
    first_cover = cover_signature(ns)
    tap(matching(ns, BEGIN))
    ns = require_player('03-actual-first-activity')
    assert step(ns)[0] == 1
    ns = scored_grammar(ns, 'first')
    first = daily_db('03-first-accepted-grammar')
    assert sum(item[1] == 'VISUAL_CHECKPOINT' and item[3] == 100 and item[4] == 'PRAGMATICS' for item in first['scored_items'] if item not in before['scored_items']) == 1, first
    adb('shell', 'input', 'keyevent', 4)
    ns = wait('03-reopen-confirm', lambda n: matching(n, ('Verlassen',)))
    stay = matching(ns, ('Weitermachen',))
    assert stay is not None, 'Active Back dialog has no stay choice'
    tap(stay)
    ns = wait('03-reopen-stay', lambda n: step(n) is not None and matching(n, ('Verlassen',)) is None)
    assert step(ns)[0] == 1, 'Staying changed the active step'
    assert daily_db('03-after-stay')['scored_items'] == first['scored_items'], 'Backing out of exit changed evidence'
    adb('shell', 'input', 'keyevent', 4)
    ns = wait('03-reopen-confirm', lambda n: matching(n, ('Verlassen',)))
    tap(matching(ns, ('Verlassen',)))
    ns = record_home_path(wait('03-reopen-home', home), '03-reopen')
    open_today(ns)
    ns = wait('03-reopen-cover', lambda nodes: matching(nodes, BEGIN))
    tap(matching(ns, BEGIN))
    ns = scored_grammar(require_player('03-reopened-exercise'), 'replay')
    replay = daily_db('03-grammar-replay-db')
    assert replay['scored_items'] == first['scored_items'], (first, replay)
    ns = require_player('03-after-grammar')
    if step(ns)[0] == 1:
        cont = matching(ns, MAIN)
        assert cont is not None, 'Scored grammar checkpoint gave no visible way to the next activity'
        tap(cont)
        ns = wait('03-after-grammar-advance', lambda nodes: step(nodes) is not None and step(nodes)[0] == 2)
    assert step(ns)[0] == 2 and step(ns)[1] > 2, f'No room to prove a partial skipped-step resume: {step(ns)}'
    practice = daily_db('03-scored-practice')
    assert any(item[1] == 'VISUAL_CHECKPOINT' and item[3] == 100 and item[4] == 'PRAGMATICS' for item in practice['scored_items'] if item not in before['scored_items']), practice
    ns = deliberate_skip(ns, '03-deliberate-skip')
    expected = step(ns)
    after_skip = daily_db('03-after-skip')
    assert after_skip['scored_items'] == practice['scored_items'], 'Skip changed scored items'

    adb('shell', 'input', 'keyevent', 4)
    ns = wait('04-active-back-confirmation', lambda n: matching(n, ('Verlassen',)))
    tap(matching(ns, ('Verlassen',)))
    ns = record_home_path(wait('04-partial-home', home), '04-partial')
    partial = home_signature('04-partial')
    assert partial['step'].startswith(f'SCHRITT {expected[0]} VON {expected[1]} · ')
    stop_and_restart()
    ns = record_home_path(wait('04-partial-restart-home', home), '04-partial-restart')
    restored_partial = home_signature('04-partial-restart')
    assert restored_partial == partial, (partial, restored_partial)
    assert daily_db('04-partial-restarted-db')['scored_items'] == after_skip['scored_items']
    open_today(ns)
    ns = require_player('04-resumed-active-beat')
    assert step(ns) == expected, (expected, step(ns))

    moves = ['scored local grammar checkpoint', 'deliberate skip']
    for i in range(10):
        if matching(ns, DEBRIEF) is not None or step(ns) is None:
            break
        cont = matching(ns, MAIN)
        if cont is not None:
            tap(cont)
            ns = snapshot(f'04-remaining-{i}-viewed')
            moves.append('viewed only')
        else:
            ns = deliberate_skip(ns, f'04-remaining-{i}-skip', verify_next=False)
            moves.append('deliberate skip')
        time.sleep(1.0)
        ns = snapshot(f'04-remaining-{i}-result')
    ns = wait('04-debrief', lambda nodes: matching(nodes, DEBRIEF))
    debrief_visible = labels(ns)
    debrief_recognized_score = any('eine bewertete aufgabe' in x.casefold() for x in debrief_visible) and any('100 %' in x for x in debrief_visible) and not any('bestwert' in x.casefold() for x in debrief_visible)
    dismiss_debrief(ns)
    debrief_focus = debrief_visible + [text for p in sorted(OUT.glob('04-debrief-next-focus-*.xml')) for text in labels(list(ET.parse(p).iter('node')))]
    next_recommendations = [x.partition('Als Nächstes: ')[2] for x in debrief_focus if x.startswith('Als Nächstes: ')]
    ns = record_home_path(wait('05-heute-after-finish', home), '05')
    next_plan = home_signature('05')
    after = daily_db('05-progress-after')
    open_today(ns)
    ns = wait('06-next-cover-pre-restart', lambda nodes: matching(nodes, BEGIN))
    next_cover = cover_signature(ns)
    stop_and_restart()
    ns = record_home_path(wait('07-heute-cold-restart', home), '07')
    restored = daily_db('07-progress-restored')
    restored_next = home_signature('07')
    open_today(ns)
    ns = wait('08-next-cover-restored', lambda nodes: matching(nodes, BEGIN))
    cold_cover = cover_signature(ns)
    checks = dict(
        moves=moves, first_home=fresh, partial_before_restart=partial, partial_after_restart=restored_partial,
        durable_progress=after == restored and after != before,
        scored_practice_recorded=after['scored'] > before['scored'],
        debrief_recognized_score_after_partial_restart=debrief_recognized_score,
        debrief_top_labels=debrief_visible,
        actual_next_matches_debrief=next_plan['title'] in next_recommendations,
        debrief_next_recommendations=next_recommendations,
        next_cover_changed=next_cover != first_cover,
        next_home_matches_after_restart=restored_next == next_plan,
        next_cover_matches_after_restart=cold_cover == next_cover,
        next_home=next_plan, restored_home=restored_next,
        first_cover=first_cover, next_cover=next_cover, restored_cover=cold_cover,
    )
    (OUT / 'journey-checks.json').write_text(json.dumps(checks, ensure_ascii=False, indent=2))
    assert all(checks[k] for k in ('durable_progress', 'scored_practice_recorded', 'next_cover_changed',
                                  'debrief_recognized_score_after_partial_restart', 'actual_next_matches_debrief', 'next_home_matches_after_restart',
                                  'next_cover_matches_after_restart')), checks
    print('Daily journey checks passed. Read the persisted score record and compare debrief and next plan captures.')


if __name__ == '__main__':
    try:
        main()
    except Exception as error:
        (OUT / 'journey_failure.txt').write_text(str(error))
        raise
