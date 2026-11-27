#!/usr/bin/env python3
"""Converts NeoForge access transformers to Fabric access-widener lines for 26.2, checked against the game jar.

Usage: at2aw.py JAR AT_FILE... > lines
SRG names (m_123_/f_123_) are replaced by the mapped name from the entry's comment. An entry whose class or member no
longer exists is dropped (listed on stderr); a method whose descriptor changed but whose name is unique in its class
uses the jar's descriptor."""
import re, subprocess, sys, collections
jar = sys.argv[1]
entries = []
for at in sys.argv[2:]:
    for line in open(at):
        line = line.rstrip('\n')
        m = re.match(r'^\s*(public|protected|default|private)([-+]f)?\s+([\w.$]+)(?:\s+([^\s#]+))?\s*(?:#\s*(\S+))?', line)
        if not m: continue
        acc, fin, cls, member, comment = m.groups()
        if member and re.match(r'^[mf]_\d+_', member):
            if not comment: continue
            member = re.sub(r'^[mf]_\d+_', comment, member)
        entries.append((acc, fin, cls, member))
classes = sorted({e[2] for e in entries})
info = {}  # class -> {'fields': {name: desc}, 'methods': {name: [desc]}, 'final': bool}
for i in range(0, len(classes), 150):
    batch = classes[i:i + 150]
    out = subprocess.run(['/opt/jdk25/bin/javap', '-p', '-s', '-cp', jar] + batch, capture_output=True, text=True).stdout
    cur = None; last = None
    for l in out.split('\n'):
        cm = re.match(r'^(?:public |protected |private )?(?:abstract |static |final |sealed |non-sealed )*(?:class|interface|enum|record) ([\w.$]+)', l)
        if cm:
            cur = cm.group(1); info[cur] = {'fields': {}, 'methods': collections.defaultdict(list)}; continue
        if cur is None: continue
        dm = re.match(r'^\s+descriptor: (\S+)', l)
        if dm and last:
            kind, name = last
            if kind == 'f': info[cur]['fields'][name] = dm.group(1)
            else: info[cur]['methods'][name].append(dm.group(1))
            last = None; continue
        mm = re.match(r'^\s+.*?([\w$<>]+)\((.*)\)( throws .*)?;$', l)
        if mm:
            name = mm.group(1)
            if name in (cur, cur.rsplit('.', 1)[-1], cur.rsplit('.', 1)[-1].rsplit('$', 1)[-1]): name = '<init>'
            last = ('m', name); continue
        fm = re.match(r'^\s+.*\s([\w$]+);$', l)
        if fm: last = ('f', fm.group(1))
seen = set(); dropped = 0
for acc, fin, cls, member in entries:
    owner = cls.replace('.', '/')
    if cls not in info: print('drop class', cls, file=sys.stderr); dropped += 1; continue
    lines = []
    if not member:
        if acc in ('public', 'protected'): lines.append(f'accessible class {owner}')
        if fin == '-f': lines.append(f'extendable class {owner}')
    elif member in ('*', '*()'):
        if member == '*':
            for name, desc in info[cls]['fields'].items():
                lines.append(f'accessible field {owner} {name} {desc}')
                if fin == '-f': lines.append(f'mutable field {owner} {name} {desc}')
        else:
            for name, descs in info[cls]['methods'].items():
                if name == '<clinit>': continue
                for desc in descs:
                    lines.append(f'accessible method {owner} {name} {desc}')
                    if fin == '-f' or acc == 'protected': lines.append(f'extendable method {owner} {name} {desc}')
    elif '(' in member:
        name, desc = member.split('(', 1); desc = '(' + re.sub(r'L([\w.$]+);', lambda x: 'L' + x.group(1).replace('.', '/') + ';', desc)
        descs = info[cls]['methods'].get(name, [])
        if desc not in descs:
            if len(descs) == 1: desc = descs[0]
            else: print('drop method', cls, member, file=sys.stderr); dropped += 1; continue
        lines.append(f'accessible method {owner} {name} {desc}')
        if fin == '-f' or acc == 'protected': lines.append(f'extendable method {owner} {name} {desc}')
    else:
        desc = info[cls]['fields'].get(member)
        if not desc: print('drop field', cls, member, file=sys.stderr); dropped += 1; continue
        lines.append(f'accessible field {owner} {member} {desc}')
        if fin == '-f': lines.append(f'mutable field {owner} {member} {desc}')
    for l in lines:
        if l not in seen: seen.add(l); print(l)
print(f'{len(seen)} lines, {dropped} dropped', file=sys.stderr)
