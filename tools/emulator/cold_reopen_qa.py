"""Synthetic receipts only. Drive the released UI path outside instrumentation."""
import hashlib
import json
from pathlib import Path
import re
import subprocess
import sys
import time

from daily_journey_qa import (BEGIN, PKG, adb, home, label, labels, launch,
                              matching, open_today, scroll, snapshot, step, tap, wait)

RUNNER = PKG + '.test/com.example.StaticFramesTestRunner'
FIXTURE = 'com.example.AuditColdReopenDeviceFixture'
NAV_FILE = 'files/datastore/german_c1_session_progress.preferences_pb'
REVIEW_TITLE = 'Antwort gespeichert'
REVIEW_NOTE = ('Die urspr\u00fcngliche Aufgabe und ihre Erkl\u00e4rung sind hier nicht mehr verf\u00fcgbar. '
               'Es wird nichts neu bewertet.')
LEGACY_TITLE = 'Bereits abgeschlossen'
LEGACY_NOTE = 'Diese Einstufung wurde bereits ausgewertet. Sie wird nicht erneut bewertet.'
BOOT_ACTIONS = ('Später', 'Sonare öffnen', 'Beginnen', 'Überspringen', 'Fertig', 'Los', 'Weiter')


def require(condition, explanation):
    if not condition:
        raise AssertionError(explanation)


def exact(ns, *texts):
    return next((n for n in ns if n.get('enabled') == 'true' and any(
        value.strip() in texts for value in (n.get('text', ''), n.get('content-desc', ''))
    )), None)


def has(ns, text):
    return any(text in v for n in ns for v in (n.get('text', ''), n.get('content-desc', '')))


def force_stop(required_live=False):
    if required_live:
        require(adb('shell', 'pidof', PKG, check=False).strip(), 'App not live at process cut')
    adb('shell', 'am', 'force-stop', PKG)
    require(not adb('shell', 'pidof', PKG, check=False).strip(), 'App process did not stop')


def instrument(method):
    call = subprocess.run(['adb', 'shell', 'am', 'instrument', '-w', '-r', '-e', 'sonareFixture', '1',
                           '-e', 'class', FIXTURE + '#' + method, RUNNER], capture_output=True,
                          text=True, timeout=160, check=False)
    body = call.stdout
    require(call.returncode == 0 and re.search(r'^INSTRUMENTATION_CODE: -1\s*$', body, re.M)
            and re.search(r'^OK \(1 test\)\s*$', body, re.M)
            and 'FAILURES!!!' not in body,
            f'Synthetic instrumentation {method} did not pass exactly one test')
    return body


def status_json(text, key):
    prefix = f'INSTRUMENTATION_STATUS: {key}='
    records = list(re.finditer(rf'(?m)^{re.escape(prefix)}([^\r\n]+)\r?\n'
                               r'(?:INSTRUMENTATION_STATUS: [^\r\n]+\r?\n)*'
                               r'INSTRUMENTATION_STATUS_CODE: 2\s*$', text))
    require(len(records) == 1, f'Expected one synthetic status result with code 2: {key}')
    value = json.loads(records[0].group(1))
    require(isinstance(value, dict) and value, f'Synthetic status payload missing: {key}')
    return value


def checkpoint():
    force_stop()
    state = status_json(instrument('snapshotWriteFree'), 'sonare_snapshot')
    force_stop()
    return state


