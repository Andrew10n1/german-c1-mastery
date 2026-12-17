"""Synthetic receipts only. Drive the released UI path outside instrumentation."""
import hashlib
import json
import re
import subprocess
import sys
import time

from daily_journey_qa import (BEGIN, PKG, adb, home, labels, launch,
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
            'seedLegacyMixedCheckIn': 'legacy'}[method]
    require(seeded.get('mode') == mode, 'Instrumentation seeded a different synthetic mode')
    if mode == 'legacy':
        require(re.fullmatch(r'placement:check-in:[a-f0-9]{64}', seeded.get('receiptId', '')),
                'Expected exact hashed v1 legacy receipt identity')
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


def find_scrolling(ns, *texts):
    for _ in range(12):
        button = exact(ns, *texts)
        if button is not None:
            return button
        scroll(ns, 'down')
        ns = snapshot()
    raise AssertionError('Visible control not found while scrolling: ' + texts[0])


def open_legacy(stem):
    launch()
    ns = wait(stem + '-heute', home)
    tap(find_scrolling(ns, 'Fortschritt öffnen', 'Fortschritt'))
    ns = wait(stem + '-fortschritt', lambda n: has(n, 'Wo du gerade stehst.'))
    tap(find_scrolling(ns, 'Check-in starten'))
    ns = wait(stem + '-receipt', lambda n: has(n, LEGACY_TITLE) and has(n, LEGACY_NOTE))
    require(not any(re.match(r'^Frage \d+', x) for x in labels(ns)) and
            not any(n.get('resource-id', '').endswith(('placement_prompt', 'placement_band', 'placement_finishing'))
                    for n in ns), 'Legacy receipt screen includes a new assessment')
    return ns


def legacy():
    before = clean_and_seed('seedLegacyMixedCheckIn')
    require(before.get('draftPresent') is True and bool(before.get('draftDigest')) and
            before.get('decisionsCount') == 1 and before.get('levelsCount') == 1,
            'Legacy fixture did not leave a mixed draft to exercise')
    open_legacy('cold-legacy-first')
    force_stop(required_live=True)
    require(checkpoint() == before, 'Legacy first open changed the draft, evidence, history or mastery')
    ns = open_legacy('cold-legacy-reopen')
    force_stop(required_live=True)
    require(checkpoint() == before, 'Legacy cold reopen changed the draft, evidence, history or mastery')
    # Exercise the one explicit allowed draft-only cleanup separately.
    ns = open_legacy('cold-legacy-before-explicit-leave')
    button = exact(ns, 'Weiter')
    require(button is not None, 'Legacy receipt has no explicit Weiter')
    tap(button)
    wait('cold-legacy-after-explicit-leave', lambda n: not has(n, LEGACY_TITLE) and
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
    print('cold-legacy: same receipt on both launches; no new writes; explicit leave cleared only draft', flush=True)


def main():
    listed = adb('shell', 'pm', 'list', 'instrumentation').decode('utf-8')
    require(f'instrumentation:{RUNNER} (target={PKG})' in listed, 'Exact debug test runner missing')
    require(adb('shell', 'settings', 'get', 'global', 'airplane_mode_on').strip() == b'1',
            'Guest airplane mode is not on')
    for command in ('iptables', 'ip6tables'):
        adb('shell', command, '-C', 'OUTPUT', '!', '-o', 'lo', '-j', 'REJECT')
    reviewed('cold-reviewed-before', 'seedReviewedBeforeTransition', 'REMEDIATE')
    reviewed('cold-reviewed-after', 'seedReviewedAfterTransition', 'DELAYED_TRANSFER')
    legacy()


if __name__ == '__main__':
    try:
        main()
    except (AssertionError, subprocess.SubprocessError) as error:
        print(f'Cold-reopen failed: {error}', file=sys.stderr)
        raise SystemExit(1)
