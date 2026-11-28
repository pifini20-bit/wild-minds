#!/usr/bin/env python3
"""Points net.minecraft / com.mojang imports that no longer exist in 26.2 at the class's new package, when the simple
name is unique in the 26.2 jar. Usage: fix_imports.py CLASSLIST DIR...   (CLASSLIST: one FQN per line)"""
import os, re, sys, collections
classes = set(open(sys.argv[1]).read().split())
by_simple = collections.defaultdict(list)
for c in classes:
    by_simple[c.rsplit('.', 1)[1]].append(c)
changed = 0; unresolved = collections.Counter()
for root in sys.argv[2:]:
    for dp, dn, fn in os.walk(root):
        for f in fn:
            if not f.endswith('.java'): continue
            p = os.path.join(dp, f); s = open(p).read(); o = s
            def fix(m):
                fq = m.group(2)
                if not fq.startswith(('net.minecraft.', 'com.mojang.')): return m.group(0)
                outer = fq
                parts = fq.split('.')
                # find the longest prefix that is a class (nested imports like a.b.Outer.Inner)
                for i in range(len(parts), 1, -1):
                    cand = '.'.join(parts[:i])
                    if cand in classes:
                        return m.group(0)
                    if parts[i - 1][:1].isupper():
                        outer = cand
                # outer = first capitalised segment
                for i, seg in enumerate(parts):
                    if seg[:1].isupper():
                        top = '.'.join(parts[:i + 1]); rest = '.'.join(parts[i + 1:]); simple = seg; break
                else:
                    return m.group(0)
                c = by_simple.get(simple, [])
                if len(c) == 1:
                    return m.group(1) + c[0] + ('.' + rest if rest else '') + ';'
                unresolved[top] += 1
                return m.group(0)
            s = re.sub(r'^(import (?:static )?)([\w.]+);', fix, s, flags=re.M)
            if s != o: open(p, 'w').write(s); changed += 1
print('files changed', changed)
for k, v in unresolved.most_common(40): print('unresolved', v, k)
