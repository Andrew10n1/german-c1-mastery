"""Pure logic for the Hörbuch pipeline (7 Dec 2026): book text -> sentences, ASR words ->
sentence timings, sentence runs -> clips. No network, no audio, no vosk import, so it is unit-tested
offline (scripts/test_hoerbuch_align.py). All learner-visible text is the book text itself;
nothing here writes German.
"""
from __future__ import annotations

import difflib
import re
from dataclasses import dataclass, field

ABBREV = {
    "dr", "prof", "hr", "fr", "frl", "st", "nr", "bd", "z", "b", "d", "h", "u", "a", "bzw",
    "ca", "usw", "vgl", "etc", "ggf", "inkl", "evtl", "sog", "jh", "geb", "ders", "dgl", "o",
    "m", "s", "v", "f", "g", "l", "k", "p", "r", "t", "w", "c", "e", "i", "j", "n", "x",
}

TOKEN_RE = re.compile(r"[^\W_]+(?:[-'’][^\W_]+)*", re.UNICODE)


def norm_token(w: str) -> str:
    """Lowercase letters only (digits kept) so book tokens and ASR tokens compare."""
    return re.sub(r"[^\w]|_", "", w.lower().replace("ß", "ss"))


def strip_gutenberg(raw: str) -> str:
    """Cut the Project Gutenberg licence header/footer from a plain-text ebook."""
    s = raw.replace("\r\n", "\n")
    m = re.search(r"\*\*\* ?START OF (?:THE|THIS) PROJECT GUTENBERG EBOOK.*?\*\*\*", s)
    if m:
        s = s[m.end():]
    m = re.search(r"\*\*\* ?END OF (?:THE|THIS) PROJECT GUTENBERG EBOOK", s)
    if m:
        s = s[: m.start()]
    return s


def paragraphs(text: str) -> list[str]:
    """Blank-line separated blocks, hard line breaks joined, _italic_ markers removed."""
    out = []
    for block in re.split(r"\n\s*\n", text):
        t = " ".join(line.strip() for line in block.split("\n") if line.strip())
        t = t.replace("_", "")
        t = re.sub(r"\s+", " ", t).strip()
        if t:
            out.append(t)
    return out


def split_sentences(par: str) -> list[str]:
    """Split one paragraph at . ! ? … (also before a closing quote) when the next char starts a
    new sentence (uppercase letter, digit, opening quote) and the word before the dot is not a
    known abbreviation or a single initial."""
    sents, start = [], 0
    for m in re.finditer(r"[.!?…]+[\"“”„»«’']*\s+", par):
        end = m.end()
        nxt = par[end:end + 1]
        if not nxt:
            continue
        before = par[start:m.start()]
        last = re.findall(r"[^\W_]+", before)
        last_word = last[-1].lower() if last else ""
        if m.group().startswith(".") and (last_word in ABBREV or last_word.isdigit()):
            continue
        if not (nxt.isupper() or nxt.isdigit() or nxt in "„“»«\"'‚‘—–-"):
            continue
        sents.append(par[start:end].strip())
        start = end
    tail = par[start:].strip()
    if tail:
        sents.append(tail)
    return sents


@dataclass
class Sentence:
    text: str
    par: int                      # paragraph index
    tokens: list[str]             # normalised tokens
    first: int = 0                # index of first token in the flat book token list


def book_sentences(text: str) -> tuple[list[Sentence], list[str]]:
    """-> (sentences, flat normalised token list of the whole text)."""
    sentences: list[Sentence] = []
    flat: list[str] = []
    for pi, par in enumerate(paragraphs(text)):
        for s in split_sentences(par):
            toks = [norm_token(t) for t in TOKEN_RE.findall(s)]
            toks = [t for t in toks if t]
            if not toks:
                continue
            sentences.append(Sentence(s, pi, toks, len(flat)))
            flat.extend(toks)
    return sentences, flat


@dataclass
class AsrWord:
    word: str
    start: float
    end: float


def _close(a: str, b: str) -> bool:
    if a == b:
        return True
    if min(len(a), len(b)) < 4:
        return False
    return difflib.SequenceMatcher(None, a, b).ratio() >= 0.78


