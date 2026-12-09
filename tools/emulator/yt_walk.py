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
                # ---- (3)+(4) three videos: tap row -> IFrame player -> tap player once -> record player state, then transcript ----
                for vi in range(3):
                    sh('adb shell input swipe 540 700 540 1900 300', 20); time.sleep(2)
                    xml = dump('yt_03_v%d_list' % vi)
                    rows = sorted(clickables(xml, ymin=350, min_h=120), key=lambda r: r[1])
                    if len(rows) <= vi:
                        L('video %d: not enough rows (%d)' % (vi, len(rows))); break
                    x, y, h = rows[vi]
                    t_mark = time.strftime('%m-%d %H:%M:%S')
                    sh('adb shell input tap %d %d' % (x, y), 20); time.sleep(12)
                    xml = dump('yt_03_v%d_open' % vi)
                    for k in range(3):
                        if webview_bounds(xml): break
                        sh('adb shell input swipe 540 1600 540 1000 300', 20); time.sleep(2)
                        xml = dump('yt_03_v%d_scroll_%d' % (vi, k))
                    wb = webview_bounds(xml)
                    L('video %d webview bounds: %s' % (vi, wb))
                    shot('yt_03_v%d_player_visible' % vi)
                    if wb:
                        sh('adb shell input tap %d %d' % ((wb[0] + wb[2]) // 2, (wb[1] + wb[3]) // 2), 20)
                        time.sleep(10); shot('yt_03_v%d_after_tap' % vi); time.sleep(20); shot('yt_03_v%d_after_30s' % vi)
                    states = [s for s in ytlog(r'SonareYT') if s[:14] >= t_mark[:14] or True]
                    vid_lines = [s for s in states if 'SonareYT:' in s]
                    # only lines of the latest player (last onReady onward)
                    idx = max([i for i, s in enumerate(vid_lines) if 'onReady' in s] or [0])
                    cur = vid_lines[idx:]
                    L('video %d yt log:\n' % vi + '\n'.join(cur[-40:]))
                    st = [re.search(r'state=(-?\d+)', s).group(1) for s in cur if 'onState' in s]
                    errs = [re.search(r'code=(\d+)', s).group(1) for s in cur if 'onError' in s]
                    ready = any('onReady' in s for s in cur)
                    diag_st = [re.search(r'"st":(-?\d+)', s).group(1) for s in cur if 'diag v=' in s and '"st"' in s]
                    diag_t = [float(re.search(r'"t":([\d.]+)', s).group(1)) for s in cur if 'diag v=' in s and '"t"' in s]
                    diag_err = sorted(set(re.search(r'"err":("?[^,"]*"?)', s).group(1) for s in cur if 'diag v=' in s))
                    ifr = sorted(set(re.search(r'"iframe":"([^"]*)"', s).group(1) for s in cur if 'diag v=' in s))
                    ev = 'onReady=%s onState=%s onError=%s diag.state(last)=%s diag.maxTime=%s diag.err=%s iframe=%s' % (ready, st, errs, diag_st[-3:], max(diag_t) if diag_t else None, diag_err, ifr)
                    name = '3.%d player (video row %d)' % (vi, vi)
                    if '1' in st and diag_t and max(diag_t) > 1:
                        R(name, 'PASS', ev + ' (state 1 = PLAYING; audio not audible-verified)')
                    elif errs:
                        R(name, 'FAIL', 'IFrame error code(s) %s. %s' % (errs, ev))
                    else:
                        R(name, 'FAIL', 'never PLAYING. ' + ev)
                    xml = dump('yt_04_v%d_transcript' % vi)
                    for k in range(3):
                        if any('Transkript' in l for l in labels(xml)): break
                        sh('adb shell input swipe 540 1600 540 1000 300', 20); time.sleep(2)
                        xml = dump('yt_04_v%d_transcript_%d' % (vi, k))
                    shot('yt_04_v%d_transcript' % vi)
                    tl = [l for l in labels(xml) if 'Transkript' in l or 'Untertitel' in l]
                    caplog = [s for s in ytlog(r'SonareYTCap')]
                    R('4.%d transcript/caption (video row %d)' % (vi, vi), 'INFO', 'panel text: %s | app caption log (all so far): %s' % ([t[:140] for t in tl], ' // '.join(s[-70:] for s in caplog)[:600]))
                    # close this player again (tap the same row) so the next row index stays valid
                    sh('adb shell input swipe 540 700 540 1900 300', 20); time.sleep(2)
                    xml = dump('yt_03_v%d_close' % vi)
                    rows = sorted(clickables(xml, ymin=350, min_h=120), key=lambda r: r[1])
                    if len(rows) > vi:
                        sh('adb shell input tap %d %d' % (rows[vi][0], rows[vi][1]), 20); time.sleep(3)
    # ---- (5) daily session ORIGINALVIDEO ----
    back_to_dock()
fl = fatals()
R('crash check (FATAL in crash buffer for app package)', 'FAIL' if fl else 'PASS', (fl[0][:200] if fl else 'none') + ' alive=%s' % alive())
with open(OUT + '/yt_verdict.txt', 'w') as f:
    for c, s, e in res:
        f.write('%s | %s | %s\n' % (s, c, e))
    f.write('emulator evidence only (x86_64 API 34); audio cannot be heard on the CI emulator\n')
L('verdict written')
