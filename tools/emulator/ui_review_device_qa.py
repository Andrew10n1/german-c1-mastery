"""Synthetic exact-product UI validation. Only named PNGs leave the runner."""
import datetime as dt
import json
import re
import subprocess
import sys
from pathlib import Path

import daily_journey_qa as daily
from cold_reopen_qa import (BOOT_ACTIONS, PKG, adb, checkpoint, clean_and_seed,
                            enter_daily, exact, force_stop, has, home, launch,
                            node_box, progress_action, require, snapshot, step,
                            swipe_real_viewport, tap, wait)

WEEKDAYS = ('Montag', 'Dienstag', 'Mittwoch', 'Donnerstag', 'Freitag', 'Samstag', 'Sonntag')
MONTHS = ('Januar', 'Februar', 'März', 'April', 'Mai', 'Juni', 'Juli', 'August', 'September', 'Oktober', 'November', 'Dezember')
PLAN_ACCEPT = 'Ja, klingt gut'
PLAN_CLOSE = 'Zurück'
UNAVAILABLE_TITLE = 'Gezielte Übung noch nicht verfügbar'
UNAVAILABLE_RAIL = 'Geprüfte Übung nicht verfügbar'
UNAVAILABLE_ACTION = 'Sitzung beginnen'
PLAYER_UNAVAILABLE = 'Für dieses Lernziel ist noch keine geprüfte Aufgabe verfügbar.'
UNSCORED_ADVANCE = 'Ohne Wertung weiter'


def boot(show_first_run=False):
    launch()
    for _ in range(24):
        ns = snapshot()
        if home(ns) and any(has(ns, part) for part in WEEKDAYS):
            return ns
        if show_first_run:
            action = next((a for text in BOOT_ACTIONS if (a := exact(ns, text)) is not None), None)
            if action is not None:
                tap(action)
    raise AssertionError('Did not reach the real Heute masthead')


def date_from_guest():
    raw = adb('shell', 'date', '+%Y-%m-%d').decode().strip()
    today = dt.date.fromisoformat(raw)
    return f'{WEEKDAYS[today.weekday()]} · {today.day}. {MONTHS[today.month - 1]}'


def node_labels(ns):
    return {' '.join(value.split()) for n in ns if n.get('package') == PKG
            for value in (n.get('text', ''), n.get('content-desc', '')) if value.strip()}


def home_actions(ns):
    return (progress_action(ns, 'Fortschritt öffnen', 'heute_action_fortschritt'),
            progress_action(ns, 'Profil öffnen', 'heute_action_profil'))


def masthead_ready(ns, dateline):
    return home(ns) and dateline in node_labels(ns) and all(n is not None for n in home_actions(ns))


def density_from_guest():
    matches = re.findall(r'(?:Physical|Override) density:\s*(\d+)', adb('shell', 'wm', 'density').decode())
    require(bool(matches), 'Guest did not report wm density')
    return int(matches[-1])


def walk_both_routes(mode):
    dateline = date_from_guest()
    print(f'UI review: {mode}, expected guest dateline {dateline}, dpi={density_from_guest()}', flush=True)
    ns = wait(f'ui-heute-{mode}', lambda n: masthead_ready(n, dateline))
    minimum = round(48 * density_from_guest() / 160)
    for current in home_actions(ns):
        x0, y0, x1, y1 = node_box(current)
        require(x1 - x0 >= minimum - 1 and y1 - y0 >= minimum - 1, 'Visible Heute route does not meet 48dp')
    for index, (suffix, destination) in enumerate((('fortschritt', 'Wo du gerade stehst.'), ('profil', 'Dein Profil.'))):
        current = home_actions(ns)[index]
        require(current is not None, f'No actual {suffix} action after return')
        tap(current)
        wait(f'ui-heute-{mode}-{suffix}', lambda n: has(n, destination) and dateline not in node_labels(n))
        adb('shell', 'input', 'keyevent', 'KEYCODE_BACK')
        ns = wait(f'ui-heute-{mode}-return-{suffix}', lambda n: masthead_ready(n, dateline))
    print(f'UI review: {mode} complete full date + both actual routes and returns', flush=True)


def clear_app():
    force_stop()
    require(adb('shell', 'pm', 'clear', PKG).strip() == b'Success', 'Only the disposable app may be reset')


def verify_home_layouts():
    clear_app()
    boot(show_first_run=True)
    walk_both_routes('normal')
    original = adb('shell', 'settings', 'get', 'system', 'font_scale').decode().strip()
    try:
        force_stop()
        adb('shell', 'wm', 'size', '960x2100')
        adb('shell', 'wm', 'density', '480')
        adb('shell', 'settings', 'put', 'system', 'font_scale', '2.0')
        require(b'Override size: 960x2100' in adb('shell', 'wm', 'size') and density_from_guest() == 480,
                'Physical override does not establish a 320dp guest viewport')
        require(adb('shell', 'settings', 'get', 'system', 'font_scale').strip() == b'2.0', 'Guest is not at 2x text scale')
        boot()
        walk_both_routes('320dp-2x')
    finally:
        force_stop()
        adb('shell', 'wm', 'size', 'reset')
        adb('shell', 'wm', 'density', 'reset')
        if original == 'null':
            adb('shell', 'settings', 'delete', 'system', 'font_scale')
        else:
            require(re.fullmatch(r'\d+(?:\.\d+)?', original) is not None, 'Unknown original font scale')
            adb('shell', 'settings', 'put', 'system', 'font_scale', original)


