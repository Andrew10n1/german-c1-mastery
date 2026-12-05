#!/usr/bin/env python3
"""Fast Kotlin balance check: (), {}, [] per .kt file, ignoring comments, strings, chars.
Usage: precheck_kotlin.py [files...]   (default: .kt files changed vs origin/main, else all tracked)
Exit 1 with file:line of the first mismatch. Seconds, no Gradle. Added 5 Dec 2026, Instinct."""
import subprocess, sys
PAIRS = {')': '(', '}': '{', ']': '['}

def check(path):
    s = open(path, encoding='utf-8', errors='replace').read()
    st, i, n, line = [], 0, len(s), 1
    tmpl = []  # brace depth markers for "${" inside strings
    while i < n:
        c = s[i]
        if c == '\n':
            line += 1; i += 1; continue
        if s.startswith('//', i):
            while i < n and s[i] != '\n': i += 1
            continue
        if s.startswith('/*', i):
            d = 1; i += 2
            while i < n and d:
                if s.startswith('/*', i): d += 1; i += 2
                elif s.startswith('*/', i): d -= 1; i += 2
                else:
                    if s[i] == '\n': line += 1
                    i += 1
            continue
        if s.startswith('"""', i):
            i += 3
            while i < n and not s.startswith('"""', i):
                if s.startswith('${', i):
                    d = 1; i += 2
                    while i < n and d:
                        if s[i] == '{': d += 1
                        elif s[i] == '}': d -= 1
                        elif s[i] == '\n': line += 1
                        i += 1
                    continue
                if s[i] == '\n': line += 1
                i += 1
            i += 3
            while i < n and s[i] == '"': i += 1
            continue
        if c == '"':
            i += 1
            while i < n and s[i] != '"' and s[i] != '\n':
                if s[i] == '\\': i += 2; continue
                if s.startswith('${', i):
                    d = 1; i += 2
                    while i < n and d:
                        if s[i] == '{': d += 1
                        elif s[i] == '}': d -= 1
                        i += 1
                    continue
                i += 1
            i += 1
            continue
        if c == "'":
            j = i + 1
            if j < n and s[j] == '\\': j += 2
            else: j += 1
            while j < n and s[j] != "'" and s[j] != '\n': j += 1
            if j < n and s[j] == "'": i = j + 1; continue
        if c in '({[': st.append((c, line))
        elif c in PAIRS:
            if not st or st[-1][0] != PAIRS[c]:
                return f"{path}:{line}: unexpected '{c}'" + (f" (open '{st[-1][0]}' from line {st[-1][1]})" if st else "")
            st.pop()
        i += 1
    if st:
        return f"{path}:{st[-1][1]}: unclosed '{st[-1][0]}'"
    return None

files = sys.argv[1:]
if not files:
    try:
        out = subprocess.run(['git', 'diff', '--name-only', 'origin/main...HEAD'], capture_output=True, text=True, check=True).stdout
    except Exception:
        out = subprocess.run(['git', 'ls-files'], capture_output=True, text=True).stdout
    files = [f for f in out.split('\n') if f.endswith('.kt')]
bad = [e for e in (check(f) for f in files if f.endswith('.kt')) if e]
print('\n'.join(bad) if bad else f"precheck ok ({len(files)} .kt files)")
sys.exit(1 if bad else 0)
