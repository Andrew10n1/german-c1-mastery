import re, subprocess, sys
# usage: tap_text.py <dump.xml> <text-substring> <label>
xml = open(sys.argv[1], encoding='utf-8').read()
needle = sys.argv[2]
label = sys.argv[3]
target = None
for tag in re.findall(r'<node[^>]*/?>', xml):
    text_m = re.search(r'text="([^"]*)"', tag)
    if not (text_m and needle in text_m.group(1)):
        text_m = re.search(r'content-desc="([^"]*)"', tag)
    bounds_m = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', tag)
    if text_m and bounds_m and needle in text_m.group(1):
        target = bounds_m
        break
if not target:
    with open('emulator-shots/route_verdict.txt', 'a') as f:
        f.write('NOTE: ' + label + ' not found in ' + sys.argv[1] + '\n')
    sys.exit(0)
x = (int(target.group(1)) + int(target.group(3))) // 2
y = (int(target.group(2)) + int(target.group(4))) // 2
print('tapping', label, 'at', x, y)
subprocess.run(['adb', 'shell', 'input', 'tap', str(x), str(y)], check=True)
