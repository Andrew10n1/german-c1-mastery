verdicts = []
for name in ('player_ui.xml', 'player2_ui.xml'):
    path = 'emulator-shots/' + name
    try:
        xml = open(path, encoding='utf-8').read()
    except FileNotFoundError:
        verdicts.append('FAIL: ' + name + ' missing')
        continue
    if 'keine Aufgaben' in xml:
        verdicts.append('BUG REPRODUCED in ' + name + ': empty-tasks card visible after Heute start')
    elif 'wird vorbereitet' in xml or 'Lernstand wird geladen' in xml:
        verdicts.append('STALL in ' + name + ': player still on loading text after wait')
    else:
        verdicts.append('OK in ' + name + ': no empty-tasks or loading text; see screenshots for beat content')
with open('emulator-shots/route_verdict.txt', 'a') as f:
    f.write('\n'.join(verdicts) + '\n')
print('\n'.join(verdicts))
if any(verdict.startswith(('FAIL:', 'BUG', 'STALL')) for verdict in verdicts):
    raise SystemExit(1)
