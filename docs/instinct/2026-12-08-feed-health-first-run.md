# Feed health: first run (8 Dec 2026)

Tool: `scripts/check_feed_health.py` (stdlib only; offline tests in
`scripts/test_check_feed_health.py`). Scheduled by `.github/workflows/feed-health.yml`
(monthly, 3rd at 05:37 UTC, plus manual dispatch). No feed list was changed.

Run from the sandbox on 8 Dec 2026, 175 unique feeds (17 catalog, 151 library,
8 video specs; one exact duplicate is skipped), ~63 s with 4 workers.

Summary: 161 OK, 0 dead, 14 stale (> 90 days), 0 http-only. Every feed answered
HTTP 200 with valid RSS.

Note: two feeds (`ldn` at feeds.lagedernation.org, `br_radiowissen` at feeds.br.de)
are 8 to 13 MB. A first version capped downloads at 8 MB and wrongly flagged them
dead; the cap is now 40 MB and truncated feeds are salvaged up to the last complete
item (tested).

Stale feeds (newest item age in days):

| id | days | host |
|---|---|---|
| br_hoerspiel | 405 | feeds.br.de |
| lib_das_hoerspiel_zu_babylon_berlin | 96 | www1.wdr.de |
| lib_das_kleingedruckte_im_essen_deutschl | 3416 | www.deutschlandfunknova.de |
| lib_deep_talk_deutschlandfunk_nova | 1147 | www.deutschlandfunknova.de |
| lib_der_talentierte_mr_vossen | 783 | www.ndr.de |
| lib_eine_stunde_film_deutschlandfunk_nov | 650 | www.deutschlandfunknova.de |
| lib_einhundert_deutschlandfunk_nova | 285 | www.deutschlandfunknova.de |
| lib_ohne_muell_deutschlandfunk_nova | 2528 | www.deutschlandfunknova.de |
| lib_organisiertes_verbrechen_recherchen_ | 145 | www.ndr.de |
| lib_shortcut_schneller_mehr_verstehen | 103 | www.omnycontent.com |
| lib_tiergespraech_deutschlandfunk_nova | 1840 | www.deutschlandfunknova.de |
| lib_unentdeckt_der_deep_talk_mit_sissy | 160 | www.swr.de |
| lib_weltempfaenger_deutschlandfunk_nova | 1837 | www.deutschlandfunknova.de |
| video_terra_x_lesch | 105 | www.zdf.de |

Interpretation: several are finished or archive-style shows (Deutschlandfunk Nova
back catalogues, Hörspiel feeds) whose old episodes still play; "stale" means no new
episodes, not unplayable. Whether to drop any is an owner/content decision and is
left open. The Hörspiel and Terra X entries are only just over the threshold and may
be seasonal.
