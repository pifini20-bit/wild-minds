#!/usr/bin/env python3
"""shimreach [--delete]: shim classes reachable from the ported mods (minus excluded sources); deletes the rest with --delete."""
import os,re,sys,fnmatch
W='/home/user/wild-minds'
SHIM=W+'/ports/neoforge/java'
EXCL=['slimeknights/mantle/plugin/*','slimeknights/tconstruct/library/data/*.java','slimeknights/tconstruct/library/data/tinkering/*','slimeknights/tconstruct/library/data/material/*','slimeknights/tconstruct/plugin/*','slimeknights/mantle/datagen/*','slimeknights/tconstruct/*/data/*Provider.java','slimeknights/tconstruct/*/data/*/*Provider.java','slimeknights/tconstruct/common/data/DatagenComponentBootstrap.java']
import json
KEEP_ALWAYS={i.replace('/','.') for v in json.load(open(W+'/ports/neoforge/injected_interfaces.json')).values() for i in v}|{'com.wildminds.port.neoforged.fml.ModLoader','com.wildminds.port.neoforged.neoforge.common.NeoForgeMod'}
idx={}
for dp,dn,fn in os.walk(SHIM):
    for f in fn:
        if f.endswith('.java'):
            p=os.path.join(dp,f); idx[os.path.relpath(p,SHIM)[:-5].replace('/','.')]=p
pk={}
for fq in idx: pk.setdefault(fq.rsplit('.',1)[0],set()).add(fq.rsplit('.',1)[1])
def refs(text,own=None):
    out=set()
    for m in re.finditer(r'^import\s+(?:static\s+)?(com\.wildminds\.port\.neoforged\.[\w.]+?)(\.\*)?;',text,re.M):
        n=m.group(1)
        if m.group(2) and n in pk:
            for c in pk[n]:
                if re.search(r'\b'+c+r'\b',text): out.add(n+'.'+c)
            continue
        while n not in idx and n.count('.')>3: n=n.rsplit('.',1)[0]
        if n in idx: out.add(n)
    for m in re.finditer(r'\b(com\.wildminds\.port\.neoforged(?:\.[a-z]\w*)+\.[A-Z]\w*)',text):
        if m.group(1) in idx: out.add(m.group(1))
    if own and own in pk:
        for c in pk[own]:
            if re.search(r'\b'+c+r'\b',text): out.add(own+'.'+c)
    return out
need=set(KEEP_ALWAYS)
for root in [W+'/ports/mantle/java',W+'/ports/tconstruct/java',W+'/src',W+'/ports/neoforge/java/com/wildminds/port/neoforged/mixin']:
    for dp,dn,fn in os.walk(root):
        for f in fn:
            if not f.endswith('.java'): continue
            p=os.path.join(dp,f); rel=os.path.relpath(p,root)
            if any(fnmatch.fnmatch(rel,g) for g in EXCL): continue
            need|=refs(open(p).read())
todo=list(need)
while todo:
    c=todo.pop()
    if c not in idx: continue
    for d in refs(open(idx[c]).read(), c.rsplit('.',1)[0]):
        if d not in need: need.add(d); todo.append(d)
dead=[c for c in idx if c not in need and not c.startswith('com.wildminds.port.neoforged.mixin.')]
print('shim',len(idx),'reachable',len([c for c in idx if c in need]),'dead',len(dead))
if '--delete' in sys.argv:
    for c in dead: os.remove(idx[c])
else:
    print('\n'.join(sorted(dead)))
