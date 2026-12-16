"""Actual debug app Studio route. Two shipped public-domain clips are QA inputs, not a learner placement."""
import json
import time
import xml.etree.ElementTree as ET

from daily_journey_qa import (OUT, PKG, adb, daily_db, home, labels, launch, matching,
                              snapshot, stop_and_restart, scroll, tap, wait)

FIRST = 'qa-retell-qualifier-exposition'
LATER = 'qa-retell-qualifier-fiction'
DISCLAIMER = 'LOKALE QA-HÖRÜBUNG · KEIN LERNSTAND'
QUESTION1 = 'Warum war die erste Darstellung so einfach?'
QUESTION2 = 'Worauf stützt der Reisende seinen Einwand?'
WRONG1 = 'Der Vortragende hält die Aussage immer für richtig.'
RIGHT2 = 'Ihm fehlt die Erfahrung mit solchen Verfahren.'


def seek_label(stem, target, direction='down'):
    for i in range(12):
        ns = snapshot()
        if (node := matching(ns, (target,))) is not None:
            snapshot(stem)
            return node
        scroll(ns, direction if i < 6 else ('up' if direction == 'down' else 'down'))
    snapshot(stem + '-BLOCKED')
    raise AssertionError(f'{stem}: could not reach {target}; {labels(ns)[:40]}')


def press(stem, label, direction='down'):
    tap(seek_label(stem, label, direction))


def open_studio():
    ns = wait('studio-dock', home, attempts=16)
    studio = matching(ns, ('Studio',))
    if studio is not None:
        tap(studio)
    else:
        raise AssertionError('Studio not visible in the real dock')
    for i in range(8):
        ns = snapshot(f'studio-entry-{i}')
        entry = next((n for n in ns if n.get('enabled') == 'true' and
                      (n.get('text', '').split('\n')[0] == 'Nacherzählen' or
                       n.get('content-desc', '').split(',')[0] == 'Nacherzählen')), None)
        if entry is not None:
            tap(entry)
            break
        scroll(ns, 'down')
    else:
        raise AssertionError('Existing Nacherzählen tile was not reachable')
    wait('studio-fixture-disclosed', lambda nodes: matching(nodes, (DISCLAIMER,)))


def fixture_rows(stem):
    return [row for row in daily_db(stem)['scored_items']
            if row[1] == 'MEDIA_COMPREHENSION' and row[2].startswith('pilot-media-quiz-v1:qa_local_transfer:')]


def rows_wait(stem, size):
    for _ in range(14):
        rows = fixture_rows(stem)
        if len(rows) == size:
            return rows
        time.sleep(0.6)
    raise AssertionError(f'{stem}: expected {size} fixture rows, got {rows}')


def confirmed_audio_then_choose(stem, question, choice):
    ns = snapshot(stem + '-before')
    assert question not in labels(ns), 'Question appeared before running the bounded clip'
    press(stem + '-source', 'Stelle anhören')
    # The actual app gate is set by its segment-end tick, not Play or a timer in this script.
    wait(stem + '-audio-finished', lambda nodes: matching(nodes, ('Stelle anhören',)), attempts=12)
    press(stem + '-answer', choice)


