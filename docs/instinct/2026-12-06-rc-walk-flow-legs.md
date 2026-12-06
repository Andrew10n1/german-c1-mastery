# rc-walk flow legs (rc-7 owner gate)

Owner gate 6 Dec: fresh-install emulator walk must cover daily session start,
resource open, every main screen, with screenshots, logging crash/empty/dead
button/blank per screen. rc_walk.py gains: walk_session_start (Heute CTA ->
player, FAILs on empty beats with no action), walk_resource_open (Entdecken
first card -> reader, FAILs when neither article body nor open-original
action), blank-screen and placeholder-string (Testquelle / Kurzbeschreibung
zum Inhalt) assertions on every tab and both flows.
