import re, subprocess, time, os, sys
# Release-candidate walk (5 Dec 2026, Instinct). Emulator evidence (x86_64 API 34), not a physical phone.
# Hard fails: app process dead, or FATAL EXCEPTION / ANR for the app package in logcat.
# Soft notes: a label not found (UI text changed). Writes emulator-shots/rc_verdict.txt + rc_log.txt.
PKG = 'com.aistudio.germanc1.vxmqpl.debug'
OUT = 'emulator-shots'
os.makedirs(OUT, exist_ok=True)
log = open(OUT + '/rc_log.txt', 'a')
fails, notes, passes = [], [], []
def L(s):
    log.write(s + '\n'); log.flush()
    # 12 Dec 2026: mirror to stdout with a clock so a walk that hits the job timeout (no verdict file,
    # artifacts unreadable from cloud sessions) still shows in the job log where the time went.
    print('[rc %s] %s' % (time.strftime('%H:%M:%S'), s[:300]), flush=True)
def sh(cmd, timeout=40):
    try:
        return subprocess.run(cmd, shell=True, timeout=timeout, capture_output=True, text=True)
    except Exception as e:
        L('ERR %s %s' % (cmd, e)); return None
def shot(name):
    sh('adb exec-out screencap -p > %s/%s.png' % (OUT, name), 40)
def dump(name):
    # 12 Dec 2026: remove the previous dump first, so a failed dump ("could not get idle state" while an animation
    # runs) can never be read as the PREVIOUS screen; retry twice before giving up. Slow or failed dumps are logged.
    t0 = time.time()
    out = 'no result'
    for attempt in range(3):
        sh('adb shell rm -f /sdcard/t.xml', 20)
        r = sh('adb shell uiautomator dump /sdcard/t.xml', 40)
        out = ((r.stdout or '') + (r.stderr or '')).strip() if r else 'no result'
        if 'dumped' in out:
            break
        time.sleep(2)
    if time.time() - t0 > 8 or 'dumped' not in out:
        L('dump %s: %.1fs %s' % (name, time.time() - t0, out[:120]))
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
# rc-7 (6 Dec 2026): clickable nodes with size, for card taps without knowing labels.
def clickables(xml, ymin=0, min_h=150):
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
# rc-7 owner gate: placeholder fixture strings must never be visible in the shipped UI.
FORBIDDEN = ['Testquelle', 'Kurzbeschreibung zum Inhalt']
def no_placeholders(step, xml):
    for bad in FORBIDDEN:
        if bad in xml:
            fails.append('%s: placeholder label visible: %s' % (step, bad))
def blank_check(step, xml):
    if len(labels(xml)) <= 2:
        fails.append('%s: blank screen (<=2 labels)' % step)
def tap(xml, needles, exact=False, ymin=0):
    ns = nodes(xml)
    for needle in needles:
        for lab, x, y in ns:
            ok = lab.strip().lower() == needle.lower() if exact else needle.lower() in lab.lower()
            if ok and y >= ymin:
                sh('adb shell input tap %d %d' % (x, y), 20); L('tap "%s" at %d,%d' % (lab[:50], x, y)); return True
    return False
def tap_btn(xml, prefixes, ymin=0):
    # Buttons only: short labels that START with the word, so passage text containing it never matches.
    for pre in prefixes:
        for lab, x, y in nodes(xml):
            l = lab.strip()
            if len(l) <= 32 and l.lower().startswith(pre.lower()) and y >= ymin:
                sh('adb shell input tap %d %d' % (x, y), 20); L('tap btn "%s" at %d,%d' % (l, x, y)); return True
    return False
def alive():
    r = sh('adb shell pidof %s' % PKG, 20)
    return bool(r and r.stdout.strip())
def fatal_since_clear():
    r = sh('adb logcat -d -b crash', 40)
    txt = (r.stdout if r else '') or ''
    r2 = sh('adb logcat -d -b all -s ActivityManager:E AndroidRuntime:E WindowManager:I', 40)
    txt2 = (r2.stdout if r2 else '') or ''
    bad = [l for l in (txt + '\n' + txt2).splitlines() if (PKG in l or 'am_anr' in l) and ('FATAL' in l or 'ANR in' in l)]
    return bad
def check(step):
    ok = alive(); bad = fatal_since_clear()
    if not ok:
        fails.append('%s: app process not running' % step)
    if bad:
        fails.append('%s: crash/ANR in logcat: %s' % (step, bad[0][:160]))
    if ok and not bad:
        passes.append(step)
    L('CHECK %s alive=%s fatal=%d' % (step, ok, len(bad)))
    return ok and not bad
def launch():
    sh('adb shell monkey -p %s -c android.intent.category.LAUNCHER 1' % PKG, 30)
TABS = ['Heute', 'Studio', 'Entdecken', 'Bibliothek']
def labels(xml):
    return [l for l, _, _ in nodes(xml)]
def dock_present(xml):
    ls = [l.strip().lower() for l in labels(xml)]
    return sum(1 for t in TABS if t.lower() in ls) >= 3
def pass_onboarding():
    for i in range(14):
        xml = dump('rc_onb_%02d' % i)
        if dock_present(xml):
            return True
        if not tap(xml, ['Sonare öffnen', 'Später', 'Beginnen', 'Weiter', 'Überspringen', 'Fertig', 'Los']):
            sh('adb shell input swipe 540 1800 540 700 400', 20)
        time.sleep(6)
    return False
