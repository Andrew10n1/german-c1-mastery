#!/usr/bin/env python3
"""Seven-step emulator verification pass for Sonare (written 10 Dec 2026, Instinct, UNTESTED on a live emulator).

Evidence label: emulator (x86_64 API 34, -noaudio, no Google account), NOT a phone.
Usage (inside the android-emulator-runner script, after `adb install`):
    python3 tools/emulator/pass7.py [steps...]      e.g. pass7.py 1 2 4 5 7   (default: 1 2 4 5 7)
Steps 3 (audio decode) and 6 (YouTube) reuse existing code: see parse_instrumented.py and yt_walk.py.
Verdict vocabulary: PASS | FAIL | NOT-REACHED (route not found in UI: NOT an app verdict) | NOT-VERIFIABLE (emulator cannot show it) | INFO.
Writes emulator-shots/pass7_verdict.txt and pass7_log.txt. Changes no app code. Exits nonzero when a required check fails or is unreached.
"""
import re, subprocess, sys, time, os
PKG = 'com.aistudio.germanc1.vxmqpl.debug'
OUT = 'emulator-shots'
os.makedirs(OUT, exist_ok=True)
log = open(OUT + '/pass7_log.txt', 'a')
res = []
def L(s):
    log.write(s + '\n'); log.flush()
def R(check, status, ev=''):
    res.append((check, status, ev)); L('RESULT %s: %s | %s' % (check, status, ev))
    with open(OUT + '/pass7_verdict.txt', 'a') as f:
        f.write('%-55s %-15s %s\n' % (check, status, ev[:400].replace('\n', ' ')))
def sh(cmd, timeout=40):
    try:
        return subprocess.run(cmd, shell=True, timeout=timeout, capture_output=True, text=True)
    except Exception as e:
        L('ERR %s %s' % (cmd, e)); return None
def out(cmd, timeout=40):
    r = sh(cmd, timeout); return (r.stdout if r else '') or ''
def shot(name):
    sh('adb exec-out screencap -p > %s/%s.png' % (OUT, name), 40)
def dump(name):
    path = '%s/%s.xml' % (OUT, name)
    if os.path.exists(path): os.remove(path)
    for cmd in ('adb shell rm -f /sdcard/p7.xml', 'adb shell uiautomator dump /sdcard/p7.xml',
                'adb pull /sdcard/p7.xml %s' % path):
        r = sh(cmd, 40)
        if not r or r.returncode != 0:
            L('UI capture unavailable: %s' % name)
            return ''
    try:
        return open('%s/%s.xml' % (OUT, name), encoding='utf-8').read()
    except Exception:
        return ''