def locate_window(asr: list[str], book: list[str], pad: int = 250, n: int = 4) -> tuple[int, int] | None:
    """Rough book-token window for an ASR token list, by voting on diagonals of unique n-grams."""
    if len(asr) < n + 2 or len(book) < n + 2:
        return None
    index: dict[tuple, list[int]] = {}
    for i in range(len(book) - n + 1):
        index.setdefault(tuple(book[i:i + n]), []).append(i)
    votes: dict[int, int] = {}
    for j in range(len(asr) - n + 1):
        hits = index.get(tuple(asr[j:j + n]))
        if hits and len(hits) == 1:
            d = hits[0] - j
            votes[d // 100] = votes.get(d // 100, 0) + 1
    if not votes:
        return None
    best = max(votes, key=lambda k: votes[k] + votes.get(k - 1, 0) * 0.5 + votes.get(k + 1, 0) * 0.5)
    if votes[best] < 3:
        return None
    diag = best * 100 + 50
    lo = max(0, diag - pad)
    hi = min(len(book), diag + len(asr) + pad)
    return lo, hi


def align_tokens(asr: list[str], window: list[str], offset: int) -> dict[int, int]:
    """Map flat-book-token index -> ASR index. Exact matches via SequenceMatcher, then close
    (fuzzy) pairs inside replace blocks of equal length."""
    sm = difflib.SequenceMatcher(None, window, asr, autojunk=False)
    mapping: dict[int, int] = {}
    for tag, a0, a1, b0, b1 in sm.get_opcodes():
        if tag == "equal":
            for k in range(a1 - a0):
                mapping[offset + a0 + k] = b0 + k
        elif tag == "replace" and (a1 - a0) == (b1 - b0):
            for k in range(a1 - a0):
                if _close(window[a0 + k], asr[b0 + k]):
                    mapping[offset + a0 + k] = b0 + k
    return mapping


@dataclass
class TimedSentence:
    text: str
    start: float
    end: float
    coverage: float               # share of the sentence's tokens that were matched
    good: bool
    par: int = 0
    words: int = 0


def time_sentences(
    sentences: list[Sentence],
    mapping: dict[int, int],
    asr_words: list[AsrWord],
    lo: int,
    hi: int,
    min_coverage: float = 0.7,
    pad_start: float = 0.12,
    pad_end: float = 0.28,
    max_internal_gap: float = 2.5,
) -> list[TimedSentence]:
    """Timing for each sentence whose tokens fall in [lo, hi). A sentence is 'good' when its first
    and last tokens (within 2 positions) are matched, coverage >= min_coverage and matched
    times are monotone with no gap above max_internal_gap."""
    out: list[TimedSentence] = []
    for s in sentences:
        a, b = s.first, s.first + len(s.tokens)
        if a < lo or b > hi:
            continue
        idxs = [mapping.get(a + k) for k in range(len(s.tokens))]
        matched = [(k, i) for k, i in enumerate(idxs) if i is not None]
        cov = len(matched) / len(s.tokens)
        good = False
        start = end = 0.0
        if matched:
            k_first, i_first = matched[0]
            k_last, i_last = matched[-1]
            ends_ok = k_first <= 2 and k_last >= len(s.tokens) - 3
            mono = all(matched[x][1] < matched[x + 1][1] for x in range(len(matched) - 1))
            start = asr_words[i_first].start - pad_start
            end = asr_words[i_last].end + pad_end
            gaps_ok = all(
                asr_words[matched[x + 1][1]].start - asr_words[matched[x][1]].end <= max_internal_gap
                for x in range(len(matched) - 1)
            )
            good = ends_ok and mono and gaps_ok and cov >= min_coverage and end > start
        out.append(TimedSentence(s.text, max(0.0, start), end, cov, good, s.par, len(s.tokens)))
    return out


@dataclass
class Clip:
    sentences: list[TimedSentence] = field(default_factory=list)

    @property
    def start(self) -> float:
        return self.sentences[0].start

    @property
    def end(self) -> float:
        return self.sentences[-1].end

    @property
    def duration(self) -> float:
        return self.end - self.start

    @property
    def coverage(self) -> float:
        tot = sum(s.words for s in self.sentences)
        return sum(s.coverage * s.words for s in self.sentences) / tot if tot else 0.0


def pick_clips(
    timed: list[TimedSentence],
    min_len: float = 45.0,
    max_len: float = 90.0,
    max_sentence: float = 28.0,
    max_between_gap: float = 1.6,
    max_clips: int | None = None,
) -> list[Clip]:
    """Greedy, contiguous good sentences -> clips of min_len..max_len seconds ending on a
    sentence boundary. A bad or over-long sentence, or a pause above max_between_gap between
    sentences (likely cut text), closes the current run."""
    clips: list[Clip] = []
    cur: list[TimedSentence] = []

    def flush():
        nonlocal cur
        if cur and (cur[-1].end - cur[0].start) >= min_len:
            clips.append(Clip(cur))
        cur = []

    for s in timed:
        if not s.good or (s.end - s.start) > max_sentence:
            flush()
            continue
        if cur and (s.start - cur[-1].end) > max_between_gap:
            flush()
        if cur and (s.end - cur[0].start) > max_len:
            flush()
        cur.append(s)
        if (cur[-1].end - cur[0].start) >= min_len and (cur[-1].end - cur[0].start) <= max_len:
            # keep extending until the next sentence would break max_len; closing is handled lazily
            pass
    flush()
    if max_clips is not None and len(clips) > max_clips:
        step = len(clips) / max_clips          # spread the picks over the whole section
        clips = [clips[int(i * step)] for i in range(max_clips)]
    return clips


def sentence_times_rel(clip: Clip) -> list[dict]:
    t0 = clip.start
    return [
        {"text": s.text, "start": round(s.start - t0, 2), "end": round(s.end - t0, 2), "par": s.par}
        for s in clip.sentences
    ]
