# Track A2: real reading pipeline

`scripts/fetch_real_readings.py` builds `app/src/main/assets/c1_real_readings.json` from real, licensed German sources. Python 3 standard library only.

## Run

    python3 scripts/fetch_real_readings.py                      # all units in the map
    python3 scripts/fetch_real_readings.py --only unit_x        # one unit
    python3 scripts/fetch_real_readings.py --retrieved-at 2026-12-06   # fixed date, reproducible output
    python3 scripts/fetch_real_readings.py --allow-partial      # write successes even if some units fail
    python3 scripts/test_fetch_real_readings.py                 # offline unit tests

Without `--allow-partial` a single failure means nothing is written (exit 1).

## Input: `scripts/real_readings_map.json`

    { "<unitId>": { "kind": "wikipedia" | "wikisource" | "gutenberg" | "cc_video", "title": "<page title>" } }

Implemented kinds: `wikipedia` (de.wikipedia.org) and `wikisource` (de.wikisource.org). `gutenberg` and `cc_video` are reserved: the script skips them with a message, because there is no verifiable licence or transcript source for them yet. It never writes a stub.

## Output schema

Array sorted by `unitId`, UTF-8, 2-space indent, sorted keys, trailing newline.

    {
      "unitId": "string",
      "title": "canonical page title (after redirects)",
      "source": {
        "publisher": "Wikipedia (de) | Wikisource (de)",
        "url": "canonical page URL",
        "license": "one of the allowlist",
        "attribution": "author label, title, URL, revision id and timestamp, licence",
        "retrievedAt": "YYYY-MM-DD (UTC)"
      },
      "wordCount": 600-1200,
      "text": "plain-text excerpt, paragraphs separated by a blank line"
    }

## How the data is fetched

- MediaWiki API: `action=query`, `prop=extracts|info|revisions`, `explaintext=1`, `redirects=1`, with a descriptive User-Agent, 3 retries and a pause between units.
- The licence is read from the live wiki (`meta=siteinfo&siprop=rightsinfo`), not typed into the map. Currently both wikis report CC BY-SA 4.0.
- Excerpt: whole paragraphs from the start of the article (lead first), headings dropped, paragraphs under 8 words dropped (captions, list stubs). Reading stops at Literatur, Weblinks, Einzelnachweise and similar reference sections. Cap is 1200 words; if the next paragraph would exceed it, it is cut at a sentence end. An article with fewer than 600 usable words is refused, never padded.

## Provenance guard

Allowlist: `CC BY-SA 4.0`, `CC BY 4.0`, `public domain`, `section-5-UrhG`. An entry whose licence is not on this list is not emitted. A licence that cannot be read from the source is treated as not allowed. Text, sources and transcripts are never generated or filled in.

## Known limits

- `public domain` and `section-5-UrhG` are on the allowlist but no fetcher produces them yet (they need the gutenberg and cc_video kinds, or a verified manual entry).
- Wikisource: the wiki reports CC BY-SA 4.0 for its own contributions. A work transcribed there can have its own rights status, so check the work's author and death year before using a Wikisource unit.
- The CC BY-SA licence requires showing `attribution` wherever the text is displayed and sharing adaptations under the same licence. The app must surface `source.attribution`.
- Wikipedia text changes. `retrievedAt` and the revision id in `attribution` pin the version.
