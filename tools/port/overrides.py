#!/usr/bin/env python3
"""Find methods that overrode vanilla in the 1.20.1 jar but no longer override anything in the 26.2 port.

The decompiler drops @Override, so a vanilla method that was renamed or re-signed on 26.2 leaves the
ported method compiling as a new, never-called method. In the original jars a method that overrides
vanilla carries an SRG name (m_12345_); this maps it to mojmap, finds it in the compiled port and walks
the port's supertypes (26.2 jar, shim, fabric api) for a method with the same name and descriptor.

usage: overrides.py SRG2MOJ CLASSES_DIR CLASSPATH_JARS(:-separated) ORIGINAL_JAR[=old.pkg/=new.pkg/]...
"""
import re, struct, sys, zipfile, os, collections

def parse(data):
    if data[:4] != b'\xca\xfe\xba\xbe': return None
    i = 10; n = struct.unpack('>H', data[8:10])[0]; cp = [None] * n; k = 1
    while k < n:
        t = data[i]
        if t == 1:
            ln = struct.unpack('>H', data[i+1:i+3])[0]; cp[k] = data[i+3:i+3+ln].decode('utf-8', 'replace'); i += 3 + ln
        elif t in (3, 4): i += 5
        elif t in (5, 6): i += 9; k += 1
        elif t == 7: cp[k] = ('C', struct.unpack('>H', data[i+1:i+3])[0]); i += 3
        elif t in (8, 16, 19, 20): i += 3
        elif t in (9, 10, 11, 12, 17, 18): i += 5
        elif t == 15: i += 4
        else: raise ValueError(t)
        k += 1
    acc, this, sup, ic = struct.unpack('>HHHH', data[i:i+8]); i += 8
    cname = lambda idx: cp[cp[idx][1]] if idx else None
    itf = [cname(struct.unpack('>H', data[i+2*j:i+2*j+2])[0]) for j in range(ic)]; i += 2 * ic
    def members(i):
        cnt = struct.unpack('>H', data[i:i+2])[0]; i += 2; out = []
        for _ in range(cnt):
            a, nm, ds, ac = struct.unpack('>HHHH', data[i:i+8]); i += 8
            for _ in range(ac):
                ln = struct.unpack('>I', data[i+2:i+6])[0]; i += 6 + ln
            out.append((a, cp[nm], cp[ds]))
        return out, i
    _, i = members(i)
    methods, i = members(i)
    return dict(name=cname(this), sup=cname(sup), itf=itf, acc=acc, methods=methods)

class Path:
    def __init__(self, dirs, jars):
        self.dirs = dirs; self.jars = [zipfile.ZipFile(j) for j in jars]; self.cache = {}
    def get(self, name):
        if name in self.cache: return self.cache[name]
        res = None
        for d in self.dirs:
            p = os.path.join(d, name + '.class')
            if os.path.exists(p): res = parse(open(p, 'rb').read()); break
        if res is None:
            for z in self.jars:
                try: res = parse(z.read(name + '.class')); break
                except KeyError: pass
        self.cache[name] = res
        return res

def supertypes(path, cls):
    seen = set(); todo = [cls['sup']] + cls['itf']; out = []
    while todo:
        n = todo.pop()
        if not n or n in seen: continue
        seen.add(n); c = path.get(n)
        if c is None: out.append((n, None)); continue
        out.append((n, c)); todo += [c['sup']] + c['itf']
    return out

def strip_ret(d): return d[:d.index(')') + 1]

MOD = ('pifini20bit/', 'com/wildminds/liveengine/')

def main():
    srg = dict(l.split() for l in open(sys.argv[1]) if len(l.split()) == 2)
    classes = sys.argv[2]; jars = [j for j in sys.argv[3].split(':') if j]
    path = Path([classes], jars)
    for spec in sys.argv[4:]:
        jar, *ren = spec.split('=')
        ren = [(ren[i], ren[i+1]) for i in range(0, len(ren), 2)]
        z = zipfile.ZipFile(jar)
        for e in sorted(z.namelist()):
            if not e.endswith('.class'): continue
            orig = parse(z.read(e))
            if orig is None: continue
            name = orig['name']
            for a, b in ren:
                if name.startswith(a): name = b + name[len(a):]
            port = path.get(name)
            olds = [(nm, ds) for acc, nm, ds in orig['methods'] if re.match(r'm_\d+_$', nm) and not acc & 0x1008]  # skip static, synthetic
            if not olds: continue
            if port is None:
                print(f'GONE  {name} (class not in the port)'); continue
            sups = supertypes(path, port)
            missing = [n for n, c in sups if c is None and not n.startswith('java/')]
            for nm, ds in olds:
                moj = srg.get(nm, nm)
                mine = [(a, d) for a, n2, d in port['methods'] if n2 == moj and not a & 0x1008]
                if not mine:
                    print(f'NOTIN {name}.{moj}{strip_ret(ds)} (1.20 override; no method of that name in the port)'); continue
                for a, d in mine:
                    hit = False; near = []
                    for sn, sc in sups:
                        # only a vanilla (or loader) method counts: a match on the port's own super class may itself be lost
                        if sc is None or sn.startswith(MOD): continue
                        for sa, sm, sd in sc['methods']:
                            if sm == moj and not sa & 0x000A:  # not private/static
                                if sd == d or strip_ret(sd) == strip_ret(d): hit = True
                                else: near.append(f'{sn.rsplit("/",1)[-1]}{sd}')
                    if not hit:
                        print(f'LOST  {name}.{moj}{d}' + (f'  supers have: {", ".join(sorted(set(near))[:4])}' if near else '  (no super method of that name)'))
            if missing: print(f'  (unresolved supertypes of {name}: {missing})')

main()