def clean_and_seed(method):
    require(adb('shell', 'pm', 'clear', PKG).strip() == b'Success', 'Failed to reset disposable debug app')
    launch()
    for _ in range(24):
        ns = snapshot()
        if home(ns):
            break
        action = next((x for text in BOOT_ACTIONS if (x := exact(ns, text)) is not None), None)
        if action is not None:
            tap(action)
    else:
        raise AssertionError('Fresh debug app did not reach Heute before fixture seed')
    force_stop(required_live=True)
    seeded = status_json(instrument(method), 'sonare_fixture')
    mode = {'seedReviewedBeforeTransition': 'before', 'seedReviewedAfterTransition': 'after',
            'seedHistoricalCheckInV1': 'legacy-v1', 'seedHistoricalCheckInV2': 'legacy-v2',
            'seedHistoricalWrongKind': 'legacy-wrong-kind',
            'seedHistoricalWrongDigest': 'legacy-wrong-digest'}[method]
    require(seeded.get('mode') == mode, 'Instrumentation seeded a different synthetic mode')
    if mode in ('legacy-v1', 'legacy-v2'):
        historical = {
            'legacy-v1': '0f7ddbbc268a09c98df3928f91290aaf9525174f76f78f8ce248b7fbd64c06de',
            'legacy-v2': '1abefc3613acd0db387ebe2f4ae3e87aa2c16c13903077c10e1ebde8e6a15de0',
        }
        require(seeded.get('receiptId') == 'placement:check-in:' + historical[mode] and
                seeded.get('responses') == 16 and seeded.get('dictationResponses') == 2,
                'Expected exact historical Check-in receipt identity and CAT answer mix')
    elif mode.startswith('legacy-wrong-'):
        kind = 'initial' if mode == 'legacy-wrong-kind' else 'check-in'
        require(re.fullmatch(rf'placement:{kind}:[a-f0-9]{{64}}', seeded.get('receiptId', '')) and
                seeded.get('responses') == 6 and seeded.get('remainingScoredResponses') == 5,
                'Expected historical mismatch fixture and unfinished draft')
    else:
        require(re.fullmatch(r'reviewed_repair_[a-f0-9]{64}', seeded.get('finalReceiptId', '')),
                'Expected exact hashed reviewed receipt identity')
    return checkpoint()


def enter_daily(stem):
    launch()
    ns = wait(stem + '-heute', home)
    require(adb('shell', 'pidof', PKG).strip(), 'Cold launch did not start the debug app')
    open_today(ns)
    ns = wait(stem + '-entry', lambda n: has(n, REVIEW_TITLE) or matching(n, BEGIN) is not None or
              (step(n) is not None and not home(n)))
    button = matching(ns, BEGIN)
    if button is not None and not has(ns, REVIEW_TITLE):
        tap(button)


def navigation_digest():
    data = adb('exec-out', 'run-as', PKG, 'cat', NAV_FILE)
    require(bool(data), 'Synthetic reviewed navigation preferences file missing')
    return hashlib.sha256(data).hexdigest()


def dismissed_cover_signature(ns, expected_stage):
    # Dismissal is read-only. The live queue has no restored completed or skipped
    # beats at index zero, so it remains on the real four-step cover until Beginnen.
    if has(ns, REVIEW_TITLE) or home(ns) or step(ns) is not None or exact(ns, 'Beginnen') is None:
        return None
    app_labels = tuple(labels([n for n in ns if n.get('package') == PKG]))
    if not any(re.search(r'\b4\s+Schritte\b', x) for x in app_labels) or not {'01', '02'}.issubset(app_labels):
        return None
    if expected_stage == 'REMEDIATE':
        if not (any(x.startswith('RHETORIK') for x in app_labels) and
                has(ns, 'Gezielte Übung noch nicht verfügbar') and
                has(ns, 'Für dieses Lernziel ist keine geprüfte Aufgabe verfügbar.')):
            return None
    # Delayed transfer is not due yet. Its background is the actual ordinary
    # live plan, not a synthetic scored prompt. Compare exact visible app cover
    # labels on both launches, and keep persistent nav/evidence checks below.
    return app_labels


