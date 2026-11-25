# 2026-11-25 — Annotated Reader als Web-Vorschau (web/)

## Was
- `web/app.html` — die Annotated-Reader-Designrichtung als lauffähige Web-Vorschau:
  Lesebibliothek (8 C1-Passagen mit Volltext), Leser mit Annotations-Spur und
  Leseglut, Serif-Wort-Tooltip mit „Merken“, Streak-Flamme, Themen-Farbübergänge,
  Trophäenwand im Coach, Aufnahmestudio-Sprechszene, Tinten-Burst statt Konfetti.
  Token: Obsidian #101214, Limette #D5FF55, Serifenschrift, Radius 12.
- `web/passage-data.js` — Volltexte + Glossen aller 8 Passagen (Domänen:
  Wissenschaft, Recht, Wirtschaft, Politik, Kultur, Psychologie, Umwelt).
- `web/index.html` — Weiterleitung auf `app.html`.
- `web/stock/` — die bereits verwendeten, freien Pixabay-Fotos (Credits in
  `web/stock/CREDITS.md`); keine neuen Behelfsbilder.

## Zustände
Loading-Skeleton, Fehlerzustand mit „Erneut versuchen“ (fehlendes Bild/Datenmodul),
Leerzustände (Filter ohne Treffer, leere Trophäenwand, 0 Wörter gesichert),
Empfangs-Quittung nach Passageabschluss. `prefers-reduced-motion` plus
„Animationen reduzieren“-Schalter in Profil.

## Verifizierung
- Browser 390 px: Bibliothek → Passage → Wort sichern → Marginale richtig →
  Quittung; keine Seiten-/Konsolenfehler, keine fehlgeschlagenen Requests,
  kein Horizontal-Overflow.
- Browser 1280 px: Kultur-Filter → Passage → Abschluss → Trophäenwand-Karte;
  ebenso sauber. Profils: Tagesziel-Knopf, Interessenkarten, Motion-Schalter.

## Hinweis
Reine Web-Vorschau; die Compose-App (Android) ist von diesem Commit nicht
berührt. Portierung der Leserszene auf Compose ist offen.