def nodes(xml):
    o = []
    for tag in re.findall(r'<node[^>]*/?>', xml):
        t = re.search(r'text="([^"]*)"', tag); d = re.search(r'content-desc="([^"]*)"', tag)
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        lab = (t.group(1) if t and t.group(1) else (d.group(1) if d else ''))
        if lab and b:
            o.append((lab, (int(b.group(1)) + int(b.group(3))) // 2, (int(b.group(2)) + int(b.group(4))) // 2))
    return o
def labels(xml): return [l for l, _, _ in nodes(xml)]
def has(xml, *subs): return any(any(s.lower() in l.lower() for s in subs) for l in labels(xml))
def tap(xml, needles, exact=False, ymin=0, ymax=99999):
    ns = nodes(xml)
    for needle in needles:
        for lab, x, y in ns:
            ok = lab.strip().lower() == needle.lower() if exact else needle.lower() in lab.lower()
            if ok and ymin <= y <= ymax:
                r = sh('adb shell input tap %d %d' % (x, y), 20)
                L('tap %r @%d,%d rc=%s' % (lab[:50], x, y, r.returncode if r else None))
                return r is not None and r.returncode == 0
    return False
def alive(): return bool(out('adb shell pidof ' + PKG).strip())
def fatals():
    return [l for l in out('adb logcat -d -b crash', 60).splitlines() if 'FATAL EXCEPTION' in l or PKG in l and 'AndroidRuntime' in l]
def launch(): sh('adb shell monkey -p %s -c android.intent.category.LAUNCHER 1' % PKG, 30)
def scroll_down(): sh('adb shell input swipe 540 1800 540 700 400', 20); time.sleep(2)
def scroll_up(): sh('adb shell input swipe 540 700 540 1900 300', 20); time.sleep(1)
TABS = ['Heute', 'Studio', 'Entdecken', 'Bibliothek']
def dock_present(xml):
    ls = [l.strip().lower() for l in labels(xml)]
    return sum(1 for t in TABS if t.lower() in ls) >= 3
def pass_onboarding(tag='onb'):
    for i in range(14):
        xml = dump('%s_%02d' % (tag, i))
        if dock_present(xml): return True
        if not tap(xml, ['Sonare öffnen', 'Später', 'Beginnen', 'Weiter', 'Überspringen', 'Fertig', 'Los']):
            sh('adb shell input swipe 540 1800 540 700 400', 20)
        time.sleep(6)
    return False
def to_tab(name):
    xml = dump('tab_' + name)
    return tap(xml, [name], exact=True, ymin=1800)
def find_label_by_scroll(needles, tabs=('Studio', 'Entdecken', 'Bibliothek', 'Heute'), scrolls=8, tag='find'):
    """Look for a label across dock tabs. Returns (xml, tab) or (None, None). Navigation helper only."""
    for t in tabs:
        to_tab(t); time.sleep(3)
        for k in range(scrolls):
            xml = dump('%s_%s_%d' % (tag, t, k))
            if has(xml, *needles): return xml, t
            scroll_down()
    return None, None

# ---------------------------------------------------------------- step 1
def step1():
    sh('adb logcat -c', 20)
    cleared = sh('adb shell pm clear ' + PKG, 30)
    if not cleared or cleared.returncode != 0 or cleared.stdout.strip() != 'Success':
        R('1 cold start', 'NOT-REACHED', 'pm clear did not confirm Success'); return False
    sh('adb shell am force-stop ' + PKG, 20); time.sleep(2)
    w = out('adb shell am start -W -n $(adb shell cmd package resolve-activity --brief %s | tail -1)' % PKG, 90)
    tt = re.search(r'TotalTime:\s*(\d+)', w)
    time.sleep(20); shot('s1_00_launched')
    a = alive()
    top = out('adb shell dumpsys activity activities | grep -E "topResumedActivity|ResumedActivity" | head -3')
    foreground = PKG in top
    dock = pass_onboarding('s1_onb')
    shot('s1_01_dock')
    f = fatals()
    ok = a and foreground and dock and not f
    R('1 cold start', 'PASS' if ok else 'FAIL', 'alive=%s foreground=%s dock_reached=%s fatal_lines=%d start_TotalTime_ms=%s' % (a, foreground, dock, len(f), tt.group(1) if tt else '?'))
    return dock

# ---------------------------------------------------------------- step 2
def step2():
    """Wraps the existing session_walk.py and turns its evidence into assertions."""
    for f in ('session_log.txt',):
        try: os.remove(OUT + '/' + f)
        except OSError: pass
    sh('timeout 1500 python3 tools/emulator/session_walk.py', 1560)
    slog = ''
    try: slog = open(OUT + '/session_log.txt', encoding='utf-8').read()
    except Exception: pass
    dumps = [f for f in os.listdir(OUT) if f.startswith('sess_') and f.endswith('.xml')]
    done = False; hit = None
    for f in sorted(dumps):
        t = open(OUT + '/' + f, encoding='utf-8', errors='ignore').read()
        if 'Sitzung geschafft' in t or 'Session geschafft' in t:
            done = True; hit = f; break
    deb = re.findall(r'DEBRIEF probe: (finished|STILL[^\n]*)', slog)
    dead = len(re.findall(r'UI UNCHANGED', slog))
    steps = len(re.findall(r'^step \d+:', slog, re.M))
    died = 'EMULATOR DIED' in slog
    nostart = 'FAIL: start button not found' in slog
    f = fatals()
    if died: st = 'NOT-REACHED'
    elif done and not f and 'finished' in deb: st = 'PASS'
    else: st = 'FAIL'
    R('2 daily session completes (completion screen + debrief)', st,
      'completion_screen=%s(%s) debrief=%s steps=%d dead_taps=%d start_button_missing=%s emulator_died=%s fatal=%d' % (done, hit, deb, steps, dead, nostart, died, len(f)))
    if dead: R('2b dead taps during session', 'INFO', '%d taps changed nothing (see sess_*_after.xml)' % dead)

# ---------------------------------------------------------------- step 4
def step4():
    sh('adb shell pm grant %s android.permission.RECORD_AUDIO' % PKG, 20)
    perm = 'android.permission.RECORD_AUDIO: granted=true' in out('adb shell dumpsys package ' + PKG, 40)
    R('4a RECORD_AUDIO granted via adb', 'INFO', 'granted=%s (adb grant skips the system dialog; the dialog itself is not exercised)' % perm)
    # Verified from source (10 Dec): Studio tile "Nachsprechen" (tag studio_tool_nachsprechen) -> HoerbuchShadowingScreen.
    # Consent card "Sprachaufnahme erlauben"; record button label is "Nachsprechen" and flips to "Aufnahme stoppen" while
    # SpeechRecognizer is listening. Recording goes through android.speech.SpeechRecognizer (GermanSpeechRecognizerController),
    # NOT a raw AudioRecord in the app uid, so dumpsys audio may show the recognition service package instead of the app.
    svc = sh('adb shell cmd package query-services --user 0 -a android.speech.RecognitionService', 30)
    svc_text = svc.stdout + svc.stderr if svc else ''
    with open(OUT + '/s4_recognition_services.txt', 'w') as f:
        f.write('returncode=%s\n%s' % (svc.returncode if svc else None, svc_text))
    has_svc = None
    if svc and svc.returncode == 0:
        if re.search(r'(?m)^\s*No services found\s*$', svc.stdout): has_svc = False
        elif 'ServiceInfo' in svc.stdout: has_svc = True
    R('4b0 SpeechRecognizer service query', 'INFO', 'service_present=%s; see raw query artifact' % has_svc)
    to_tab('Studio'); time.sleep(3)
    opened = False
    for k in range(10):
        x = dump('s4_studio_%d' % k)
        if tap(x, ['Nachsprechen'], exact=True, ymin=300): opened = True; time.sleep(8); break
        scroll_down()
    if not opened:
        R('4b mic recorder starts in app', 'NOT-REACHED', 'Studio tile "Nachsprechen" not found'); return
    shot('s4_00_entry'); xml = dump('s4_entry')
    if has(xml, 'Sprachaufnahme erlauben'):
        tap(xml, ['Sprachaufnahme erlauben']); time.sleep(3); xml = dump('s4_consent')
    shot('s4_01_consent_done')
    started = tap(xml, ['Nachsprechen'], exact=True, ymin=1200)   # the record button (bottom area), not the screen title
    time.sleep(5); shot('s4_02_recording')
    xml2 = dump('s4_rec')
    listening_ui = has(xml2, 'Aufnahme stoppen')
    errs = [l for l in labels(xml2) if any(k in l for k in ('Mikrofon-Berechtigung', 'Audio-Aufnahmefehler', 'Spracherkennung', 'Netzwerkfehler', 'Keine Sprache'))]
    d = out('adb shell dumpsys audio', 40); open(OUT + '/s4_dumpsys_audio.txt', 'w').write(d)
    rec_any = bool(re.search(r'(?i)recording (activity|configurations?)', d)) and 'source' in d.lower()
    if listening_ui and has_svc is not False: st = 'PASS'
    elif not started or not xml2: st = 'NOT-REACHED'
    elif has_svc is False: st = 'NOT-VERIFIABLE'
    elif has_svc is None or not perm: st = 'NOT-REACHED'
    else: st = 'FAIL'
    R('4b SpeechRecognizer listening UI', st,
      'tapped=%s optimistic_listening_ui=%s errors=%s audio_activity_hint=%s service_present=%s' % (started, listening_ui, errs, rec_any, has_svc))
    if listening_ui: tap(xml2, ['Aufnahme stoppen'])
    R('4c speech recognition result', 'NOT-VERIFIABLE', 'no controlled speech input; listening UI alone cannot verify recognition')
    sh('adb shell input keyevent 4', 20); time.sleep(2)

# ---------------------------------------------------------------- step 5
def model_files():
    cmd = 'adb shell run-as %s ls -l files/podcast-local-asr' % PKG
    r = sh(cmd, 30)
    if not r: return None
    if r.returncode != 0:
        # An absent directory is expected before the app first touches the repository.
        return {} if re.search(r'files/podcast-local-asr.*No such file or directory', r.stderr) else None
    files = {}
    for line in r.stdout.splitlines():
        f = line.split()
        if len(f) >= 8 and f[-1] in ('model.download', 'small-q5_1.bin', 'model.sha256') and f[4].isdigit():
            files[f[-1]] = int(f[4])
    return files


def work_jobs():
    r = sh('adb shell dumpsys jobscheduler', 40)
    if not r or r.returncode != 0 or 'Registered jobs' not in r.stdout: return None
    return len(re.findall(r'(?m)^ +JOB #.*' + re.escape(PKG) + r'/androidx.work.impl.background.systemjob.SystemJobService', r.stdout))


def step5():
    before = model_files(); jobs0 = work_jobs()
    to_tab('Studio'); time.sleep(3)
    opened = False
    for k in range(10):
        x = dump('s5_studio_%d' % k)
        if tap(x, ['Podcasts'], exact=True, ymin=300): opened = True; time.sleep(5); break
        scroll_down()
    xml = None
    if opened:
        episode_opened = False
        for k in range(12):
            x = dump('s5_list_%d' % k)
            if tap(x, ['FG073 Klimawandel in Seen'], exact=True): episode_opened = True; time.sleep(4); break
            scroll_down()
        if episode_opened:
            for k in range(12):
                x = dump('s5_ep_%d' % k)
                if has(x, 'Transkript erzeugen'): xml = x; break
                scroll_down()
    if not xml:
        R('5 Whisper model download flow', 'NOT-REACHED', 'no episode without published transcript found (card "Transkript erzeugen (KI, lokal)" absent)'); return
    shot('s5_00_card')
    cost = all(has(xml, label) for label in ('Whisper Small', '190 MB', 'WLAN'))
    unavailable = has(xml, 'nicht enthalten')
    offline = has(xml, 'Offline:')
    R('5a consent cost shown before download', 'PASS' if cost else 'FAIL', 'Whisper Small, 190 MB and WLAN shown=%s' % cost)
    time.sleep(8)
    after_decline = model_files(); jobs1 = work_jobs()
    probes_ok = before is not None and after_decline is not None and jobs0 is not None and jobs1 is not None
    decline = 'NOT-REACHED' if not probes_ok else ('PASS' if not before and not after_decline and jobs1 == jobs0 else 'FAIL')
    R('5b no model/job change without consent', decline, 'observed model directory %s -> %s; app WorkManager job count %s -> %s' % (before, after_decline, jobs0, jobs1))
    if unavailable or offline or decline != 'PASS':
        R('5c accept', 'NOT-REACHED', 'native library unavailable, network offline, or consent baseline unverified'); return
    # Tap only the source-verified background action, not the body text or a second route.
    accepted = False
    for k in range(5):
        target = dump('s5_start_%d' % k)
        if tap(target, ['Transkript vorbereiten'], exact=True): accepted = True; break
        scroll_down()
    if not accepted:
        R('5c accept', 'NOT-REACHED', 'background-action button not found'); return
    seen = []; grew = None
    t0 = time.time()
    while time.time() - t0 < 240:
        time.sleep(15)
        x = dump('s5_acc'); txt = ' | '.join(labels(x))
        for key in ('Sprachmodell wird geladen', 'Folge wird geladen', 'Audio wird vorbereitet', 'Transkribiert', 'Wartet auf', 'nicht geklappt', 'Fertig.'):
            if key in txt and key not in seen: seen.append(key); shot('s5_acc_%d' % len(seen))
        mf = model_files()
        if mf: grew = mf
        if 'nicht geklappt' in txt or 'Fertig.' in txt: break
        if 'Folge wird geladen' in seen or 'Transkribiert' in seen: break
    f = fatals()
    started = 'Sprachmodell wird geladen' in seen or bool(grew and (grew.get('model.download', 0) > 0 or grew.get('small-q5_1.bin', 0) > 0))
    failed = 'nicht geklappt' in seen or bool(f)
    R('5c download start after acceptance', 'PASS' if started and not failed else 'FAIL',
      'phases=%s observed_model_files=%s fatal_lines=%s' % (seen, grew, len(f)))
    installed = model_files()
    if installed and installed.get('small-q5_1.bin', 0) > 0:
        chk = sh('adb shell run-as %s sha256sum files/podcast-local-asr/small-q5_1.bin' % PKG, 60)
        expected = 'ae85e4a935d7a567bd102fe55afc16bb595bdb618e11b2fc7591bc08120411bb'
        ok = chk and chk.returncode == 0 and chk.stdout.split()[:1] == [expected]
        R('5d full model checksum', 'PASS' if ok else 'FAIL', 'installed model bytes=%s checksum matches=%s' % (installed['small-q5_1.bin'], bool(ok)))
    else:
        R('5d full model checksum', 'INFO', 'full installation not observed in bounded download-start probe; not verified')
    # cancel so later steps are not slowed
    x = dump('s5_cancel'); tap(x, ['Abbrechen'])

# ---------------------------------------------------------------- step 7
def step7():
    try:
        cmds = ['adb shell cmd connectivity airplane-mode enable', 'adb shell svc wifi disable', 'adb shell svc data disable']
        toggles = [sh(cmd, 20) for cmd in cmds]; time.sleep(6)
        network = sh('adb shell dumpsys connectivity', 30)
        with open(OUT + '/s7_connectivity.txt', 'w') as f:
            f.write(network.stdout if network else '')
        offline = all(r is not None and r.returncode == 0 for r in toggles) and bool(
            network and network.returncode == 0 and re.search(r'(?mi)^\s*Active default network:\s*(?:none|null)\s*$', network.stdout))
        if not offline:
            R('7 offline cold start', 'NOT-REACHED', 'no confirmed transition to no default network; see connectivity artifact'); return
        sh('adb logcat -c', 20); sh('adb shell am force-stop ' + PKG, 20); time.sleep(2)
        launch(); time.sleep(25); shot('s7_00_launch_offline')
        a = alive(); dock = pass_onboarding('s7_onb'); shot('s7_01_dock')
        to_tab('Heute'); time.sleep(2)
        xml = dump('s7_home')
        heute = dock_present(xml) and has(xml, 'Jetzt eintauchen', 'Ziel erreicht', 'Geschichte entdecken')
        start = has(xml, 'Jetzt eintauchen')
        f = fatals()
        R('7 offline cold start: app launches, dock and Heute render, no crash', 'PASS' if (a and dock and heute and not f) else 'FAIL',
          'offline_confirmed=%s alive=%s dock=%s heute=%s start_button_visible=%s fatal=%d' % (offline, a, dock, heute, start, len(f)))
        # Does the daily session itself open offline? (evidence, not part of the pass/fail above)
        if start:
            tap(xml, ['Jetzt eintauchen']); time.sleep(14); shot('s7_02_session_offline')
            x2 = dump('s7_session'); err = has(x2, 'Verbindung', 'Offline', 'nicht geklappt', 'Fehler')
            R('7b daily session opens offline', 'INFO', 'screen_shows_error_text=%s labels=%s' % (err, ' | '.join(labels(x2))[:250]))
    finally:
        sh('adb shell cmd connectivity airplane-mode disable', 20)
        sh('adb shell svc wifi enable', 20); sh('adb shell svc data enable', 20)

if __name__ == '__main__':
    want = sys.argv[1:] or ['1', '2', '4', '5', '7']
    table = {'1': step1, '2': step2, '4': step4, '5': step5, '7': step7}
    if os.path.exists(OUT + '/pass7_verdict.txt'): os.remove(OUT + '/pass7_verdict.txt')
    for s in want:
        if s in ('3', '6'):
            R('%s' % s, 'INFO', 'step 3 -> parse_instrumented.py (existing gradle probes); step 6 -> yt_walk.py'); continue
        try:
            L('=== step %s' % s)
            if s == '1' and table[s]() is False: break
            if s != '1': table[s]()
        except Exception as e:
            R('step %s harness error' % s, 'NOT-REACHED', repr(e)[:200])
    L('DONE')
    if not res: sys.exit(1)
    with open(OUT + '/pass7_verdict.txt') as f: print(f.read())
    sys.exit(int(any(status in ('FAIL', 'NOT-REACHED') for _, status, _ in res)))
