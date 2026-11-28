#!/usr/bin/env python3
"""javaprune FILE NAME... : keep only top-level class members (methods, fields, nested types) whose name is listed
(plus constructors and static/instance initializer blocks). Unused imports are left for the compiler to ignore."""
import re,sys
drop='--drop' in sys.argv
args=[a for a in sys.argv[1:] if a!='--drop']
f=args[0]; keep=set(args[1:])
s=open(f).read()
# find the first top-level type body
m=re.search(r'^(public\s+)?(final\s+|abstract\s+)*(class|interface|enum|record)\s+(\w+)[^{]*\{',s,re.M)
cls=m.group(4); start=m.end()
def skip_str(s,i):
    q=s[i]; i+=1
    if s.startswith('""',i-1) and s.startswith('"""',i-1):
        e=s.index('"""',i+2); return e+3
    while s[i]!=q:
        if s[i]=='\\': i+=1
        i+=1
    return i+1
# split body into members at depth 0
i=start; depth=0; paren=0; members=[]; cur=start
body_end=None
while i<len(s):
    c=s[i]
    if s.startswith('//',i): i=s.index('\n',i); continue
    if s.startswith('/*',i): i=s.index('*/',i)+2; continue
    if c in '"\'': i=skip_str(s,i); continue
    if c=='(': paren+=1
    elif c==')': paren-=1
    elif c=='{': depth+=1
    elif c=='}':
        if depth==0 and paren==0: body_end=i; break
        depth-=1
        if depth==0 and paren==0: members.append((cur,i+1)); cur=i+1
    elif c==';' and depth==0 and paren==0: members.append((cur,i+1)); cur=i+1
    i+=1
out=[s[:start]]
kept=0
for a,b in members:
    txt=s[a:b]
    head=re.sub(r'/\*.*?\*/','',txt,flags=re.S)
    head=re.sub(r'//[^\n]*','',head)
    head=re.sub(r'@\w+(\([^)]*\))?','',head).strip()
    sig=head.split('{')[0].split('=')[0]
    nm=None
    tm=re.search(r'\b(class|interface|enum|record)\s+(\w+)',sig)
    if tm: nm=tm.group(2)
    else:
        mm=re.search(r'(\w+)\s*\(',sig)
        if mm: nm=mm.group(1)
        else:
            fm=re.search(r'(\w+)\s*;?\s*$',sig.strip().rstrip(';'))
            nm=fm.group(1) if fm else None
    if (nm not in keep) if drop else (nm==cls or not head or head.startswith('static {') or head=='static' or head.startswith('{') or nm in keep):
        out.append(txt); kept+=1
out.append('\n'+s[body_end:])
open(f,'w').write(''.join(out))
print(f.split('/')[-1],'kept',kept,'of',len(members))
