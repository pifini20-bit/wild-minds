#!/usr/bin/env python3
"""Removes imports whose simple name no longer appears in the file (after pruning). Usage: unused_imports.py FILE..."""
import re, sys
for f in sys.argv[1:]:
    s = open(f).read()
    lines = s.split('\n'); body = '\n'.join(l for l in lines if not l.startswith('import '))
    body = re.sub(r'/\*.*?\*/', '', body, flags=re.S)
    out = []
    for l in lines:
        m = re.match(r'import (static )?[\w.]+\.(\w+);$', l)
        if m and m.group(2) != '*' and not re.search(r'\b' + m.group(2) + r'\b', body):
            continue
        out.append(l)
    if len(out) != len(lines): open(f, 'w').write('\n'.join(out))