def reviewed(stem, method, expected_stage):
    before = clean_and_seed(method)
    require(before.get('taskStage') == expected_stage and before.get('adaptiveEvidenceCount') == 3 and
            before.get('observationsCount', 0) >= 3, 'Reviewed synthetic seed did not establish the exact cut')
    before_nav = navigation_digest()
    resumed_cover = None
    for turn in ('first', 'cold'):
        name = stem + '-' + turn
        enter_daily(name)
        ns = wait(name + '-notice', lambda n: has(n, REVIEW_TITLE) and has(n, REVIEW_NOTE))
        dismiss = exact(ns, 'Weiter')
        require(dismiss is not None, 'Saved-answer notice lacks Weiter')
        tap(dismiss)
        ns = wait(name + '-after-dismissal', lambda n: dismissed_cover_signature(n, expected_stage) is not None)
        require(not has(ns, 'qa-reviewed-repair-item') and not has(ns, 'qa-reviewed-repair-task'),
                'Internal fixture identifier leaked into visible UI')
        current_cover = dismissed_cover_signature(ns, expected_stage)
        require(current_cover is not None, 'Read-only dismissal did not leave the expected daily cover')
        if resumed_cover is None:
            resumed_cover = current_cover
        else:
            require(current_cover == resumed_cover, 'Dismissing after cold reopen changed the visible daily cover')
        force_stop(required_live=True)
        require(checkpoint() == before, 'Reviewed receipt, task, evidence, history or mastery changed')
        require(navigation_digest() == before_nav, 'Reviewed recovery changed durable session navigation')
    print(stem + ': both process launches and write-free snapshots verified', flush=True)


def node_box(node):
    coordinates = re.fullmatch(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]', node.get('bounds', ''))
    return tuple(map(int, coordinates.groups())) if coordinates else (0, 0, 0, 0)


def real_viewport(ns):
    bounds = [node_box(n) for n in ns if n.get('scrollable') == 'true' and n.get('package') == PKG]
    boxes = [b for b in bounds if (b[2] - b[0]) > 100 and (b[3] - b[1]) > 160]
    return max(boxes, key=lambda b: (b[2]-b[0]) * (b[3]-b[1]), default=None)


