#!/usr/bin/env python3
"""Decompiled switch cases re-declare a variable another case declared ("variable X is already defined"): rename the
later one (and its uses up to the next case label or the end of its block) X_N. Usage: dupvars.py LOG"""
import re,sys
L=open(sys.argv[1]).read().split('\n'); todo={}
for l in L:
    m=re.match(r'\s*(/\S+\.java):(\d+): error: variable (\w+) is already defined',l)
    if m: todo.setdefault(m.group(1),set()).add((int(m.group(2)),m.group(3)))
for p,items in todo.items():
    T=open(p).read().split('\n')
    for ln,var in sorted(items,reverse=True):
        new='%s_%d'%(var,ln)
        i=ln-1
        if not re.search(r'\b%s\b'%var,T[i]): continue
        T[i]=re.sub(r'\b%s\b'%var,new,T[i],count=1)
        depth=0
        for j in range(i+1,len(T)):
            if re.match(r'\s*(case\b.*:|default\s*:|case\b.*->)',T[j]) and depth<=0: break
            depth+=T[j].count('{')-T[j].count('}')
            if depth<0: break
            T[j]=re.sub(r'(?<![\w.])%s\b'%var,new,T[j])
    open(p,'w').write('\n'.join(T)); print(p,len(items))
