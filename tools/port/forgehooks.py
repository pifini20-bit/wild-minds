#!/usr/bin/env python3
"""List methods of the original 1.20 jars that nothing in the jars calls: on Forge those were called by the loader
(IForgeItem / IForgeEntity / IClientItemExtensions / event handlers ...), so the port needs a caller for each.

usage: forgehooks.py JAR...   (prints owner.method(desc) per line)
"""
import struct, sys, zipfile, re

def parse(data):
    i = 10; n = struct.unpack('>H', data[8:10])[0]; cp = [None] * n; k = 1; refs = []
    while k < n:
        t = data[i]
        if t == 1:
            ln = struct.unpack('>H', data[i+1:i+3])[0]; cp[k] = data[i+3:i+3+ln].decode('utf-8', 'replace'); i += 3 + ln
        elif t in (3, 4): i += 5
        elif t in (5, 6): i += 9; k += 1
        elif t == 7: cp[k] = ('C', struct.unpack('>H', data[i+1:i+3])[0]); i += 3
        elif t in (8, 16, 19, 20): i += 3
        elif t in (9, 10, 11):
            refs.append((t, struct.unpack('>H', data[i+3:i+5])[0])); i += 5
        elif t == 12: cp[k] = ('NT', struct.unpack('>H', data[i+1:i+3])[0], struct.unpack('>H', data[i+3:i+5])[0]); i += 5
        elif t in (17, 18): i += 5
        elif t == 15: i += 4
        else: raise ValueError(t)
        k += 1
    called = set()
    for t, nt in refs:
        if t in (10, 11) and cp[nt]: called.add(cp[cp[nt][1]])
    acc, this, sup, ic = struct.unpack('>HHHH', data[i:i+8]); i += 8
    cname = lambda idx: cp[cp[idx][1]] if idx else None
    i += 2 * ic
    def members(i):
        cnt = struct.unpack('>H', data[i:i+2])[0]; i += 2; out = []
        for _ in range(cnt):
            a, nm, ds, ac = struct.unpack('>HHHH', data[i:i+8]); i += 8
            for _ in range(ac):
                ln = struct.unpack('>I', data[i+2:i+6])[0]; i += 6 + ln
            out.append((a, cp[nm], cp[ds]))
        return out, i
    _, i = members(i); methods, i = members(i)
    # string constants also name methods (reflection, mixin targets): count them as calls
    strings = {s for s in cp if isinstance(s, str)}
    return cname(this), cname(sup), methods, called

decl = []; called = set()
for jar in sys.argv[1:]:
    z = zipfile.ZipFile(jar)
    for e in z.namelist():
        if not e.endswith('.class'): continue
        name, sup, methods, c = parse(z.read(e)); called |= c
        for a, nm, ds in methods:
            if a & 0x1008 or nm.startswith(('<', 'lambda$', 'access$')) or re.match(r'[mf]_\d+_$', nm): continue
            decl.append((name, sup, nm, ds, a))
for name, sup, nm, ds, a in sorted(decl):
    if nm in called or nm in ('values', 'valueOf', 'main'): continue
    print(f'{name}.{nm}{ds}  [super {sup}]')