def swipe_real_viewport(ns, direction, duration_ms=550, x_fraction=45):
    box = real_viewport(ns)
    require(box is not None, 'Expected a real scrollable app viewport')
    x0, y0, x1, y1 = box
    height = y1 - y0
    start, end = (y0+height*73//100, y0+height*27//100)
    if direction == 'up':
        start, end = end, start
    x = x0 + (x1-x0)*x_fraction//100
    adb('shell', 'input', 'swipe', x, start, x, end, duration_ms)
    time.sleep(0.7)


def find_scrolling(ns, *texts, blocked_frame=None):
    previous = None
    stationary = 0
    for pass_direction, budget in (('down', 18), ('up', 18)):
        stationary = 0
        for swipe in range(budget):
            button = exact(ns, *texts)
            if button is not None:
                return button
            box = real_viewport(ns)
            if box is None:
                if blocked_frame is not None:
                    snapshot(blocked_frame)
                raise AssertionError('No app scrollable node while seeking: ' + texts[0])
            visible = tuple((label(n)[:75], node_box(n)[1]) for n in ns
                            if n.get('package') == PKG and label(n))
            if visible != previous:
                print(f'QA viewport {pass_direction} {swipe} bounds={box} anchors={visible[:2]}...{visible[-2:]}', flush=True)
                stationary = 0
            else:
                stationary += 1
            previous = visible
            if stationary >= 2:
                break
            swipe_real_viewport(ns, pass_direction)
            ns = snapshot()
    if blocked_frame is not None:
        snapshot(blocked_frame)
    raise AssertionError('Visible control not found in real scroll viewport: ' + texts[0])


def progress_action(ns, title, resource_suffix):
    """Match an actual enabled app control, including a tile's merged title plus detail."""
    parents = {child: parent for parent in ns for child in parent if child.tag == 'node'}
    for node in ns:
        if node.get('package') != PKG or node.get('enabled') != 'true':
            continue
        fields = (node.get('text', ''), node.get('content-desc', ''))
        match_title = any(re.search(r'(?:^|[,\n]\s*)' + re.escape(title) + r'(?:$|[,\n])', field.strip())
                          for field in fields)
        if not (match_title or node.get('resource-id', '').split('/')[-1] == resource_suffix):
            continue
        target = node
        while target is not None and target.get('package') == PKG and target.get('enabled') == 'true':
            if target.get('clickable') == 'true':
                x0, y0, x1, y1 = node_box(target)
                if x1 > x0 and y1 > y0:
                    return target
            target = parents.get(target)
    return None


def find_progress_action(ns, title, resource_suffix, blocked_frame):
    # Prior driver switched directions after 18 slow swipes while still near the
    # start of Werkzeuge. Advance through the actual button region before judging.
    previous = None
    stationary = 0
    crossed_tools = False
    for _ in range(48):
        target = progress_action(ns, title, resource_suffix)
        if target is not None:
            return target
        box = real_viewport(ns)
        if box is None:
            break
        x0, y0, x1, y1 = box
        local = tuple((label(n)[:85], node_box(n)[1]) for n in ns if n.get('package') == PKG
                      and label(n) and y0 <= node_box(n)[1] < y1)
        print(f'QA Fortschritt seek {title}: {local[:2]}...{local[-4:]}', flush=True)
        if progress_action(ns, 'Verlauf ansehen', 'fortschritt_verlauf_entry') is not None:
            crossed_tools = True
            break
        stationary = stationary + 1 if local == previous else 0
        if stationary >= 3:
            break
        previous = local
        # If a child consumes the gesture, retry along the viewport gutter.
        swipe_real_viewport(ns, 'down', duration_ms=300, x_fraction=5 if stationary else 45)
        ns = snapshot()
    # Preserve this deep viewport, not the shallower position after a reverse scan.
    snapshot(blocked_frame)
    if crossed_tools:
        # Small reverse sweep from the first post-tools anchor, in case the
        # target was clipped at the viewport edge rather than absent.
        for _ in range(5):
            swipe_real_viewport(ns, 'up', duration_ms=450)
            ns = snapshot()
            target = progress_action(ns, title, resource_suffix)
            if target is not None:
                for suffix in ('png', 'xml'):
                    Path('emulator-shots', f'{blocked_frame}.{suffix}').unlink(missing_ok=True)
                return target
    raise AssertionError(f'Fortschritt control not visible: {title}; reached Verlauf={crossed_tools}')


def launch_checkin(stem):
    launch()
    ns = wait(stem + '-heute', home)
    tap(find_scrolling(ns, 'Fortschritt öffnen', 'Fortschritt'))
    ns = wait(stem + '-fortschritt', lambda n: has(n, 'Wo du gerade stehst.'))
    tap(find_progress_action(ns, 'Check-in starten', 'checkin_start_btn', 'cold-legacy-fortschritt-blocked'))


def open_legacy(stem):
    launch_checkin(stem)
    ns = wait(stem + '-receipt', lambda n: has(n, LEGACY_TITLE) and has(n, LEGACY_NOTE))
    require(not any(re.match(r'^Frage \d+', x) for x in labels(ns)) and
            not any(n.get('resource-id', '').endswith(('placement_prompt', 'placement_band', 'placement_finishing'))
                    for n in ns), 'Legacy receipt screen includes a new assessment')
    return ns


def legacy(version):
    stem = f'cold-legacy-{version}'
    before = clean_and_seed('seedHistoricalCheckIn' + version.upper())
    require(before.get('draftPresent') is True and bool(before.get('draftDigest')) and
            before.get('decisionsCount') == 1 and before.get('levelsCount') == 1 and
            before.get('checkInDue') is True,
            'Legacy fixture did not leave a mixed draft to exercise')
    open_legacy(stem + '-first')
    force_stop(required_live=True)
    require(checkpoint() == before, 'Legacy first open changed the draft, evidence, history or mastery')
    ns = open_legacy(stem + '-reopen')
    force_stop(required_live=True)
    require(checkpoint() == before, 'Legacy cold reopen changed the draft, evidence, history or mastery')
    # Exercise the one explicit allowed draft-only cleanup separately.
    ns = open_legacy(stem + '-before-explicit-leave')
    button = exact(ns, 'Weiter')
    require(button is not None, 'Legacy receipt has no explicit Weiter')
    tap(button)
    wait(stem + '-after-explicit-leave', lambda n: not has(n, LEGACY_TITLE) and
         (home(n) or has(n, 'Fortschritt')))
    # savePlacementDraft dispatches the file write to IO; wait for the actual write before killing the process.
    for _ in range(25):
        raw = adb('exec-out', 'run-as', PKG, 'cat', 'files/progress/placement_draft.tsv')
        if not any(row.startswith(b'checkin\t') for row in raw.splitlines()):
            break
        time.sleep(0.2)
    else:
        raise AssertionError('Legacy draft did not clear on disk after explicit Weiter')
    force_stop(required_live=True)
    after = checkpoint()
    draft_fields = {'draftDigest', 'draftPresent'}
    require(after.get('draftPresent') is False and 'draftDigest' in after and
            before['draftDigest'] != after['draftDigest'],
            'Expected explicit leave to remove only the legacy draft')
    require({k: v for k, v in before.items() if k not in draft_fields} ==
            {k: v for k, v in after.items() if k not in draft_fields},
            'Legacy explicit leave changed tracked non-draft state')
    print(stem + ': same receipt on both launches; no new writes; explicit leave cleared only draft', flush=True)


def mismatched_legacy(kind, method):
    baseline = clean_and_seed(method)
    require(baseline.get('draftPresent') is True and baseline.get('decisionsCount') == 1 and
            baseline.get('levelsCount') == 1 and baseline.get('checkInDue') is True, 'Wrong-receipt control did not seed an isolated baseline')
    for turn in ('first', 'reopen'):
        stem = f'cold-legacy-wrong-{kind}-{turn}'
        launch_checkin(stem)
        ns = wait(stem + '-question', lambda n: has(n, 'Frage 6'))
        require(not has(ns, LEGACY_TITLE) and not has(ns, 'Ich werte aus'),
                'A wrong kind or digest produced a receipt or auto-score screen')
        force_stop(required_live=True)
        require(checkpoint() == baseline, 'Unanswered mismatch control changed protected state')
    print(f'legacy-wrong-{kind}: unfinished question on both cold opens; no writes', flush=True)


def main():
    listed = adb('shell', 'pm', 'list', 'instrumentation').decode('utf-8')
    require(f'instrumentation:{RUNNER} (target={PKG})' in listed, 'Exact debug test runner missing')
    require(adb('shell', 'settings', 'get', 'global', 'airplane_mode_on').strip() == b'1',
            'Guest airplane mode is not on')
    for command in ('iptables', 'ip6tables'):
        adb('shell', command, '-C', 'OUTPUT', '!', '-o', 'lo', '-j', 'REJECT')
    force_stop()
    scoring = status_json(instrument('verifyDictationScorerOnDevice'), 'sonare_fixture')
    require(scoring == {'mode': 'dictation-scoring', 'keyboardVariant': 'RIGHT',
                        'insertedNegation': 'WRONG', 'availableForAssessment': False},
            'Android dictation scorer did not establish all expected checks')
    force_stop()
    print('Android fixture: keyboard variant RIGHT, inserted negation WRONG, held from placement', flush=True)
    reviewed('cold-reviewed-before', 'seedReviewedBeforeTransition', 'REMEDIATE')
    reviewed('cold-reviewed-after', 'seedReviewedAfterTransition', 'DELAYED_TRANSFER')
    legacy('v1')
    legacy('v2')
    mismatched_legacy('kind', 'seedHistoricalWrongKind')
    mismatched_legacy('digest', 'seedHistoricalWrongDigest')


if __name__ == '__main__':
    try:
        main()
    except (AssertionError, subprocess.SubprocessError) as error:
        print(f'Cold-reopen failed: {error}', file=sys.stderr)
        raise SystemExit(1)
