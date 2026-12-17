"""Exact dc43 synthetic device QA: playback gating and disclosure copy, not Android backup transport."""
import re
import sys
import time

from cold_reopen_qa import (BOOT_ACTIONS, PKG, adb, checkpoint, exact, find_progress_action, force_stop,
                            has, home, instrument,
                            launch, require, snapshot, status_json, swipe_real_viewport, tap, wait)
from daily_journey_qa import label

PRACTICE = 'Diktat mit Aufnahmen'
PLAY = 'Satz anhören'
CHECK = 'Prüfen'
NOTE = 'Höre den Satz bis zum Ende, bevor du deine Antwort prüfst.'
ANSWERS = (
    'Das ist das dritte Mal dass Tom zu spat ist diese Woche',
    'Gib nicht Tom die Schuld an dem was Maria getan hat',
    'Ich kann es gar nicht erwarten zu erfahren was drinnen ist',
    'Ich wunschte ich hatte eine Moglichkeit es zu Ende zu bringen',
    'Tom packte einen Stuhl und warf ihn quer durch den Raum',
    'Ich frage mich wer dieses Gerucht in Umlauf gebracht hat',
)


def locate(predicate, attempts=10):
    ns = snapshot()
    for direction, budget in (('up', 4), ('down', attempts)):
        for _ in range(budget):
            hit = predicate(ns)
            if hit is not None:
                return ns, hit
            swipe_real_viewport(ns, direction)
            ns = snapshot()
    hit = predicate(ns)
    require(hit is not None, 'Could not find expected visible control')
    return ns, hit


def tap_label(*names):
    _, node = locate(lambda n: exact(n, *names))
    tap(node)


def check_candidates(ns):
    """Follow the exact label to the enabled button or disabled semantics owner."""
    parents = {child: parent for parent in ns for child in parent if child.tag == 'node'}
    seen = set()
    app_ns = [n for n in ns if n.get('package') == PKG]
    for leaf in app_ns:
        if label(leaf) != CHECK and leaf.get('resource-id', '').split('/')[-1] != 'diktat-check':
            continue
        owner = leaf
        for _ in range(4):
            if owner is None or owner.get('package') != PKG or owner.get('scrollable') == 'true':
                break
            if owner not in seen:
                seen.add(owner)
                yield owner
            owner = parents.get(owner)


def enabled_check(ns, state):
    candidates = list(check_candidates(ns))
    enabled = next((n for n in candidates if n.get('enabled') == 'true' and n.get('clickable') == 'true'), None)
    if state or enabled is not None:
        return enabled if state else None
    # Absence alone never passes: require a positive disabled semantics node that
    # owns the visible Prüfen text, and no enabled clickable owner for that text.
    return next((n for n in candidates if n.get('enabled') == 'false' and n.get('clickable') != 'true'), None)


def input_field(ns):
    return next((n for n in ns if n.get('class', '').endswith('EditText') and
                 n.get('package') == PKG and n.get('enabled') == 'true'), None)


def field_text(node):
    if node is None:
        return ''
    value = node.get('text', '')
    # Preserve exact spaces for prefix accounting. Visual line wrap is not input.
    return '' if value == 'Hier tippen …' else value


def keyboard_visible():
    # An activity-level Back when no IME is open can leave the whole practice route.
    flags = adb('shell', 'dumpsys', 'input_method', timeout=12).decode('utf-8', errors='replace')
    return bool(re.search(r'\bm(?:InputShown|IsInputViewShown)\s*=\s*true\b', flags))


def wait_for_field(predicate, failure_frame, problem, attempts=6):
    for _ in range(attempts):
        ns = snapshot()
        node = input_field(ns)
        if node is not None and predicate(node):
            return node
        time.sleep(0.25)
    ns = snapshot(failure_frame)
    node = input_field(ns)
    print(f'{problem}; practice={has(ns, "Schreib, was du hörst.")} field={node is not None} '
          f'focused={node.get("focused") if node is not None else None} chars={len(field_text(node))}', flush=True)
    raise AssertionError(problem)