def run():
    assert adb('shell', 'settings', 'get', 'global', 'airplane_mode_on').strip() == b'1'
    launch()
    for _ in range(16):
        ns = snapshot()
        if home(ns):
            break
        # Select onboarding actions by priority, not accessibility-tree order.
        # The field picker has both Weiter and Später. Without a field, Weiter stays here.
        action = next((node for name in ('Später', 'Sonare öffnen', 'Beginnen', 'Überspringen', 'Fertig', 'Los', 'Weiter')
                       if (node := matching(ns, (name,))) is not None), None)
        if action is not None:
            tap(action)
        else:
            time.sleep(1)
    ns = wait('first-visible-dock', home)
    open_studio()
    assert rows_wait('00-initial-room', 0) == []
    confirmed_audio_then_choose('01-first', QUESTION1, WRONG1)
    first = rows_wait('01-only-first-choice', 1)
    assert first[0][2].endswith(FIRST) and first[0][3:] == [0, 'LISTENING'], first
    seek_label('01-first-feedback', 'Nicht ganz')
    all_scores_before_speaking = daily_db('01-all-scores-before-speaking')['scored_items']
    seek_label('02-ungraded-speech', 'Sprechübung ohne Bewertung')
    ns = snapshot('02-before-studio-consent')
    if 'Sprachaufnahme erlauben' not in labels(ns):
        seek_label('02-consent-required', 'Sprachaufnahme erlauben')
    assert not adb('shell', 'run-as', PKG, 'ls', 'cache/studio-retell', check=False).strip()
    press('02-consent', 'Sprachaufnahme erlauben')
    for i in range(2):
        press(f'02-start-take-{i+1}', 'Antwort aufnehmen' if i == 0 else 'Neue Antwort aufnehmen')
        time.sleep(2.2)
        press(f'02-end-take-{i+1}', 'Aufnahme stoppen')
    seek_label('02-takes-available', 'Versuch 2')
    takes = adb('shell', 'run-as', PKG, 'ls', 'cache/studio-retell').decode().splitlines()
    assert len(takes) == 2 and all(name.startswith('take-') for name in takes), takes
    assert all(int(adb('shell', 'run-as', PKG, 'stat', '-c', '%s', 'cache/studio-retell/' + name)) > 0 for name in takes)
    for i in range(1, 3):
        press(f'02-replay-take-{i}', f'Versuch {i}', direction='up' if i == 1 else 'down')
        wait(f'02-replay-{i}-done', lambda nodes: matching(nodes, (f'Versuch {i}',)))
    assert rows_wait('02-speaking-leaves-first-choice', 1) == first
    assert daily_db('02-speaking-writes-no-score')['scored_items'] == all_scores_before_speaking
    press('03-schedule', 'Später in anderer Situation prüfen')
    state = adb('exec-out', 'run-as', PKG, 'cat', 'shared_prefs/qa_retell_transfer_v1.xml')
    due_ms = int(ET.fromstring(state).find("long[@name='due_ms']").get('value'))
    assert due_ms > time.time() * 1000, due_ms
    assert not adb('shell', 'run-as', PKG, 'ls', 'cache/studio-retell', check=False).strip()
    stop_and_restart()
    open_studio()
    wait('03-pending-after-cold-start', lambda nodes: matching(nodes, ('Die Wiederholung ist noch nicht fällig.',)))
    assert rows_wait('03-first-choice-across-restart', 1) == first
    press('03-leave-pending', 'Übung beenden')
    time.sleep(max(0, (due_ms - time.time() * 1000) / 1000) + 1.0)
    open_studio()
    ns = wait('04-visible-distinct-context', lambda nodes: matching(nodes, ('Neuer Kontext zur Wiederholung',)))
    assert QUESTION1 not in labels(ns)
    confirmed_audio_then_choose('04-second', QUESTION2, RIGHT2)
    result = rows_wait('04-two-distinct-choice-rows', 2)
    latter = next(r for r in result if r[2].endswith(LATER))
    assert first[0] in result and latter[3:] == [100, 'LISTENING'], result
    seek_label('04-recheck-feedback', 'Richtig')
    (OUT / 'studio-transfer-checks.json').write_text(json.dumps({
        'fixture_only': True, 'first_choice': first, 'final_rows': result, 'delayed_context': LATER,
        'consent_tapped': True, 'ungraded_studio_takes': len(takes),
        'choice_persisted_across_force_stop': True,
    }, ensure_ascii=False, indent=2))
    (OUT / 'studio-transfer-verdict.txt').write_text('STUDIO_TRANSFER_FIXTURE: PASS\n')


if __name__ == '__main__':
    try:
        run()
    except Exception as error:
        (OUT / 'studio-transfer-verdict.txt').write_text(f'STUDIO_TRANSFER_FIXTURE: FAIL: {error}\n')
        raise
