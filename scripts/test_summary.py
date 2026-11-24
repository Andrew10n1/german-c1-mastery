import glob, xml.etree.ElementTree as ET

t = f = e = s = 0
fails = []
for p in glob.glob('app/build/test-results/testDebugUnitTest/*.xml'):
    r = ET.parse(p).getroot()
    t += int(r.get('tests', 0))
    f += int(r.get('failures', 0))
    e += int(r.get('errors', 0))
    s += int(r.get('skipped', 0))
    for tc in r.iter('testcase'):
        if tc.find('failure') is not None or tc.find('error') is not None:
            fails.append(tc.get('classname'))
print(f'tests={t} failures={f} errors={e} skipped={s}')
print('failing:', fails or 'none')
