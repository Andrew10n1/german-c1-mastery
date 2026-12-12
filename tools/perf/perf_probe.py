"""Speed / battery / accessibility probe (12 Dec 2026).

Runs on a CI emulator against the non-debuggable `benchmark` build (package suffix .bench) and writes plain-text
numbers to docs/perf/probe.txt plus a few screenshots, so a cloud session without an SDK can read them.
Evidence label: emulator (x86_64, throttled to 2 cores / 2 GB to stand in for an older phone), NOT a real phone.

Measures:
  * cold start (am start -W TotalTime), welcome state and Heute state, interpreted vs speed-profile compiled
  * frame timing per dock tab while scrolling (dumpsys gfxinfo: janky %, p50/p90/p99)
  * memory after the tab walk (dumpsys meminfo TOTAL PSS)
  * background jobs the app has scheduled (dumpsys jobscheduler)
  * accessibility on every dock tab: clickable targets under 48 dp, clickable nodes without any label
  * font scale 1.3 and 2.0 screenshots of each tab (judged by eye from docs/perf/shots)
"""
import os, re, subprocess, sys, time

PKG = os.environ.get('PROBE_PKG', 'com.aistudio.germanc1.vxmqpl.bench')
OUT = 'docs/perf'
SHOTS = OUT + '/shots'
os.makedirs(SHOTS, exist_ok=True)
report = []
TABS = ['Heute', 'Studio', 'Entdecken', 'Bibliothek']


def R(s=''):
    report.append(s)
    print(s, flush=True)


def sh(cmd, timeout=60):
    try:
        return subprocess.run(cmd, shell=True, timeout=timeout, capture_output=True, text=True).stdout or ''
    except Exception as e:  # noqa: BLE001
        return 'ERR %s' % e


def dump():
    sh('adb shell uiautomator dump /sdcard/p.xml', 40)
    return sh('adb shell cat /sdcard/p.xml', 30)


NODE = re.compile(r'<node[^>]*?/?>')


def attr(tag, name):
    m = re.search(r'\s%s="([^"]*)"' % name, tag)
    return m.group(1) if m else ''


def nodes(xml):
    out = []
    for tag in NODE.findall(xml):
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
        if not b:
            continue
        x1, y1, x2, y2 = (int(b.group(i)) for i in range(1, 5))
        out.append({'text': attr(tag, 'text'), 'desc': attr(tag, 'content-desc'),
                    'click': attr(tag, 'clickable') == 'true', 'cls': attr(tag, 'class'),
                    'b': (x1, y1, x2, y2)})
    return out


def label(n):
    return (n['text'] or n['desc']).strip()