def walk_tabs(prefix):
    for t in TABS:
        xml = dump('%s_%s_pre' % (prefix, t))
        if not tap(xml, [t], exact=True, ymin=1800):
            notes.append('%s: tab %s not found' % (prefix, t)); continue
        time.sleep(6); shot('%s_%s_0' % (prefix, t))
        xml_a = dump('%s_%s_0' % (prefix, t))
        blank_check('%s tab %s' % (prefix, t), xml_a)
        no_placeholders('%s tab %s' % (prefix, t), xml_a)
        for k in (1, 2):
            sh('adb shell input swipe 540 1900 540 700 400', 20); time.sleep(3)
        shot('%s_%s_2' % (prefix, t))
        check('%s tab %s' % (prefix, t))
# Studio tool tiles sit below the fold: scroll Studio, tap the tile, look, come back.
# Exams are hidden behind ExamFeature.enabled=false (7 Dec 2026, Instinct; owner order):
# the Studio 'Prüfung' tile is not shown, so the walk must not look for it.
# 7 Dec 2026 (UX audit slice A5): 'Wiederholung' and 'Vokabelkarten' opened the same route, so Studio now has
# ONE tile 'Vokabelkarten' (detail: "N Karten fällig · M gesammelt") and the new tile 'Nachsprechen'
# (opens the real-voice shadowing round). 'Aussprache' now reads "Wörter anhören, IPA lesen".
TILES = ['Fortschritt', 'Aussprache', 'Nachsprechen', 'Alltagsdeutsch', 'Schreibaufgaben', 'Lehrwerk', 'Vokabelkarten']
# Entdecken owns consumption shelves; keep their checks on the visible user routes.
def open_studio():
    xml = dump('tmp_dock')
    return tap(xml, ['Studio'], exact=True, ymin=1800)
def to_dock_studio():
    if not alive():
        launch(); time.sleep(10)
    for _ in range(2):
        if open_studio():
            break
        sh('adb shell input keyevent 4', 20); time.sleep(2)
    time.sleep(3)
    for _ in range(6):
        sh('adb shell input swipe 540 800 540 1900 300', 20); time.sleep(1)
# Test tags are not exposed in uiautomator dumps, so match the tile label or its subtitle.
TILE_NEEDLES = {
    'Prüfung': ['Prüfung', 'C1-Modelltest'],
    'Fortschritt': ['Fortschritt'],
    'Aussprache': ['Aussprache'],
    'Nachsprechen': ['Nachsprechen'],
    # 12 Dec 2026: everyday spoken German core (Studio > Hören & Sprechen).
    'Alltagsdeutsch': ['Alltagsdeutsch'],
    'Lehrwerk': ['Lehrwerk'],
    'Vokabelkarten': ['Vokabelkarten'],
    'Schreibaufgaben': ['Textsorten üben'],
}
def open_tile(prefix, tile):
    needles = TILE_NEEDLES.get(tile, [tile])
    # Robust scan (6 Dec 2026, main's call): the old 5-swipe single pass sat exactly at the
    # scroll margin and missed bottom tiles on slow emulators. Now up to 3 rounds from the
    # top, 10 longer swipes each, with a final dump after the last swipe.
    for attempt in range(3):
        to_dock_studio()
        for k in range(11):
            xml = dump('%s_ot_%s_%d_%d' % (prefix, tile, attempt, k))
            if tap(xml, needles, exact=False, ymin=220):
                time.sleep(6); return True
            if k in (0, 5, 10):
                L('open_tile %s attempt %d dump %d labels: %s' % (tile, attempt, k, ' | '.join(l[:24] for l in labels(xml))[:400]))
            if k < 10:
                sh('adb shell input swipe 540 2050 540 450 400', 20); time.sleep(2)
    return False
