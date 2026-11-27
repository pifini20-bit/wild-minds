#!/usr/bin/env python3
"""Removes the ported mods' data generation hooks: methods taking a GatherDataEvent, and lines registering them as
listeners. Data generation isn't ported; the mods ship the data it generated. Usage: strip_datagen.py DIR..."""
import os, re, subprocess, sys
PRUNE = os.path.join(os.path.dirname(__file__), 'javaprune.py')
for root in sys.argv[1:]:
    for dp, dn, fn in os.walk(root):
        for f in fn:
            if not f.endswith('.java'): continue
            p = os.path.join(dp, f); s = open(p).read()
            if 'GatherDataEvent' not in s: continue
            names = set(re.findall(r'\b(?:void|static void|private void|public void)\s+(\w+)\s*\(\s*(?:final\s+)?(?:[\w.]+\.)?GatherDataEvent(?:\.\w+)?\s+\w+\s*\)', s))
            names |= set(re.findall(r'\s(\w+)\s*\(\s*(?:final\s+)?(?:[\w.]+\.)?GatherDataEvent(?:\.\w+)?\s+\w+\s*\)\s*\{', s))
            if not names: continue
            lines = s.split('\n')
            lines = [l for l in lines if not any(re.search(r'::' + n + r'\b', l) for n in names)]
            open(p, 'w').write('\n'.join(lines))
            subprocess.run([sys.executable, PRUNE, p, '--drop'] + sorted(names), check=True)
            print(p, sorted(names))
