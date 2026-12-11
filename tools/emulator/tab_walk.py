import argparse, re, subprocess, time, os
parser = argparse.ArgumentParser()
parser.add_argument("--onboarding-only", action="store_true")
parser.add_argument("--prefix", choices=["warm"], default="")
args = parser.parse_args()
prefix = args.prefix + "_" if args.prefix else ""
# Evidence walk (4 Dec 2026): pass first-install onboarding, then open every dock tab, scroll, screenshot.
# Never asserts, never fails the job. Writes emulator-shots/tab_walk_log.txt.
os.makedirs('emulator-shots', exist_ok=True)
log = open('emulator-shots/' + prefix + 'tab_walk_log.txt', 'a')
def sh(cmd, timeout=40):
    try:
        return subprocess.run(cmd, shell=True, timeout=timeout, capture_output=True, text=True)
    except Exception as e:
        log.write('ERR %s %s\n' % (cmd, e)); log.flush(); return None
def shot(name):
    sh('adb exec-out screencap -p > emulator-shots/%s.png' % name, 40)
def dump(name):
    sh('adb shell uiautomator dump /sdcard/t.xml', 40)
    sh('adb pull /sdcard/t.xml emulator-shots/%s.xml' % name, 20)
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
def tap(xml, needles, exact=False, ymin=0):
    ns = nodes(xml)
    for needle in needles:
        for lab, x, y in ns:
            ok = lab.strip().lower() == needle.lower() if exact else needle.lower() in lab.lower()
            if ok and y >= ymin:
                sh('adb shell input tap %d %d' % (x, y), 20)
                log.write('tap "%s" at %d,%d\n' % (lab[:50], x, y)); log.flush()
                return True
    return False
def labels(xml):
    return [l for l, _, _ in nodes(xml)]
TABS = ['Heute', 'Studio', 'Fortschritt', 'Entdecken', 'Bibliothek']
def dock_present(xml):
    ls = [l.strip().lower() for l in labels(xml)]
    return sum(1 for t in TABS if t.lower() in ls) >= 3
time.sleep(5)
reached = False
for i in range(14):
    xml = dump(prefix + 'tw_onb_%02d' % i)
    shot(prefix + 'tw_onb_%02d' % i)
    log.write('onboarding step %d: %s\n' % (i, ' | '.join(labels(xml))[:300])); log.flush()
    if dock_present(xml):
        reached = True; break
    if not tap(xml, ['Sonare öffnen', 'Später', 'Beginnen', 'Weiter', 'Überspringen', 'Fertig', 'Los']):
        sh('adb shell input swipe 540 1800 540 700 400', 20)
        log.write('no onboarding button, swiped\n')
    time.sleep(7)
log.write('DOCK REACHED: %s\n' % reached); log.flush()
if args.onboarding_only:
    raise SystemExit(0 if reached else 1)
for t in TABS + ['Heute']:
    xml = dump('tw_%s_pre' % t)
    if not tap(xml, [t], exact=True, ymin=1800):
        log.write('tab %s not found in dock\n' % t); log.flush(); continue
    time.sleep(8)
    shot('tw_%s_0' % t)
    for k in (1, 2):
        sh('adb shell input swipe 540 1900 540 700 400', 20); time.sleep(4)
        shot('tw_%s_%d' % (t, k))
    x2 = dump('tw_%s_post' % t)
    log.write('tab %s visible text: %s\n' % (t, ' | '.join(labels(x2))[:300])); log.flush()