# Hörbuch (7 Dec 2026): open a clip, play it for real, reveal the text. Evidence = the clock moves
# off 0:00 (MediaPlayer really decoded the bundled mp3) and the transcript toggle flips its label.
def walk_hoerbuch(prefix):
    xml = dump('%s_hb_list' % prefix)
    L('hoerbuch list labels: ' + ' | '.join(l[:40] for l in labels(xml))[:700])
    if not any('Echte Stimmen' in l for l in labels(xml)):
        fails.append('%s hoerbuch: library header not shown' % prefix); return
    # Nachsprechen (7 Dec 2026): the real-voice shadowing entry must open with a model to play.
    if tap(xml, ['Nachsprechen'], exact=True, ymin=300):
        time.sleep(3)
        xml_s = dump('%s_hb_shadow' % prefix)
        shot('%s_hb_shadow' % prefix)
        L('nachsprechen labels: ' + ' | '.join(l[:40] for l in labels(xml_s))[:500])
        if not any('Vorbild anhören' in l for l in labels(xml_s)):
            fails.append('%s nachsprechen: no model-voice control (Vorbild anhören)' % prefix)
        check('%s nachsprechen' % prefix)
        sh('adb shell input keyevent 4', 20); time.sleep(2)
        xml = dump('%s_hb_list2' % prefix)
        if not any('Echte Stimmen' in l for l in labels(xml)):
            notes.append('%s: back from Nachsprechen did not return to the Hörbuch library' % prefix)
            back_to_dock(); return
    else:
        fails.append('%s hoerbuch: Nachsprechen entry not found' % prefix)
    # Nacherzählen (8 Dec 2026): opens with a clip to play; playing must work (recording needs a speech service the emulator lacks).
    if tap(xml, ['Nacherzählen'], exact=True, ymin=300):
        time.sleep(3)
        xml_r = dump('%s_hb_retell' % prefix)
        shot('%s_hb_retell' % prefix)
        L('nacherzaehlen labels: ' + ' | '.join(l[:40] for l in labels(xml_r))[:500])
        if not tap(xml_r, ['Ausschnitt anhören'], exact=True, ymin=300):
            fails.append('%s nacherzaehlen: no "Ausschnitt anhören" control' % prefix)
        else:
            time.sleep(4)
            xml_r = dump('%s_hb_retell_playing' % prefix)
            if not any(l.strip() == 'Pause' for l in labels(xml_r)):
                fails.append('%s nacherzaehlen: clip did not start (no Pause control)' % prefix)
            else:
                passes.append('%s nacherzaehlen clip plays' % prefix)
        check('%s nacherzaehlen' % prefix)
        sh('adb shell input keyevent 4', 20); time.sleep(2)
        xml = dump('%s_hb_list3' % prefix)
        if not any('Echte Stimmen' in l for l in labels(xml)):
            notes.append('%s: back from Nacherzählen did not return to the Hörbuch library' % prefix)
            back_to_dock(); return
    else:
        fails.append('%s hoerbuch: Nacherzählen entry not found' % prefix)
    if not any('Niedermaier' in l for l in labels(xml)):
        # The library header is taller since the Nacherzählen button: scroll once to reach the first clip row.
        sh('adb shell input swipe 540 1700 540 1100 400', 20); time.sleep(2)
        xml = dump('%s_hb_list4' % prefix)
    if not tap(xml, ['Niedermaier'], ymin=300):
        fails.append('%s hoerbuch: no clip row found' % prefix); return
    time.sleep(3)
    xml = dump('%s_hb_player' % prefix)
    shot('%s_hb_player' % prefix)
    if not any('Text einblenden' in l for l in labels(xml)):
        fails.append('%s hoerbuch: player controls missing' % prefix); return
    if not tap(xml, ['Abspielen'], exact=True, ymin=300):
        fails.append('%s hoerbuch: play button not found' % prefix); return
    time.sleep(5)
    xml = dump('%s_hb_playing' % prefix)
    shot('%s_hb_playing' % prefix)
    clock = [l for l in labels(xml) if re.fullmatch(r'\d+:\d\d', l.strip())]
    L('hoerbuch clock labels: %s' % clock[:4])
    if not clock or clock[0].strip() == '0:00':
        fails.append('%s hoerbuch: no positive elapsed clock after play' % prefix)
    if not any(l.strip() == 'Pause' for l in labels(xml)):
        fails.append('%s hoerbuch: no Pause control while playing' % prefix)
    if tap(xml, ['Text einblenden'], ymin=300):
        time.sleep(2)
        xml = dump('%s_hb_text' % prefix)
        shot('%s_hb_text' % prefix)
        if not any('Text ausblenden' in l for l in labels(xml)):
            fails.append('%s hoerbuch: text toggle did not flip' % prefix)
        if not any(len(l) > 60 for l in labels(xml)):
            fails.append('%s hoerbuch: no transcript sentence visible' % prefix)
    check('%s hoerbuch flow' % prefix)

# Originaltexte (7 Dec 2026): open a real text, check that whole paragraphs and the source line render.
def walk_lesetexte(prefix):
    xml = dump('%s_lt_list' % prefix)
    L('lesetexte list labels: ' + ' | '.join(l[:40] for l in labels(xml))[:700])
    if not any('kein Lehrbuch' in l for l in labels(xml)):
        fails.append('%s lesetexte: library header not shown' % prefix); return
    # Any row: the first one whose label has a minutes marker ("Min.")
    if not tap(xml, ['Min.'], ymin=300):
        fails.append('%s lesetexte: no text row found' % prefix); return
    time.sleep(3)
    xml = dump('%s_lt_reader' % prefix)
    shot('%s_lt_reader' % prefix)
    if not any(len(l) > 120 for l in labels(xml)):
        fails.append('%s lesetexte: no long paragraph visible' % prefix)
    # 8 Dec 2026: level estimate under the title, always labelled as an estimate.
    if not any('Niveau (Schätzung)' in l for l in labels(xml)):
        fails.append('%s lesetexte: no level estimate "Niveau (Schätzung)" in the reader header' % prefix)
    walk_text_exercises(prefix)
    check('%s lesetexte flow' % prefix)

