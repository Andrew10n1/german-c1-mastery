# Recomputes allowedHosts of every `lib_` feed in c1_content_sources.json the way the app validates them: the feed host, every
# redirect hop, and the host of each item <link> (items whose link host is not listed are dropped by the app).
# Usage: python3 -I scripts/fix_feed_hosts.py c1_content_sources.json
import json, sys, re, urllib.request, urllib.parse, http.client, ssl
UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/126.0.0.0 Mobile Safari/537.36"
p = sys.argv[1]; cfg = json.load(open(p, encoding="utf-8"))
class _Cap(urllib.request.HTTPRedirectHandler):
    def __init__(self): self.hosts = set()
    def redirect_request(self, req, fp, code, msg, headers, newurl):
        self.hosts.add(urllib.parse.urlparse(newurl).hostname.lower())
        return super().redirect_request(req, fp, code, msg, headers, newurl)
def fetch(u):
    cap = _Cap(); cap.hosts.add(urllib.parse.urlparse(u).hostname.lower())
    op = urllib.request.build_opener(cap)
    r = op.open(urllib.request.Request(u, headers={"User-Agent": UA, "Accept": "application/rss+xml, application/xml, text/xml"}), timeout=25)
    return cap.hosts, r.read(2_500_000).decode("utf-8", "replace"), r.status
fixed = bad = 0
drop = set()
for f in cfg["feeds"]:
    if not f["id"].startswith("lib_"): continue
    try: hosts, xml, st = fetch(f["feedUrl"])
    except Exception as e: print("ERR", f["id"], str(e)[:50]); bad += 1; drop.add(f["id"]); continue
    links = re.findall(r"<item[^>]*>.*?</item>", xml, re.S)
    link_hosts = []
    for it in links[:40]:
        m = re.search(r"<link>\s*(?:<!\[CDATA\[)?\s*(https?://[^<\s\]]+)", it)
        if m:
            h = urllib.parse.urlparse(m.group(1)).hostname
            if h: link_hosts.append(h.lower())
    keep = [h for h in link_hosts if True]
    for h in set(keep): hosts.add(h)
    for h in list(hosts): hosts.add(h[4:] if h.startswith("www.") else "www." + h if h.count(".") == 1 else h)
    if not links or not link_hosts: print("NOLINKS", f["id"], st, len(links)); bad += 1; drop.add(f["id"])
    f["allowedHosts"] = sorted(hosts); fixed += 1
# feeds whose items carry no link (or that fail) would load zero items in Entdecken: they stay in PodcastFeedLibrary only
cfg["feeds"] = [f for f in cfg["feeds"] if f["id"] not in drop]
json.dump(cfg, open(p, "w", encoding="utf-8"), ensure_ascii=False, indent=2); print("fixed", fixed, "bad", bad)
