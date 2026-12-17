#!/usr/bin/env python3
"""Writes ArDict.java (فصحى) and EgDict.java (مصري) from ar.json / arz.json.

The two JSON files are the source of truth: one object per register, keyed by the exact
English string the code passes to Loc.t(). Run this after editing either file:

    python3 common/dict/gen.py

It prints how many keys each register has and which keys one register is missing, so a
translation can never silently fall through to the other language.
"""
import json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
OUT = os.path.join(ROOT, 'common', 'src', 'main', 'java', 'com', 'r3', 'common')

TARGETS = [
    ('ar.json', 'ArDict', 'English -> Arabic (فصحى) text for the whole app. Keys are the exact English strings used in the code.'),
    ('arz.json', 'EgDict', 'English -> Egyptian Arabic (مصري) text for the whole app. Keys are the exact English strings used in the code.'),
]


def esc(s):
    out = []
    for ch in s:
        if ch == '"':
            out.append('\\"')
        elif ch == '\\':
            out.append('\\\\')
        elif ch == '\n':
            out.append('\\n')
        elif ch == '\r':
            out.append('\\r')
        elif ch == '\t':
            out.append('\\t')
        elif 32 <= ord(ch) < 127:
            out.append(ch)
        else:
            out.append('\\u%04x' % ord(ch))
    return ''.join(out)


def main():
    maps = {f: json.load(open(os.path.join(HERE, f), encoding='utf-8')) for f, _, _ in TARGETS}
    for fname, cls, doc in TARGETS:
        m = maps[fname]
        body = ['package com.r3.common;', '', 'import java.util.Map;', '',
                '/** %s */' % doc, 'final class %s {' % cls,
                '    private %s() {}' % cls, '',
                '    static void fill(Map<String, String> m) {']
        for k in sorted(m):
            body.append('        m.put("%s", "%s");' % (esc(k), esc(m[k])))
        body += ['    }', '}', '']
        open(os.path.join(OUT, cls + '.java'), 'w', encoding='utf-8').write('\n'.join(body))
        print('%s: %d keys' % (cls, len(m)))
    a, e = maps['ar.json'], maps['arz.json']
    only_a = sorted(set(a) - set(e))
    only_e = sorted(set(e) - set(a))
    print('missing from مصري:', len(only_a), only_a[:10])
    print('missing from فصحى:', len(only_e), only_e[:10])
    return 0


if __name__ == '__main__':
    sys.exit(main())