def tap_label(xml, needles, exact=False, ymin=0):
    for needle in needles:
        for n in nodes(xml):
            lab = label(n)
            ok = lab.lower() == needle.lower() if exact else needle.lower() in lab.lower()
            x1, y1, x2, y2 = n['b']
            if lab and ok and (y1 + y2) // 2 >= ymin:
                sh('adb shell input tap %d %d' % ((x1 + x2) // 2, (y1 + y2) // 2))
                return True
    return False


def dock_present(xml):
    labs = [label(n).lower() for n in nodes(xml)]
    return sum(1 for t in TABS if t.lower() in labs) >= 3


def pass_onboarding():
    for _ in range(16):
        xml = dump()
        if dock_present(xml):
            return True
        if not tap_label(xml, ['Sonare öffnen', 'Später', 'Beginnen', 'Weiter', 'Überspringen', 'Fertig', 'Los']):
            sh('adb shell input swipe 540 1800 540 700 400')
        time.sleep(5)
    return False


def activity():
    out = sh('adb shell cmd package resolve-activity --brief -c android.intent.category.LAUNCHER %s' % PKG)
    lines = [l.strip() for l in out.splitlines() if '/' in l]
    return lines[-1] if lines else PKG + '/com.example.MainActivity'


def cold_starts(tag, n=6):
    act = activity()
    times = []
    for i in range(n):
        sh('adb shell am force-stop %s' % PKG)
        time.sleep(2)
        out = sh('adb shell am start-activity -W -S -n %s' % act, 90)
        m = re.search(r'TotalTime:\s*(\d+)', out)
        if m:
            times.append(int(m.group(1)))
        time.sleep(6)
    if times:
        warm = times[1:] if len(times) > 2 else times
        s = sorted(warm)
        R('cold start %-34s median %5d ms  min %5d  max %5d  (runs %s)' % (tag, s[len(s) // 2], s[0], s[-1], times))
    else:
        R('cold start %-34s NO DATA' % tag)


def compile_mode(mode):
    out = sh('adb shell cmd package compile -f -m %s %s' % (mode, PKG), 300)
    R('  compile -m %s: %s' % (mode, out.strip()[:80]))


def gfx(tag):
    out = sh('adb shell dumpsys gfxinfo %s' % PKG)

    def g(pattern):
        m = re.search(pattern, out)
        return m.group(1) if m else '?'
    R('frames %-28s total %4s  janky %-16s p50 %5s  p90 %5s  p99 %5s' % (
        tag, g(r'Total frames rendered:\s*(\d+)'), g(r'Janky frames:\s*([^\n]+)'),
        g(r'50th percentile:\s*(\d+ms)'), g(r'90th percentile:\s*(\d+ms)'), g(r'99th percentile:\s*(\d+ms)')))


def density():
    m = re.search(r'(\d+)', sh('adb shell wm density'))
    return int(m.group(1)) / 160.0 if m else 2.625


def a11y_audit(tab, xml, dp):
    small, unlabeled = [], []
    ns = nodes(xml)
    for i, n in enumerate(ns):
        if not n['click']:
            continue
        x1, y1, x2, y2 = n['b']
        w, h = (x2 - x1) / dp, (y2 - y1) / dp
        if y2 <= y1 or x2 <= x1:
            continue
        # Clipped at the screen edge (partly scrolled out): not a real size.
        if y1 <= 0 or y2 >= 2400 - 2:
            continue
        lab = label(n)
        if (w < 47.5 or h < 47.5):
            small.append('%s (%.0fx%.0f dp) at %d,%d' % (lab[:40] or '<no label>', w, h, x1, y1))
        if not lab:
            # Compose exposes merged child text on the clickable node; descendants in the
            # dump are still checked so a labelled child counts.
            inner = [label(m) for m in ns[i + 1:i + 8]
                     if m['b'][0] >= x1 and m['b'][2] <= x2 and m['b'][1] >= y1 and m['b'][3] <= y2 and label(m)]
            if not inner:
                unlabeled.append('%s %dx%d at %d,%d' % (n['cls'].split('.')[-1], x2 - x1, y2 - y1, x1, y1))
    R('a11y %-10s clickable %3d  under48dp %2d  unlabeled %2d' % (
        tab, sum(1 for n in ns if n['click']), len(small), len(unlabeled)))
    for s in small[:12]:
        R('    small: ' + s)
    for s in unlabeled[:12]:
        R('    unlabeled: ' + s)


def open_tab(t):
    xml = dump()
    if tap_label(xml, [t], exact=True, ymin=1700):
        time.sleep(4)
        return True
    return False


def shot(name):
    sh('adb exec-out screencap -p > %s/%s.png' % (SHOTS, name), 60)


def font_pass(scale):
    sh('adb shell settings put system font_scale %s' % scale)
    sh('adb shell am force-stop %s' % PKG)
    time.sleep(2)
    sh('adb shell monkey -p %s -c android.intent.category.LAUNCHER 1' % PKG)
    time.sleep(12)
    dp = density()
    for t in TABS:
        if not open_tab(t):
            R('font %s: tab %s not found' % (scale, t))
            continue
        shot('font%s_%s_0' % (scale.replace('.', ''), t))
        a11y_audit('%s@%s' % (t, scale), dump(), dp)
        sh('adb shell input swipe 540 1900 540 800 500')
        time.sleep(2)
        shot('font%s_%s_1' % (scale.replace('.', ''), t))
    sh('adb shell settings put system font_scale 1.0')


def main():
    R('Sonare perf probe  sha=%s  device=%s api=%s cores=%s' % (
        os.environ.get('GITHUB_SHA', '?')[:8], sh('adb shell getprop ro.product.model').strip(),
        sh('adb shell getprop ro.build.version.sdk').strip(), sh('adb shell nproc').strip()))
    R('Evidence: emulator, benchmark build (non-debuggable, unminified). Not a phone; compare runs, not absolutes.')
    R()
    R('== Cold start ==')
    compile_mode('verify')
    cold_starts('welcome, interpreted (no profile)')
    sh('adb shell monkey -p %s -c android.intent.category.LAUNCHER 1' % PKG)
    time.sleep(10)
    reached = pass_onboarding()
    R('  onboarding passed: %s' % reached)
    compile_mode('verify')
    cold_starts('Heute, interpreted (no profile)')
    # profileinstaller writes the bundled baseline profile a few seconds after launch; give it time, then
    # compile the way the Play-less install path eventually would (bg-dexopt speed-profile).
    time.sleep(8)
    sh('adb shell am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE %s/androidx.profileinstaller.ProfileInstallReceiver' % PKG)
    time.sleep(4)
    compile_mode('speed-profile')
    cold_starts('Heute, speed-profile (baseline)')
    R()
    R('== Frames while scrolling (speed-profile) ==')
    sh('adb shell monkey -p %s -c android.intent.category.LAUNCHER 1' % PKG)
    time.sleep(10)
    dp = density()
    for t in TABS:
        if not open_tab(t):
            R('frames %-28s tab not found' % t)
            continue
        a11y_xml = dump()
        sh('adb shell dumpsys gfxinfo %s reset' % PKG)
        for _ in range(5):
            sh('adb shell input swipe 540 1900 540 600 350')
            time.sleep(1)
        for _ in range(3):
            sh('adb shell input swipe 540 600 540 1900 350')
            time.sleep(1)
        gfx(t)
        R('  (tab a11y)')
        a11y_audit(t, a11y_xml, dp)
        shot('tab_%s' % t)
    R()
    R('== Memory ==')
    mem = sh('adb shell dumpsys meminfo %s' % PKG)
    m = re.search(r'TOTAL PSS:\s*(\d+)', mem) or re.search(r'TOTAL\s+(\d+)', mem)
    R('total PSS after tab walk: %s KB' % (m.group(1) if m else '?'))
    for key in ('Java Heap:', 'Native Heap:', 'Graphics:', 'Code:'):
        mm = re.search(re.escape(key) + r'\s*(\d+)', mem)
        R('  %-12s %s KB' % (key, mm.group(1) if mm else '?'))
    R()
    R('== Background jobs scheduled by the app ==')
    jobs = sh('adb shell dumpsys jobscheduler', 120)
    for line in jobs.splitlines():
        if PKG in line and ('JOB #' in line or 'Constraints' in line):
            R('  ' + line.strip()[:200])
    R()
    R('== Large text ==')
    font_pass('1.3')
    font_pass('2.0')
    with open(OUT + '/probe.txt', 'w', encoding='utf-8') as f:
        f.write('\n'.join(report) + '\n')


if __name__ == '__main__':
    main()