def response_count():
    raw = adb('exec-out', 'run-as', PKG, 'cat', 'files/diagnostics/funnel-events.jsonl')
    return sum(json.loads(line).get('e') == 'coach_debrief_response' for line in raw.splitlines() if line.strip())


def debrief_controls(ns):
    return (exact(ns, PLAN_ACCEPT), exact(ns, PLAN_CLOSE))


def close_debrief_without_accepting(ns):
    before = response_count()
    for i in range(15):
        if any(x.casefold() == "nächste session" or x.startswith("Als Nächstes: ") for x in daily.labels(ns)):
            snapshot(f"04-debrief-next-focus-{i}")
        accept, close = debrief_controls(ns)
        if accept is not None and close is not None:
            break
        swipe_real_viewport(ns, 'down', duration_ms=350)
        ns = snapshot()
    else:
        snapshot('ui-debrief-actions-blocked')
        raise AssertionError('Could not see pending Rückblick acceptance and distinct exit in the same viewport')
    captured = snapshot('ui-debrief-both-actions')
    require(all(a is not None for a in debrief_controls(captured)), 'The captured frame lost one of the follow-up actions')
    tap(debrief_controls(captured)[1])
    dateline = date_from_guest()
    wait('ui-debrief-returned-heute', lambda n: masthead_ready(n, dateline))
    require(response_count() == before, 'Closing Rückblick recorded an unrequested plan response')
    print('UI review: Rückblick exit returned to Heute without writing a plan response', flush=True)


def verify_debrief_and_daily():
    clear_app()
    daily.dismiss_debrief = close_debrief_without_accepting
    daily.main()


def verify_unavailable_repair():
    before = clean_and_seed('seedReviewedBeforeTransition')
    require(before.get('taskStage') == 'REMEDIATE' and before.get('adaptiveEvidenceCount') == 3,
            'The reviewed unavailable source cut is not seeded')
    enter_daily('ui-unavailable')
    ns = wait('ui-unavailable-notice', lambda n: has(n, 'Antwort gespeichert'))
    close = exact(ns, 'Weiter')
    require(close is not None, 'Saved-answer notice has no real dismissal')
    tap(close)
    def cover(n):
        return has(n, UNAVAILABLE_TITLE) and has(n, UNAVAILABLE_RAIL) and exact(n, UNAVAILABLE_ACTION) is not None and not has(n, 'Antwort gespeichert')
    ns = wait('ui-unavailable-cover', cover)
    require(not has(ns, 'Kurz testen') and exact(ns, 'Beginnen') is None, 'Unavailable cover still promises an ordinary test')
    tap(exact(ns, UNAVAILABLE_ACTION))
    ns = wait('ui-unavailable-player', lambda n: step(n) is not None and has(n, PLAYER_UNAVAILABLE) and exact(n, UNSCORED_ADVANCE) is not None)
    start_step = step(ns)
    tap(exact(ns, UNSCORED_ADVANCE))
    wait('ui-unavailable-advanced', lambda n: step(n) is not None and step(n) != start_step)
    after = checkpoint()
    keys = ('taskStage', 'taskDigest', 'adaptiveEvidenceDigest', 'observationsDigest', 'decisionsDigest', 'masteryDigest', 'levelsDigest', 'skillsDigest')
    require({k:before.get(k) for k in keys} == {k:after.get(k) for k in keys},
            'Opening or explicitly advancing unavailable repair changed protected learning state')
    print('UI review: correct unavailable rail; real start and deliberate unscored advance; protected evidence unchanged', flush=True)


def talkback_present():
    packages = adb('shell', 'pm', 'list', 'packages').decode('utf-8', errors='replace')
    services = adb('shell', 'dumpsys', 'accessibility').decode('utf-8', errors='replace')
    return any('talkback' in line.casefold() or 'android.accessibility.talkback' in line.casefold()
               for line in (packages + '\n' + services).splitlines())


def main():
    service = talkback_present()
    print('UI review: TalkBack service present but announcements not verified' if service else
          'UI review: no actual TalkBack service available in this offline guest', flush=True)
    results = {'talkback': 'service-present-not-exercised' if service else 'unavailable'}
    for name, action in (('masthead', verify_home_layouts), ('daily_debrief', verify_debrief_and_daily), ('unavailable_rail', verify_unavailable_repair)):
        try:
            action()
            results[name] = 0
        except (AssertionError, subprocess.SubprocessError, ValueError) as error:
            results[name] = 1
            print(f'UI review {name} failed: {error}', file=sys.stderr, flush=True)
    result = int(any(results[k] for k in ('masthead', 'daily_debrief', 'unavailable_rail')))
    Path('ui-review-verdict.txt').write_text(''.join(f'{k}={v}\n' for k, v in {'exit': result, **results}.items()))
    return result


if __name__ == '__main__':
    raise SystemExit(main())
