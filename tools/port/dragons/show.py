#!/usr/bin/env python3
"""Print each distinct compiler error (with its symbol/required/found lines and the source line) for files matching REGEX."""
import re,sys
log,rx=sys.argv[1],sys.argv[2]; L=open(log).read().split('\n'); seen=set()
for i,l in enumerate(L):
    m=re.match(r'\s*(/\S+\.java):(\d+): error: (.*)',l)
    if not m or not re.search(rx,m.group(1)) or (m.group(1),m.group(2),m.group(3)) in seen: continue
    seen.add((m.group(1),m.group(2),m.group(3)))
    extra=[L[j].strip() for j in range(i+1,min(i+6,len(L))) if re.search(r'symbol:|required:|found:|location:',L[j])]
    src=open(m.group(1)).read().split('\n')[int(m.group(2))-1].strip()
    print('%s:%s %s %s\n    %s'%(re.sub(r'.*/','',m.group(1)),m.group(2),m.group(3)[:120],' | '.join(extra)[:200],src[:170]))