def send_confirmed_chunks(text, max_chunk=6):
    """Do not concatenate behind an unverified or altered value."""
    offset = 0
    for _ in range(len(text) + 1):
        if offset == len(text):
            return
        end = min(offset + max_chunk, len(text))
        adb('shell', 'input', 'text', text[offset:end].replace(' ', '%s'), timeout=12)
        for _ in range(5):
            ns = snapshot()
            node = input_field(ns)
            if node is None or node.get('focused') != 'true':
                snapshot('dc43-practice-input-entry-blocked')
                raise AssertionError('Sonare EditText lost focus during paced input')
            actual = field_text(node)
            if not text.startswith(actual) or len(actual) < offset or len(actual) > end:
                snapshot('dc43-practice-input-entry-blocked')
                raise AssertionError(f'Paced input no longer matches the exact synthetic prefix at offset {offset}; got {len(actual)} chars')
            if len(actual) > offset:
                if len(actual) != end:
                    print(f'Diktat input partial chunk confirmed through {len(actual)} of {len(text)} chars', flush=True)
                offset = len(actual)
                break
            time.sleep(0.3)
        else:
            snapshot('dc43-practice-input-entry-blocked')
            raise AssertionError(f'Paced input made no progress at offset {offset} of {len(text)}')
    raise AssertionError('Paced input exceeded its verified character budget')


def enter_input(text):
    require(re.fullmatch(r'[A-Za-z ]+', text), 'QA input must be fixed ASCII dummy text')
    _, node = locate(input_field)
    tap(node)
    wait_for_field(lambda n: n.get('focused') == 'true' and not field_text(n), 'dc43-practice-input-focus-blocked',
                   'The actual Sonare dictation field did not receive focus with an empty value')
    # The slow emulator delivered only a prefix during one long input command.
    # Pace short chunks and assert exact typed text both before and after IME changes.
    send_confirmed_chunks(text)
    wait_for_field(lambda n: field_text(n) == text, 'dc43-practice-input-entry-blocked',
                   'The focused Sonare EditText did not receive the complete dummy string')
    ime_was_open = keyboard_visible()
    print(f'Diktat input entered: {len(text)} chars; IME open={ime_was_open}', flush=True)
    if ime_was_open:
        adb('shell', 'input', 'keyevent', 'KEYCODE_BACK')
        wait_for_field(lambda n: field_text(n) == text, 'dc43-practice-input-ime-blocked',
                       'Closing the verified IME left the practice route or changed its input')


def screenshot_check(stem, enabled):
    try:
        locate(lambda n: enabled_check(n, enabled))
        return wait(stem, lambda n: enabled_check(n, enabled))
    except AssertionError as error:
        ns = snapshot(stem + '-blocked')
        summary = [(label(n), n.get('resource-id'), n.get('enabled'), n.get('clickable'), n.get('bounds'))
                   for n in check_candidates(ns)]
        print(f'{stem} expected enabled={enabled}; candidate ancestry={summary}', flush=True)
        raise AssertionError(f'{stem}: missing exact expected Prüfen state') from error


def clean_home():
    require(adb('shell', 'pm', 'clear', PKG).strip() == b'Success', 'Failed to clear disposable app')
    launch()
    for _ in range(27):
        ns = snapshot()
        if home(ns):
            return
        action = next((x for word in BOOT_ACTIONS if (x := exact(ns, word)) is not None), None)
        if action is not None:
            tap(action)
    raise AssertionError('Disposable app never reached Heute')


def fast_play_then_background():
    _, node = locate(lambda n: exact(n, PLAY))
    x0, y0, x1, y1 = map(int, re.findall(r'\d+', node.get('bounds', '')))
    require(x1 > x0 and y1 > y0, 'Bundled clip play control is not visible')
    # Single adb scheduling round trip, comfortably inside the 3.07s first asset.
    adb('shell', f'input tap {(x0+x1)//2} {(y0+y1)//2}; sleep 0.65; input keyevent KEYCODE_HOME')
    time.sleep(5.0)
    launch()
    wait('dc43-playback-return-screen', lambda n: has(n, 'Schreib, was du hörst.'))


def finish_clip():
    tap_label(PLAY)
    time.sleep(4.5)
    screenshot_check('dc43-playback-complete-attempt', True)


