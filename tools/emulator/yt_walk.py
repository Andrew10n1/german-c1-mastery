import re, subprocess, time, os
# YouTube channels smoke walk (9 Dec 2026). Emulator evidence (x86_64 API 34), NOT a phone, audio is NOT audible-verified.
# Self-contained copy of the rc_walk helpers (rc_walk.py runs its whole walk at import, so it cannot be imported).
# Never aborts on a missing label: every check is recorded as PASS/FAIL/NOTE in yt_verdict.txt with its evidence.
PKG = 'com.aistudio.germanc1.vxmqpl.debug'
OUT = 'emulator-shots'
os.makedirs(OUT, exist_ok=True)
log = open(OUT + '/yt_log.txt', 'a')
res = []   # (check, status, evidence)
def L(s):
    log.write(s + '\n'); log.flush()
def R(check, status, ev=''):
    res.append((check, status, ev)); L('RESULT %s: %s %s' % (check, status, ev))
def sh(cmd, timeout=40):
    try:
        return subprocess.run(cmd, shell=True, timeout=timeout, capture_output=True, text=True)
    except Exception as e:
        L('ERR %s %s' % (cmd, e)); return None
def shot(name):
    sh('adb exec-out screencap -p > %s/%s.png' % (OUT, name), 40)
def dump(name):
    sh('adb shell uiautomator dump /sdcard/t.xml', 40)
    sh('adb pull /sdcard/t.xml %s/%s.xml' % (OUT, name), 20)
    try:
        return open('%s/%s.xml' % (OUT, name), encoding='utf-8').read()
    except Exception:
        return ''
