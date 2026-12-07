# rc_walk resource-open fix (7 Dec 2026, Berlin, Instinct)
RC smoke on main 61bd38ed failed with "rc_a: resource open shows neither article body nor an
open-original action" (run 47722056888). The artifact XML shows the walk tapped the first
clickable tile in the Entdecken feed, which is a narrow THEMENWELTEN tile (it only applies a
theme filter, label "Thema: Kultur & Eintauchen"), so no reader ever opened. App behaviour is
not implicated; the harness picked the wrong target. Fix: prefer the full-width centred card.