def practice_checks():
    clean_home()
    baseline = checkpoint()
    launch()
    wait('dc43-practice-home', home)
    tap_label('Fortschritt öffnen', 'Fortschritt')
    ns = wait('dc43-practice-fortschritt', lambda n: has(n, 'Wo du gerade stehst.'))
    tap(find_progress_action(ns, PRACTICE, 'fortschritt_tool_Diktat-Aufnahmen', 'dc43-practice-fortschritt-blocked'))
    wait('dc43-practice-opening', lambda n: has(n, 'Übung ohne Einstufung.') and has(n, NOTE))
    enter_input(ANSWERS[0])
    screenshot_check('dc43-playback-before', False)
    fast_play_then_background()
    screenshot_check('dc43-playback-backgrounded', False)
    finish_clip()
    screenshot_check('dc43-playback-complete', True)
    tap_label(CHECK)
    tap_label('Nächster Satz')
    enter_input(ANSWERS[1])
    screenshot_check('dc43-playback-next-reset', False)
    for answer_number in range(1, 5):
        if answer_number > 1:
            enter_input(ANSWERS[answer_number])
        finish_clip()
        tap_label(CHECK)
        tap_label('Nächster Satz')
    enter_input(ANSWERS[5])
    tap_label('ä = a, ß = ss')
    finish_clip()
    tap_label(CHECK)
    locate(lambda n: exact(n, 'Perfekt.'))
    wait('dc43-practice-keyboard-variant', lambda n: has(n, 'Perfekt.'))
    # The exact source asset is sixth in the bundle. The exact result is checked
    # against its fixed transcript, and the held scorer is tested independently.
    tap_label('Nochmal')
    enter_input(ANSWERS[5].removesuffix(' hat') + ' nicht hat')
    tap_label(CHECK)
    result = lambda n: next((x for x in n if re.fullmatch(r'[0-9]{1,2} % richtig', label(x))), None)
    locate(result)
    ns = wait('dc43-practice-negation-rejected', result)
    require(not has(ns, 'Perfekt.') and not has(ns, '100 % richtig'), 'Negation received perfect practice credit')
    force_stop(required_live=True)
    require(checkpoint() == baseline, 'Recorded practice changed placement evidence, mastery, or Check-in history')


def disclosure_checks():
    for scale, name in (('1.0', 'normal'), ('1.3', 'larger')):
        adb('shell', 'settings', 'put', 'system', 'font_scale', scale)
        require(adb('shell', 'settings', 'get', 'system', 'font_scale').strip() == scale.encode(),
                'Font-scale setting did not take effect')
        clean_home()
        tap_label('Profil öffnen')
        tap_label('Festlegen', 'Ändern')
        ns = wait(f'dc43-disclosure-profile-edit-{name}', lambda n: has(n, 'Profil bearbeiten') and
                  has(n, 'Android-Sicherung oder Geräteübertragung'))
        require(has(ns, 'exportierten Datei'), 'Local edit disclosure omits export state')
        tap_label('Abbrechen')
        locate(lambda n: next((x for x in n if label(x).startswith('Android kann getrennt davon automatisch sichern')), None))
        wait(f'dc43-disclosure-profile-backup-{name}', lambda n: has(n, 'Schutzmechanismen von Android') and
             has(n, 'Passphrase der exportierten Datei'))
        force_stop(required_live=True)
        require(adb('shell', 'pm', 'clear', PKG).strip() == b'Success', 'Failed to clear before isolated restore offer')
        seeded = status_json(instrument('seedSyntheticAutoRestoreOffer'), 'sonare_fixture')
        require(seeded == {'mode': 'synthetic-auto-restore', 'setupDone': False,
                           'snapshotVerified': True, 'osTransport': False},
                'First-run restore offer was not seeded by the real exporter in isolated mode')
        force_stop()
        launch()
        ns = wait(f'dc43-disclosure-restore-{name}', lambda n: has(n, 'Sicherung gefunden') and
                  has(n, 'eigene Texte, Schreibabgaben und Diskussionen'))
        require(exact(ns, 'Neu beginnen') is not None and exact(ns, 'Sicherung wiederherstellen') is not None,
                'First-run copy did not expose both actions')
        force_stop(required_live=True)
    adb('shell', 'settings', 'put', 'system', 'font_scale', '1.0')


if __name__ == '__main__':
    require(len(sys.argv) == 2 and sys.argv[1] in ('practice', 'disclosure'), 'Select one synthetic UI proof')
    if sys.argv[1] == 'practice':
        practice_checks()
    else:
        disclosure_checks()
