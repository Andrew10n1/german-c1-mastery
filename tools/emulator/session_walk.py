import re, subprocess, time, os, sys
# Evidence-only walk of the daily session: tap the Heute start button, then advance
# step by step, screenshot + UI dump every step. Never asserts, never fails the job.
os.makedirs('emulator-shots', exist_ok=True)
log = open('emulator-shots/session_log.txt', 'a')
def sh(cmd, timeout=40):
    try:
        return subprocess.run(cmd, shell=True, timeout=timeout, capture_output=True, text=True)
    except Exception as e:
        log.write('ERR %s %s\n' % (cmd, e)); return None
def device_alive():
    r = sh('adb get-state', 10)
    return bool(r) and r.stdout.strip() == 'device'
def shot(name):
    sh('adb exec-out screencap -p > emulator-shots/%s.png' % name, 40)
def dump(name):
    sh('adb shell uiautomator dump /sdcard/s.xml', 40)
    sh('adb pull /sdcard/s.xml emulator-shots/%s.xml' % name, 20)
    try:
        return open('emulator-shots/%s.xml' % name, encoding='utf-8').read()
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
def tap_first(xml, needles, ymax=2330):
    ns = nodes(xml)
    for needle in needles:
        for lab, x, y in ns:
            if needle.lower() in lab.lower() and y < ymax:
                sh('adb shell input tap %d %d' % (x, y), 20)
                log.write('tap [%s] "%s" at %d,%d\n' % (needle, lab[:60], x, y)); log.flush()
                return True
    return False
xml = dump('sess_00_home')
if not tap_first(xml, ['Jetzt eintauchen']):
    log.write('FAIL: start button not found\n'); sys.exit(0)
time.sleep(14)
last = ''
covers = []   # Lane P: per-session cover signature (the "„Quelle/Thema“" line shown before Beginnen)
tags = []     # Lane P: every "Tag N' / M'" value seen, in order
CAND = ['Nächste Session direkt starten', 'Beginnen', 'Antwort prüfen', 'Prüfen', 'Überprüfen', 'Starten', 'Los geht', 'Weiter', 'Fertig', 'Abschließen',
        'Verstanden', 'Überspringen', 'Zum Abschluss', 'Beenden']
for i in range(1, 19):
    n = '%02d' % i
    if not device_alive():
        log.write('EMULATOR DIED before step %s (adb get-state is not device); stopping, this is not an app verdict\n' % n); break
    shot('sess_%s' % n)
    xml = dump('sess_%s_ui' % n)
    texts = ' | '.join(l for l, _, _ in nodes(xml))[:400]
    log.write('step %s: %s\n' % (n, texts)); log.flush()
    if texts == last:
        sh('adb shell input swipe 540 1800 540 700 400', 20); time.sleep(3)
        shot('sess_%s_scrolled' % n)
        xml = dump('sess_%s_ui2' % n)
    last = texts
    labs = [l for l, _, _ in nodes(xml)]
    if 'Beginnen' in labs:
        sig = next((l for l in labs if '\u201e' in l), ' | '.join(labs)[:120])
        covers.append(sig[:160]); log.write('COVER %s: %s\n' % (n, sig[:160])); log.flush()
    for l in labs:
        m = re.match(r"Tag (\d+)' / (\d+)'", l)
        if m:
            tags.append(int(m.group(1))); log.write('TAGMIN step %s: %s\n' % (n, l)); break
    # Debrief/conclusion probe: on the completion screen wait for "Zeit wird berechnet" to go away.
    if any(k in ' '.join(l for l, _, _ in nodes(xml)) for k in ('Sitzung geschafft', 'Session geschafft')) or 'Zeit wird berechnet' in texts:
        d0 = time.time(); done = False
        while time.time() - d0 < 150:
            x3 = dump('sess_%s_debrief' % n)
            t3 = ' | '.join(l for l, _, _ in nodes(x3))
            if 'Zeit wird berechnet' not in t3 and 'Debrief wird vorbereitet' not in t3:
                done = True; break
            time.sleep(10)
        log.write('step %s DEBRIEF probe: %s after %.0fs\n' % (n, 'finished' if done else 'STILL "Zeit wird berechnet" after 150s', time.time() - d0)); log.flush()
        shot('sess_%s_debrief' % n)
    # Lane P: the debrief's "Nächste Session direkt starten" sits below the fold; scroll to it
    # instead of substring-matching other labels ("Weiter", "...nächste Session angepasst...").
    if any(k in ' '.join(labs) for k in ('Sitzung geschafft', 'Session geschafft')) or any(k in ' '.join(labs) for k in ('RÜCKBLICK', 'SESSION DEBRIEF')):
        for _ in range(4):
            if any('Nächste Session direkt' in l for l in [a for a, _, _ in nodes(xml)]):
                break
            sh('adb shell input swipe 540 1900 540 600 400', 20); time.sleep(3)
            xml = dump('sess_%s_ui3' % n)
    if not tap_first(xml, CAND):
        # try first selectable option, then continue
        if not tap_first(xml, ['Option', 'A)', 'B)', 'Richtig', 'Falsch']):
            log.write('no candidate at step %s, stop\n' % n); break
    # Lane P (3 Dec 2026): after the tap, poll the UI until it changes so a stale frame on the slow
    # emulator is told apart from a dead tap. Result goes to session_log.txt (evidence only).
    t0 = time.time(); changed = False
    while time.time() - t0 < 30:
        time.sleep(4)
        x2 = dump('sess_%s_after' % n)
        t2 = ' | '.join(l for l, _, _ in nodes(x2))[:400]
        if t2 and t2 != texts:
            changed = True; break
    log.write('step %s tap result: %s after %.0fs\n' % (n, 'UI changed' if changed else 'UI UNCHANGED (dead tap or frozen UI)', time.time() - t0)); log.flush()
# Lane P second-session check (evidence only): did the lead beat and the day minutes change between sessions?
log.write('SECOND SESSION CHECK: covers=%d distinct=%d | tag minutes seen=%s | lead %s | minutes %s\n' % (
    len(covers), len(set(covers)), sorted(set(tags)),
    'CHANGED' if len(set(covers)) > 1 else 'SAME (or only one session seen)',
    'ADVANCED' if tags and max(tags) > min(tags) else 'STUCK'))
log.flush()
