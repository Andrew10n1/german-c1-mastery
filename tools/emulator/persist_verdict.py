import re, sys

def texts(path):
    xml = open(path, encoding='utf-8').read()
    return set(re.findall(r'text="([^"]*)"', xml))

# After the walk above, beats 1 (SRS burst, pillar nomen_verb) and 2 (blind
# listening) were completed. A persisted relaunch must NOT pin beat 1 again.
# A true replay shows the rating row ('Gewusst'/'Nochmal' buttons) and the
# "Belegter Stand: Neu" label. '1/3' alone is the deck-position counter of the
# current beat, not evidence of a replay (run 3: resume pinned 03/07).
session = texts('emulator-shots/persist_session_ui.xml')
home = texts('emulator-shots/persist_home_ui.xml')

beat1_markers = {'Anhören', 'Gewusst', 'Nochmal'}
replayed = beat1_markers & session
in_session = any('Weiter' in t for t in session)

lines = []
if not in_session:
    lines.append('FAIL: after force-stop + relaunch the session route did not open (no Weiter control found)')
elif replayed:
    lines.append('FAIL: completed SRS beat pinned again after restart (markers: %s) - completion not persisted' % sorted(replayed))
else:
    lines.append('PASS: session resumed after force-stop; completed SRS beat not replayed (next pending beat pinned)')
open('emulator-shots/persistence_verdict.txt', 'w').write('\n'.join(lines) + '\n')
print('\n'.join(lines))

if any(line.startswith('FAIL:') for line in lines):
    sys.exit(1)