def nodes(xml):
    out = []
    for tag in re.findall(r'<node[^>]*/?>', xml):
        t = re.search(r'text="([^"]*)"', tag); d = re.search(r'content-desc="([^"]*)"', tag)
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        lab = (t.group(1) if t and t.group(1) else (d.group(1) if d else ''))
        if lab and b:
            out.append((lab, (int(b.group(1)) + int(b.group(3))) // 2, (int(b.group(2)) + int(b.group(4))) // 2))
    return out
def labels(xml):
    return [l for l, _, _ in nodes(xml)]
def clickables(xml, ymin=0, min_h=120):
    out = []
    for tag in re.findall(r'<node[^>]*/?>', xml):
        if 'clickable="true"' not in tag:
            continue
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if not b:
            continue
        x1, y1, x2, y2 = (int(b.group(i)) for i in range(1, 5))
        if (y1 + y2) // 2 >= ymin and (y2 - y1) >= min_h:
            out.append(((x1 + x2) // 2, (y1 + y2) // 2, (y2 - y1)))
    return out
def webview_bounds(xml):
    for tag in re.findall(r'<node[^>]*/?>', xml):
        if 'android.webkit.WebView' in tag:
            b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
            if b:
                return tuple(int(b.group(i)) for i in range(1, 5))
    return None
def tap(xml, needles, exact=False, ymin=0):
    ns = nodes(xml)
    for needle in needles:
        for lab, x, y in ns:
            ok = lab.strip().lower() == needle.lower() if exact else needle.lower() in lab.lower()
            if ok and y >= ymin:
                sh('adb shell input tap %d %d' % (x, y), 20); L('tap "%s" at %d,%d' % (lab[:50], x, y)); return True
    return False
def alive():
    r = sh('adb shell pidof %s' % PKG, 20)
    return bool(r and r.stdout.strip())
def fatals():
    r = sh('adb logcat -d -b crash', 40)
    txt = (r.stdout if r else '') or ''
    return [l for l in txt.splitlines() if PKG in l and 'FATAL' in l]
def launch():
    sh('adb shell monkey -p %s -c android.intent.category.LAUNCHER 1' % PKG, 30)
def ytlog(pattern=r'SonareYT'):
    r = sh('adb logcat -d -b all -v time', 60)
    return [l for l in ((r.stdout if r else '') or '').splitlines() if re.search(pattern, l)]
TABS = ['Heute', 'Studio', 'Entdecken', 'Bibliothek']
def dock_present(xml):
    ls = [l.strip().lower() for l in labels(xml)]
    return sum(1 for t in TABS if t.lower() in ls) >= 3
def pass_onboarding():
    for i in range(14):
        xml = dump('yt_onb_%02d' % i)
        if dock_present(xml):
            return True
        if not tap(xml, ['Sonare öffnen', 'Später', 'Beginnen', 'Weiter', 'Überspringen', 'Fertig', 'Los']):
            sh('adb shell input swipe 540 1800 540 700 400', 20)
        time.sleep(6)
    return False
def to_studio():
    for _ in range(2):
        xml = dump('yt_dock')
        if tap(xml, ['Studio'], exact=True, ymin=1800):
            break
        sh('adb shell input keyevent 4', 20); time.sleep(2)
    time.sleep(3)
    for _ in range(6):
        sh('adb shell input swipe 540 800 540 1900 300', 20); time.sleep(1)
def open_podcasts():
    for attempt in range(3):
        to_studio()
        for k in range(11):
            xml = dump('yt_tile_%d_%d' % (attempt, k))
            if tap(xml, ['Nachrichtenvideos'], ymin=300):
                time.sleep(6); return True
            if k < 10:
                sh('adb shell input swipe 540 2050 540 450 400', 20); time.sleep(2)
    return False
def back_to_dock():
    for _ in range(6):
        xml = dump('yt_btd')
        if dock_present(xml):
            return
        if any('verlassen' in l for l in labels(xml)):
            tap(xml, ['Verlassen'], exact=True); time.sleep(3); continue
        sh('adb shell input keyevent 4', 20); time.sleep(3)
    if not alive():
        launch(); time.sleep(12)

sh('adb logcat -c', 20)
sh('adb shell am force-stop %s' % PKG, 20); time.sleep(2)
launch(); time.sleep(15)
if not pass_onboarding():
    R('0 dock reached', 'FAIL', 'onboarding did not reach the dock')
else:
    R('0 dock reached', 'PASS')
    online = False
    # ---- (1) Podcasts screen shows 'YouTube / Kanäle' + Easy German ----
    if not open_podcasts():
        R('1 Podcasts screen opened', 'FAIL', 'Studio tile (Nachrichtenvideos) not found')
    else:
        found = False
        for k in range(14):
            xml = dump('yt_pod_%02d' % k)
            labs = labels(xml)
            online = online or not any('Du bist offline' in l for l in labs)
            if any(l.strip() == 'Kanäle' for l in labs) and any(l.strip() == 'Easy German' for l in labs):
                found = True; shot('yt_01_channels_section'); L('section labels: ' + ' | '.join(l[:40] for l in labs)[:700]); break
            sh('adb shell input swipe 540 1700 540 800 400', 20); time.sleep(2)
        if not found:
            shot('yt_01_not_found')
            R('1 YouTube / Kanäle section with Easy German', 'FAIL', 'not found after 14 scrolls')
        else:
            kick = any(l.strip() == 'YouTube' for l in labels(xml))
            R('1 YouTube / Kanäle section with Easy German', 'PASS', 'title "Kanäle" + card "Easy German" in UI dump; kicker "YouTube" present=%s' % kick)
            # ---- (2) channel feed list ----
            tap(xml, ['Easy German'], exact=True, ymin=200)
            time.sleep(15)
            shot('yt_02_channel'); xml = dump('yt_02_channel')
            labs = labels(xml); L('channel labels: ' + ' | '.join(l[:60] for l in labs)[:900])
            feedlog = ytlog(r'SonareYTFeed'); L('feed log: ' + ' // '.join(feedlog[-4:]))
            if any('nicht laden' in l for l in labs):
                R('2 channel lists real videos', 'FAIL', 'error state shown; app log: %s' % ' // '.join(feedlog[-2:])[:300])
            else:
                vids = [c for c in clickables(xml, ymin=350, min_h=120)]
                dates = [l for l in labs if re.fullmatch(r'20\d\d-\d\d-\d\d', l.strip())]
                titles = [l for l in labs if len(l) > 15 and 'YouTube' not in l and 'Easy German' != l]
                if vids and dates:
                    R('2 channel lists real videos', 'PASS', 'video rows=%d dates=%s first titles=%s app log: %s' % (len(vids), dates[:3], [t[:60] for t in titles[:3]], ' // '.join(feedlog[-1:])[:200]))
                else:
                    R('2 channel lists real videos', 'FAIL', 'no video rows/dates in dump; labels: ' + ' | '.join(l[:40] for l in labs)[:300])
                # ---- (3) tap a video -> IFrame player ----
                if vids:
                    x, y, h = vids[0]
                    sh('adb shell input tap %d %d' % (x, y), 20); time.sleep(12)
                    shot('yt_03_player_loading'); xml = dump('yt_03_player_loading')
                    # scroll so the player is on screen
                    for k in range(3):
                        if webview_bounds(xml): break
                        sh('adb shell input swipe 540 1600 540 1000 300', 20); time.sleep(2)
                        xml = dump('yt_03_scroll_%d' % k)
                    wb = webview_bounds(xml)
                    L('webview bounds: %s' % (wb,))
                    shot('yt_03_player_visible')
                    states = ytlog(r'SonareYT\b|SonareYT:')
                    L('yt log after load: ' + ' // '.join(s[-120:] for s in states[-12:]))
                    if wb:
                        cx, cy = (wb[0] + wb[2]) // 2, (wb[1] + wb[3]) // 2
                        sh('adb shell input tap %d %d' % (cx, cy), 20); time.sleep(8)
                        shot('yt_03_after_tap1')
                        xml = dump('yt_03_after_tap1')
                        sh('adb shell input tap %d %d' % (cx, cy), 20)   # second tap in case the first only revealed the overlay
                        time.sleep(10); shot('yt_03_after_tap2'); time.sleep(20); shot('yt_03_playing_30s')
                    else:
                        L('no WebView node found in dump')
                    time.sleep(5)
                    states = ytlog(r'SonareYT')
                    L('yt log full:\n' + '\n'.join(states[-60:]))
                    st = [re.search(r'state=(-?\d+)', s).group(1) for s in states if 'onState' in s]
                    errs = [re.search(r'code=(\d+)', s).group(1) for s in states if 'onError' in s]
                    ready = any('onReady' in s for s in states)
                    times = [float(re.search(r's=([\d.]+)', s).group(1)) for s in states if 'onTime' in s]
                    diag_st = [re.search(r'"st":(-?\d+)', s).group(1) for s in states if 'diag v=' in s and '"st"' in s]
                    diag_t = [float(re.search(r'"t":([\d.]+)', s).group(1)) for s in states if 'diag v=' in s and '"t"' in s]
                    st = st + ['diag:' + x for x in diag_st[-6:]]
                    L('diag lines: ' + ' // '.join(s[-170:] for s in states if 'diag v=' in s)[-1500:])
                    times = times + diag_t
                    ev = 'onReady=%s states=%s errorCodes=%s maxTimeSec=%s' % (ready, st, errs, max(times) if times else None)
                    if errs:
                        R('3 player reaches playing', 'FAIL', 'IFrame error code(s) %s. %s' % (errs, ev))
                    elif ('1' in st or 'diag:1' in st) and times and max(times) > 1:
                        R('3 player reaches playing', 'PASS', ev + ' (state 1 = PLAYING; audio not audible-verified)')
                    elif ready:
                        R('3 player reaches playing', 'FAIL', 'player ready but never PLAYING. ' + ev)
                    else:
                        R('3 player reaches playing', 'FAIL', 'IFrame player never became ready. ' + ev + ' | other: ' + ' // '.join(s[-100:] for s in states if 'console' in s or 'http' in s or 'webview error' in s)[:500])
                    # ---- (4) transcript ----
                    xml = dump('yt_04_transcript')
                    for k in range(3):
                        if any('Transkript' in l for l in labels(xml)): break
                        sh('adb shell input swipe 540 1600 540 1000 300', 20); time.sleep(2)
                        xml = dump('yt_04_transcript_%d' % k)
                    shot('yt_04_transcript')
                    tl = [l for l in labels(xml) if 'Transkript' in l or 'Untertitel' in l or 'Quelle:' in l]
                    caplog = ytlog(r'SonareYTCap')
                    L('caption log: ' + ' // '.join(caplog))
                    R('4 transcript/caption (app side)', 'INFO', 'panel text: %s | app caption log: %s' % ([t[:140] for t in tl], ' // '.join(s[-110:] for s in caplog)[:500]))
    # ---- (5) daily session ORIGINALVIDEO ----
    back_to_dock()
fl = fatals()
R('crash check (FATAL in crash buffer for app package)', 'FAIL' if fl else 'PASS', (fl[0][:200] if fl else 'none') + ' alive=%s' % alive())
with open(OUT + '/yt_verdict.txt', 'w') as f:
    for c, s, e in res:
        f.write('%s | %s | %s\n' % (s, c, e))
    f.write('emulator evidence only (x86_64 API 34); audio cannot be heard on the CI emulator\n')
L('verdict written')