# 8 Dec 2026: rule-made gap exercises under a text ("Übungen aus diesem Text"). Same composable as under web
# articles (ArticleExercisesSection), here on a bundled text so the walk is deterministic and works offline.
# Evidence: start the round, pick an answer, the solution marks (✓) and the next-step button appear.
def walk_text_exercises(prefix):
    xml = ''
    found = False
    previous = None
    stationary = 0
    for k in range(22):
        # Inside the padded LazyColumn, but left of the exercise controls.
        # The inner page has large paragraphs, so do not stop just as the
        # exercise heading first enters the viewport.
        sh('adb shell input swipe 82 1900 82 610 350', 20); time.sleep(0.8)
        xml = dump('%s_ex_scan_%d' % (prefix, k))
        if tap(xml, ['Übungen starten'], ymin=580):
            found = True; break
        current = tuple(nodes(xml))
        stationary = stationary + 1 if current and current == previous else 0
        if stationary >= 2:
            break
        previous = current
    if not found:
        fails.append('%s exercises: "Übungen starten" not found under the text' % prefix); return
    time.sleep(2)
    sh('adb shell input swipe 540 1700 540 900 400', 20); time.sleep(2)
    xml = dump('%s_ex_q1' % prefix)
    shot('%s_ex_q1' % prefix)
    ns = nodes(xml)
    L('exercise labels: ' + ' | '.join(l[:40] for l, _, _ in ns)[:600])
    gap = [(l, x, y) for l, x, y in ns if '_____' in l]
    # Content below the round (Wörter aus diesem Text, feedback row) can leave the "Übung 1 von" label scrolled
    # off the top: nudge back up a little, twice at most, before calling it missing.
    for back in range(2):
        if any(l.startswith('Übung 1 von') for l, _, _ in ns) and gap:
            break
        sh('adb shell input swipe 540 900 540 1500 300', 20); time.sleep(1)
        xml = dump('%s_ex_q1_back%d' % (prefix, back))
        ns = nodes(xml)
        gap = [(l, x, y) for l, x, y in ns if '_____' in l]
    if not any(l.startswith('Übung 1 von') for l, _, _ in ns) or not gap:
        fails.append('%s exercises: first exercise (gap sentence) not shown after start' % prefix); return
    gy = gap[0][2]
    opts = [(l, x, y) for l, x, y in ns if y > gy and ' ' not in l.strip() and 2 < len(l.strip()) <= 20]
    if len(opts) < 2:
        fails.append('%s exercises: answer buttons not found under the gap sentence' % prefix); return
    l0, x0, y0 = opts[0]
    sh('adb shell input tap %d %d' % (x0, y0), 20); L('tap exercise option "%s"' % l0)
    time.sleep(2)
    xml = dump('%s_ex_answered' % prefix)
    shot('%s_ex_answered' % prefix)
    labs = labels(xml)
    if not any(l.startswith('✓') for l in labs):
        sh('adb shell input swipe 540 1700 540 1000 400', 20); time.sleep(2)
        xml = dump('%s_ex_answered_s' % prefix); labs = labels(xml)
    if not any(l.startswith('✓') for l in labs):
        fails.append('%s exercises: no ✓ solution mark after answering' % prefix)
    if not any(l.strip() in ('Weiter', 'Fertig') for l in labs):
        # The next-step button sits below the solution sentence, often under the dock: scroll and look again.
        previous = None
        stationary = 0
        for k in range(8):
            # x34 is outside the reader's actual padded scroll bounds. Start
            # inside x58 and left of text buttons without opening word lookup.
            sh('adb shell input swipe 82 1930 82 900 550', 20); time.sleep(1)
            xml = dump('%s_ex_answered_sw%d' % (prefix, k)); labs = labels(xml)
            current = tuple(nodes(xml))
            stationary = stationary + 1 if current and current == previous else 0
            if any(l.strip() in ('Weiter', 'Fertig') for l in labs) or stationary >= 2:
                break
            previous = current
    if not any(l.strip() in ('Weiter', 'Fertig') for l in labs):
        fails.append('%s exercises: no Weiter/Fertig after answering' % prefix)
    elif tap(xml, ['Weiter', 'Fertig'], exact=True, ymin=580):
        time.sleep(1)
        next_xml = dump(prefix + '_ex_next')
        shot(prefix + '_ex_next')
        if any(l.startswith(('Übung 2 von', 'Geschafft:')) for l in labels(next_xml)):
            passes.append('%s exercises answered and advanced' % prefix)
        else:
            fails.append('%s exercises: next question or completion did not appear after advancing' % prefix)
    else:
        fails.append('%s exercises: next control is not in the readable viewport' % prefix)
    check('%s exercises' % prefix)

# Playback probe (8 Dec 2026): real decode on the emulator for one publisher MP4 (video feed) and one Commons WebM
# (catalogue video). Evidence = the player clock "m:ss / m:ss" moves off 0:00 after Abspielen. Online walk only;
# offline the Podcasts screen must just open without a crash.
CLOCK = re.compile(r'^(\d+):(\d\d) / (\d+):(\d\d)$')
def read_video_clock(xml):
    for label in labels(xml):
        match = CLOCK.fullmatch(label.strip())
        if match:
            return int(match[1]) * 60 + int(match[2]), label.strip()
    return None, ' | '.join(l[:40] for l in labels(xml))[:300]


