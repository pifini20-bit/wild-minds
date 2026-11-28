#!/usr/bin/env python3
"""On each line the compiler reports with `cannot find symbol` + the given symbol, apply a regex replacement.
Usage: revert_at.py LOG SYMBOL_REGEX PATTERN REPLACEMENT"""
import re,sys
log,sym,pat,rep=sys.argv[1:5]; L=open(log).read().split('\n'); fix={}
for i,l in enumerate(L):
    m=re.match(r'\s*(/\S+\.java):(\d+): error: cannot find symbol',l)
    if m:
        for j in range(i+1,min(i+5,len(L))):
            if 'symbol:' in L[j]:
                if re.search(sym,L[j]): fix.setdefault(m.group(1),set()).add(int(m.group(2)))
                break
n=0
for p,lines in fix.items():
    T=open(p).read().split('\n')
    for ln in lines:
        o=T[ln-1]; T[ln-1]=re.sub(pat,rep,o); n+=T[ln-1]!=o
    open(p,'w').write('\n'.join(T))
print('changed',n,'lines')
