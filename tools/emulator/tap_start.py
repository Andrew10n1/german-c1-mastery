import re, subprocess, sys
dump_path = sys.argv[1] if len(sys.argv) > 1 else 'emulator-shots/home_ui.xml'
xml = open(dump_path, encoding='utf-8').read()
target = None
for tag in re.findall(r'<node[^>]*/?>', xml):
    text_m = re.search(r'text="([^"]*)"', tag)
    bounds_m = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
    if text_m and bounds_m and (
        'Session beginnen' in text_m.group(1)
        or 'Fortsetzen' in text_m.group(1)
        or ('Unterbrochene Session' in text_m.group(1))
        or ('Weiter' in text_m.group(1) and 'Session' in text_m.group(1))
    ):
        target = bounds_m
        break
if not target:
    with open('emulator-shots/route_verdict.txt', 'a') as f:
        f.write('FAIL: Heute start button (Session beginnen) not found on home screen\n')
    sys.exit(1)
x = (int(target.group(1)) + int(target.group(3))) // 2
y = (int(target.group(2)) + int(target.group(4))) // 2
print('tapping start button at', x, y)
subprocess.run(['adb', 'shell', 'input', 'tap', str(x), str(y)], check=True)