def reveal_video_overlay(xml):
    # Avoid the center play/pause button and the bottom seek bar. Tap the
    # upper quarter of the actual visible stage, whose center may be clipped.
    for tag in re.findall(r'<node[^>]*/?>', xml):
        if 'content-desc="Videoplayer:' not in tag:
            continue
        bounds = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if not bounds:
            continue
        x1, y1, x2, y2 = map(int, bounds.groups())
        if y2 - y1 >= 180:
            sh('adb shell input tap %d %d' % (x1 + (x2 - x1) // 4, y1 + (y2 - y1) // 4), 20)
            return True
    return False


def video_clock_secs(prefix, name):
    xml = dump('%s_%s_pre' % (prefix, name))
    # Never toggle a visible overlay off. uiautomator itself waits for idle;
    # dump immediately after revealing so the 3s auto-hide cannot win the race.
    secs, raw = read_video_clock(xml)
    if secs is None and not any(l in ('Pause', 'Abspielen') for l in labels(xml)):
        if reveal_video_overlay(xml):
            xml = dump('%s_%s' % (prefix, name))
            secs, raw = read_video_clock(xml)
    shot('%s_%s' % (prefix, name))
    return secs, raw


def play_and_check(prefix, what):
    baseline = sh('adb logcat -d -s SonareVideo:W', 40)
    old_media_lines = set(((baseline.stdout if baseline else '') or '').splitlines())
    xml = dump('%s_%s_player' % (prefix, what))
    if not any(l == 'Abspielen' for l in labels(xml)) and any(l.startswith('Videoplayer:') for l in labels(xml)):
        sh('adb shell input swipe 35 1800 35 1050 350', 20)
        xml = dump('%s_%s_player_in_view' % (prefix, what))
    if not tap(xml, ['Abspielen'], exact=True, ymin=200):
        reveal_video_overlay(xml)
        xml = dump('%s_%s_player2' % (prefix, what))
        if not tap(xml, ['Abspielen'], exact=True, ymin=200):
            fails.append('%s %s: no Abspielen control on the video player' % (prefix, what)); return
    observations = []
    media_log = ''
    fullscreen = False
    for i in range(6):
        time.sleep(4)
        secs, raw = video_clock_secs(prefix, '%s_sample%d' % (what, i))
        L('%s clock sample %d: %s' % (what, i, raw))
        if secs is not None:
            observations.append(secs)
            if len(observations) > 1 and secs > observations[0]:
                passes.append('%s %s playhead advanced (%s)' % (prefix, what, observations))
                check('%s %s playback' % (prefix, what))
                if fullscreen:
                    sh('adb shell input keyevent 4', 20); time.sleep(2)
                return
        if i == 2 and not fullscreen and len(set(observations)) <= 1:
            # Keep the same player and episode. Fullscreen removes the
            # nested reader/dock from the observation if the inline clock stalls.
            xml = dump('%s_%s_fullscreen_pre' % (prefix, what))
            if not any(l == 'Vollbild' for l in labels(xml)) and reveal_video_overlay(xml):
                xml = dump('%s_%s_fullscreen_controls' % (prefix, what))
            fullscreen = tap(xml, ['Vollbild'], exact=True, ymin=200)
            if fullscreen:
                L('%s: retry observation in the same player fullscreen' % what)
                observations.clear()
                time.sleep(2)
                continue
        r = sh('adb logcat -d -s SonareVideo:W', 40)
        media_log = ((r.stdout if r else '') or '').strip()
        line = next((x for x in reversed(media_log.splitlines()) if x not in old_media_lines
                     and 'ERROR_CODE_IO_BAD_HTTP_STATUS' in x and 'host=upload.wikimedia.org' in x), None)
        if what == 'commons_webm' and line:
            notes.append('%s %s: Wikimedia HTTP refusal; playback NOT verified: %s' % (prefix, what, line[-220:]))
            check('%s %s app survived upstream refusal' % (prefix, what))
            if fullscreen:
                sh('adb shell input keyevent 4', 20); time.sleep(2)
            return
    fails.append('%s %s: no observed clock advance; positions=%s; last frame=%s' % (prefix, what, observations, raw))
    check('%s %s playback' % (prefix, what))
    if fullscreen:
        sh('adb shell input keyevent 4', 20); time.sleep(2)


def find_scrolling_label(prefix, xml, label, max_swipes=28):
    """Repeated labels do not mean the list stopped; compare their positions too."""
    same = 0
    previous = None
    for k in range(max_swipes + 1):
        if tap(xml, [label], ymin=300):
            return True
        frame = tuple(nodes(xml))
        same = same + 1 if frame and frame == previous else 0
        if same >= 2 or k == max_swipes:
            break
        previous = frame
        sh('adb shell input swipe 540 1920 540 580 300', 20); time.sleep(1.5)
        xml = dump('%s_%02d' % (prefix, k))
    return False


def walk_tagesschau(prefix):
    xml = dump(prefix + '_videos_list')
    no_placeholders(prefix + ' video catalogue', xml)
    blank_check(prefix + ' video catalogue', xml)
    check(prefix + ' video catalogue')
    if not find_scrolling_label(prefix + '_videos_scan', xml, 'tagesschau in 100 Sekunden', max_swipes=6):
        fails.append(prefix + ': Tagesschau feed not found in the Video-Mediathek'); return
    time.sleep(12)
    xml = dump(prefix + '_vfeed')
    shot(prefix + '_vfeed')
    title_y = max([y for l, x, y in nodes(xml) if l.strip().lower() == 'tagesschau in 100 sekunden'] or [300])
    cards = [c for c in clickables(xml, ymin=title_y + 40, min_h=120) if c[1] < 2050]
    if any('nicht laden' in l for l in labels(xml)):
        fails.append(prefix + ': Tagesschau episode list failed to load during online walk'); return
    if not cards:
        fails.append(prefix + ': no Tagesschau episode card'); return
    x, y, _ = cards[0]
    sh('adb shell input tap %d %d' % (x, y), 20); time.sleep(5)
    sh('adb shell input swipe 540 1500 540 1000 300', 20); time.sleep(2)
    play_and_check(prefix, 'feed_mp4')


def walk_podcasts(prefix, online):
    xml = dump(prefix + '_pod_list')
    L('podcasts list labels: ' + ' | '.join(l[:40] for l in labels(xml))[:700])
    blank_check(prefix + ' podcasts', xml)
    no_placeholders(prefix + ' podcasts', xml)
    check(prefix + ' podcasts catalogue')
    if not online:
        return
    if not find_scrolling_label(prefix + '_commons_scan', xml, 'Video in der App', max_swipes=40):
        fails.append(prefix + ': no Commons entry "Video in der App" found'); return
    time.sleep(6)
    play_and_check(prefix, 'commons_webm')


def walk_exams(prefix):
    for tile in TILES:
        if not open_tile(prefix, tile):
            notes.append('%s: Studio tile %s not found' % (prefix, tile)); continue
        shot('%s_tile_%s' % (prefix, tile))
        check('%s tile %s' % (prefix, tile))
        if tile == 'Aussprache':
            # Used to render nothing while loading (or on failure): never a blank screen now.
            xml_a = dump('%s_aussprache' % prefix)
            blank_check('%s aussprache' % prefix, xml_a)
        if tile == 'Nachsprechen':
            xml_n = dump('%s_nachsprechen' % prefix)
            L('nachsprechen labels: ' + ' | '.join(l[:40] for l in labels(xml_n))[:600])
            if not any(('Vorbild anhören' in l) or ('Noch keine Sätze' in l) or ('Wird geladen' in l) for l in labels(xml_n)):
                notes.append('%s: Nachsprechen screen shows neither a sentence nor the empty/loading state' % prefix)
        if tile == 'Alltagsdeutsch':
            # One dump only (walk time budget): the drill must open on a real pack entry or its loading state.
            xml_a = dump('%s_alltag' % prefix)
            if not any(('Einfach gesagt' in l) or ('Wird geladen' in l) for l in labels(xml_a)):
                fails.append('%s alltag: drill shows neither a pack entry nor the loading state' % prefix)
            # 13 Dec 2026: Lebenstage opens from the Alltagsdeutsch link (first pass only, walk time budget).
            if prefix == 'rc_a':
                if tap(xml_a, ['Ganzen Tag erleben'], exact=False, ymin=300):
                    time.sleep(4)
                    xml_l = dump('%s_lebenstage' % prefix)
                    if not any(('Schichttag' in l) or ('Werk. Platz.' in l) or ('Wird geladen' in l) for l in labels(xml_l)):
                        fails.append('%s lebenstage: day list shows neither a day nor the loading state' % prefix)
                    check('%s lebenstage' % prefix)
                else:
                    notes.append('%s: Alltagsdeutsch link to Lebenstage not found' % prefix)
        if tile == 'Prüfung':
            xml = dump('%s_exam_hub' % prefix)
            L('exam hub labels: ' + ' | '.join(l[:40] for l in labels(xml))[:900])
            # Section rows are info only (not clickable); only "Prüfung starten" navigates.
            if open_tile(prefix, 'Prüfung'):
                xml = dump('%s_exam_start' % prefix)
                for _sw in range(5):
                    if any(l.strip().startswith('Prüfung starten') for l in labels(xml)):
                        break
                    sh('adb shell input swipe 540 1800 540 700 400', 20); time.sleep(1.5)
                    xml = dump('%s_exam_start_%d' % (prefix, _sw))
                if tap(xml, ['Prüfung starten'], ymin=300):
                    time.sleep(7)
                    for step_i in range(24):
                        shot('%s_exam_run_%d' % (prefix, step_i))
                        xml2 = dump('%s_exam_run_%d' % (prefix, step_i))
                        L('exam run %d labels: ' % step_i + ' | '.join(l[:40] for l in labels(xml2))[:500])
                        if any("isn't responding" in l or 'not responding' in l for l in labels(xml2)):
                            fails.append('%s exam run %d: ANR dialog on screen' % (prefix, step_i)); break
                        check('%s exam run %d' % (prefix, step_i))
                        # Edge swipe (x=30) scrolls the outer page; a swipe on the passage panel is swallowed by its own scroll.
                        if not tap_btn(xml2, ['Weiter'], ymin=300):
                            for _s in range(3):
                                sh('adb shell input swipe 30 1900 30 600 400', 20); time.sleep(1)
                            xml3 = dump('%s_exam_run_%d_b' % (prefix, step_i))
                            if not tap_btn(xml3, ['Weiter', 'Prüfung abgeben'], ymin=300):
                                L('exam run %d: no Weiter found' % step_i)
                                break
                        time.sleep(2)
                        for _k in range(2):
                            sh('adb shell kill -3 $(adb shell pidof %s)' % PKG, 20); time.sleep(1.5)
                        sh('adb logcat -d -t 1500 > %s/threads_%s_%d.txt' % (OUT, prefix, step_i), 40)
                        time.sleep(1)
                else:
                    notes.append('%s: exam hub Prüfung starten not found' % prefix)
            else:
                notes.append('%s: could not reopen exam hub' % prefix)
        sh('adb shell input keyevent 4', 20); time.sleep(3)
        if not alive():
            launch(); time.sleep(10)

# --- rc-7 owner flow walks (6 Dec 2026): fresh-install session start + resource open ---
def back_to_dock():
    # 7 Dec 2026: Back inside an active session now opens the "Sitzung verlassen?" dialog
    # (buttons "Weitermachen" / "Verlassen") instead of leaving at once; confirm it here.
    for _ in range(6):
        xml = dump('tmp_btd')
        if dock_present(xml):
            return
        if any(('Sitzung verlassen' in l or 'Session verlassen' in l) for l in labels(xml)):
            tap(xml, ['Verlassen'], exact=True); time.sleep(3)
            continue
        sh('adb shell input keyevent 4', 20); time.sleep(3)
    if not alive():
        launch(); time.sleep(12)

def walk_session_start(prefix):
    # Heute -> session CTA -> player: the first beats must offer a real action, not only skip.
    xml = dump(prefix + '_sess_dock')
    if not tap(xml, ['Heute'], exact=True, ymin=1800):
        notes.append(prefix + ': Heute tab not found for session walk'); return
    time.sleep(8)
    # 12 Dec 2026 (intermittent "no session CTA on Heute" on unrelated branches): walk_tabs scrolls Heute down twice
    # and the tab keeps its scroll position, so on return the hero CTA could sit above the viewport (or the plan was
    # still rebuilding on a slow emulator). Scroll back to the top and look up to three times before failing.
    found = None
    for attempt in range(3):
        for _ in range(4):
            sh('adb shell input swipe 540 700 540 2000 300', 20); time.sleep(1)
        time.sleep(2)
        xml = dump('%s_sess_heute_%d' % (prefix, attempt))
        shot('%s_sess_heute_%d' % (prefix, attempt))
        if attempt == 0:
            no_placeholders(prefix + ' heute', xml)
        if tap(xml, ['Jetzt eintauchen', 'Sitzung fortsetzen'], ymin=300):
            found = 'session'; break
        if tap(xml, ['weiter üben', 'Geschichte entdecken'], ymin=300):
            found = 'other'; break
        L('%s: no Heute CTA on attempt %d; labels: %s' % (prefix, attempt, ' | '.join(l[:40] for l in labels(xml))[:500]))
        time.sleep(6)
    if found == 'session':
        L(prefix + ': session CTA "Jetzt eintauchen" tapped')
    elif found == 'other':
        notes.append(prefix + ': fresh install Heute CTA is not a session start (no session lead)')
    else:
        fails.append(prefix + ': no session CTA on Heute; labels: ' + ' | '.join(l[:40] for l in labels(xml))[:500])
        return
    time.sleep(12)
    for i in range(3):
        xml = dump('%s_sess_beat_%d' % (prefix, i))
        shot('%s_sess_beat_%d' % (prefix, i))
        no_placeholders('%s session beat %d' % (prefix, i), xml)
        labs = labels(xml)
        L('session beat %d labels: ' % i + ' | '.join(l[:40] for l in labs)[:500])
        has_continue = any('Weiter zum nächsten Schritt' in l for l in labs)
        # 8 Dec 2026: online on a listening day the listening beat may carry a collapsed "Originalvideo" card. The walk
        # never taps it (no network or decode in the session walk), so Weiter flows stay deterministic; only a note.
        if any('Originalvideo einblenden' in l for l in labs):
            notes.append('%s session beat %d: Originalvideo offered (collapsed, not played here)' % (prefix, i))
        empty = any('noch nicht bereit' in l for l in labs)
        if empty and not has_continue:
            fails.append('%s session beat %d: empty beat with no action (only skip)' % (prefix, i))
        blank_check('%s session beat %d' % (prefix, i), xml)
        check('%s session beat %d' % (prefix, i))
        if not tap(xml, ['Weiter zum nächsten Schritt'], ymin=300):
            break
        time.sleep(8)
    # Hardware Back mid-session must ask first (A4e). On the cover or a finished stint it leaves at once,
    # so a missing dialog is only a note. back_to_dock() confirms the dialog if it is up.
    sh('adb shell input keyevent 4', 20); time.sleep(3)
    xml = dump(prefix + '_sess_back')
    if any(('Sitzung verlassen' in l or 'Session verlassen' in l) for l in labels(xml)):
        passes.append(prefix + ' session back shows confirm')
    else:
        notes.append(prefix + ': session Back showed no confirm dialog (cover or finished stint?)')
    back_to_dock()

def walk_resource_open(prefix):
    # Entdecken -> open the first content card -> the reader must offer a real action or body.
    xml = dump(prefix + '_res_dock')
    if not tap(xml, ['Entdecken'], exact=True, ymin=1800):
        notes.append(prefix + ': Entdecken tab not found for resource walk'); return
    time.sleep(10)
    xml = dump(prefix + '_res_feed')
    shot(prefix + '_res_feed')
    no_placeholders(prefix + ' entdecken feed', xml)
    cands = clickables(xml, ymin=520, min_h=200)
    # 12 Dec 2026 (editorial cover): Entdecken opens on a tall photo cover with the room index, so
    # the first card can sit below the fold. Swipe once when no full-width card is on screen yet.
    if not [c for c in cands if 480 <= c[0] <= 600 and c[2] >= 400]:
        sh('adb shell input swipe 540 1900 540 700 400', 20); time.sleep(3)
        xml = dump(prefix + '_res_feed_s')
        cands = clickables(xml, ymin=520, min_h=200)
    if not cands:
        notes.append(prefix + ': no content card found on Entdecken'); back_to_dock(); return
    # 7 Dec 2026, Instinct: the feed now opens with a themed-world tile row (narrow tiles
    # that only apply a filter). A real resource card is a full-width tile centred on
    # the screen (x ~ 540 at 1080 px), so prefer that and fall back to the first candidate.
    centred = [c for c in cands if 480 <= c[0] <= 600 and c[2] >= 400]
    x, y, h = centred[0] if centred else cands[0]
    sh('adb shell input tap %d %d' % (x, y), 20)
    L(prefix + ': tapped first feed card at %d,%d (h=%d)' % (x, y, h))
    time.sleep(12)
    xml = dump(prefix + '_res_reader')
    shot(prefix + '_res_reader')
    no_placeholders(prefix + ' reader', xml)
    labs = labels(xml)
    L('reader labels: ' + ' | '.join(l[:40] for l in labs)[:600])
    has_action = any(('Original' in l) or ('Erneut versuchen' in l) for l in labs)
    has_body = any(len(l) > 200 for l in labs)
    # 8 Dec 2026: a magazine/visual item embeds the web article first and keeps 'Original öffnen (extern)'
    # below the fold. Scroll the reader (up to 3 swipes) before judging that it offers nothing.
    for swipe in range(3):
        if has_action or has_body:
            break
        sh('adb shell input swipe 540 1900 540 700 400', 20); time.sleep(3)
        xml = dump(prefix + '_res_reader_s%d' % swipe)
        labs = labels(xml)
        L('reader labels after swipe %d: ' % (swipe + 1) + ' | '.join(l[:40] for l in labs)[:400])
        has_action = any(('Original' in l) or ('Erneut versuchen' in l) for l in labs)
        has_body = any(len(l) > 200 for l in labs)
    if not has_action and not has_body:
        # 7 Dec 2026: include what was on screen, so a red run is diagnosable from the verdict alone.
        fails.append(prefix + ': resource open shows neither article body nor an open-original action; labels: ' + ' | '.join(l[:50] for l in labs)[:600])
    blank_check(prefix + ' reader', xml)
    check(prefix + ' resource open')
    back_to_dock()

def write_verdict(extra_fail=None):
    if extra_fail:
        fails.append(extra_fail)
    with open(OUT + '/rc_verdict.txt', 'w') as f:
        f.write('RESULT: %s\n' % ('FAIL' if fails else 'PASS'))
        f.write('emulator evidence only (x86_64 API 34); not a physical phone; audio not audible-verified; online AI/ASR paths not exercised\n')
        f.write('PASSED CHECKS: %d\n' % len(passes))
        for x in fails: f.write('FAIL: %s\n' % x)
        for x in notes: f.write('NOTE: %s\n' % x)
    L('verdict written: %s' % ('FAIL' if fails else 'PASS'))

import signal
_T0 = time.time()
def minutes_used():
    return (time.time() - _T0) / 60.0
def _on_term(signum, frame):
    # 13 Dec 2026: `timeout 2100` sends SIGTERM when the walk overruns the 35-minute budget. A cut-off walk used to leave
    # no verdict at all; now it leaves an honest FAIL that names how far it got, plus every pass/note so far.
    write_verdict('walk cut off by the time budget after %.0f min: later steps NOT run' % minutes_used())
    sys.exit(1)
signal.signal(signal.SIGTERM, _on_term)
sh('adb logcat -c', 20)
# 1. cold starts x3
for i in range(3):
    sh('adb shell am force-stop %s' % PKG, 20); time.sleep(2)
    launch(); time.sleep(15); shot('rc_cold_%d' % i)
    check('cold start %d' % i)
# 2. onboarding + dock
reached = pass_onboarding()
(passes if reached else fails).append('dock reached after onboarding')
# 3. tabs, exam types
walk_tabs('rc_a')
walk_session_start('rc_a')
def open_explore_shelf(prefix, category, shelf):
    """Use Entdecken and its own category/shelf controls, never a hidden route."""
    for i in range(9):
        xml = dump('%s_explore_dock_%d' % (prefix, i))
        # A foreground reader can still expose all dock semantics. Back is
        # routed by Android and does not depend on a valid crop of a text label.
        labs = labels(xml)
        if any(l.strip() in ('Zurück', 'Zurück zur Liste') for l in labs):
            sh('adb shell input keyevent 4', 20); time.sleep(2); continue
        if all(l in labs for l in ('Magazin', 'Artikel', 'Videos')):
            break
        if dock_present(xml):
            tap(xml, ['Entdecken'], exact=True, ymin=1800)
        else:
            sh('adb shell input keyevent 4', 20)
        time.sleep(2)
    else:
        fails.append(prefix + ': no Entdecken dock for ' + shelf); return False
    time.sleep(3)
    for i in range(5):
        xml = dump('%s_explore_tab_%d' % (prefix, i))
        if tap(xml, [category], exact=True, ymin=160):
            break
        sh('adb shell input swipe 540 600 540 1920 300', 20); time.sleep(1.5)
    else:
        fails.append(prefix + ': no Entdecken category ' + category); return False
    time.sleep(3)
    for i in range(4):
        xml = dump('%s_explore_shelf_%d' % (prefix, i))
        if tap(xml, [shelf], exact=True, ymin=160):
            time.sleep(4)
            shot(prefix + '_opened')
            return True
        sh('adb shell input swipe 540 1680 540 910 300', 20); time.sleep(1.5)
    fails.append(prefix + ': no Entdecken shelf ' + shelf)
    return False


def walk_explore_media(prefix, online):
    walks = [
        ('podcasts', 'Podcasts', 'Podcast-Mediathek', lambda p: walk_podcasts(p, online)),
        ('hoerbuch', 'Podcasts', 'Hörbuch', walk_hoerbuch),
        ('original', 'Artikel', 'Originaltexte', walk_lesetexte),
    ]
    if online:
        walks.insert(0, ('video', 'Videos', 'Video-Mediathek', walk_tagesschau))
    for key, category, shelf, walk in walks:
        leg = prefix + '_' + key
        started = time.monotonic()
        if open_explore_shelf(leg, category, shelf):
            walk(leg)
        L('%s: %.1fs' % (leg, time.monotonic() - started))
    back_to_dock()


walk_resource_open('rc_a')
walk_explore_media('rc_a', online=True)
walk_exams('rc_a')
# 4. rotate on each tab
sh('adb shell settings put system accelerometer_rotation 0', 20)
for rot in (1, 0, 3, 0):
    sh('adb shell settings put system user_rotation %d' % rot, 20); time.sleep(4); shot('rc_rot_%d' % rot)
    check('rotation %d' % rot)
walk_tabs('rc_rot')
sh('adb shell settings put system user_rotation 0', 20)
# 5. background / resume x3
for i in range(3):
    sh('adb shell input keyevent 3', 20); time.sleep(6)
    launch(); time.sleep(6); shot('rc_resume_%d' % i)
    check('background/resume %d' % i)
# 5b. process death (12 Dec 2026, wave 4): Android kills a backgrounded app under memory pressure; the restored
# activity must come back without a crash (saved state, nav back stack, session restore).
for i in range(2):
    sh('adb shell input keyevent 3', 20); time.sleep(4)
    sh('adb shell am kill %s' % PKG, 20); time.sleep(3)
    launch(); time.sleep(10); shot('rc_procdeath_%d' % i)
    check('process death restore %d' % i)
# 5c. large text (12 Dec 2026, wave 3 accessibility): walk the tabs at font scale 1.3, the size many older phones
# and low-vision users run. Hard fail only on a crash/ANR; blank screens and placeholders are checked as usual.
sh('adb shell settings put system font_scale 1.3', 20); time.sleep(4)
launch(); time.sleep(6)
walk_tabs('rc_font')
sh('adb shell settings put system font_scale 1.0', 20); time.sleep(4)
# 6. offline walk
try:
    sh('adb shell svc wifi disable', 20); sh('adb shell svc data disable', 20)
    sh('adb shell cmd connectivity airplane-mode enable', 20)
    time.sleep(5)
    walk_tabs('rc_off')
    walk_explore_media('rc_off', online=False)
    walk_exams('rc_off')
finally:
    sh('adb shell cmd connectivity airplane-mode disable', 20)
    sh('adb shell svc wifi enable', 20)
    sh('adb shell svc data enable', 20)
# 7. final cold start
sh('adb shell am force-stop %s' % PKG, 20); launch(); time.sleep(12); check('final cold start')
write_verdict()
