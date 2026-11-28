import re,sys
moj=open(sys.argv[1]).read().splitlines(); tsrg=open(sys.argv[2]).read().splitlines()
cls={}  # mojname->obf
cur=None; members={}  # obf class -> list
prim={'void':'V','int':'I','long':'J','float':'F','double':'D','boolean':'Z','byte':'B','char':'C','short':'S'}
for l in moj:
    if l.startswith('#'): continue
    if not l.startswith(' '):
        a,b=l.rstrip(':').split(' -> '); cls[a]=b; cur=b; members[cur]=[]
    else:
        members[cur].append(l.strip())
def desc(t):
    d=''
    while t.endswith('[]'): d+='['; t=t[:-2]
    if t in prim: return d+prim[t]
    return d+'L'+cls.get(t,t).replace('.','/')+';'
srg={}
for c,ms in members.items():
    for m in ms:
        lhs,obf=m.split(' -> ')
        lhs=re.sub(r'^\d+:\d+:','',lhs)
        typ,rest=lhs.split(' ',1)
        if '(' in rest:
            name,args=rest[:-1].split('(')
            ad=''.join(desc(x) for x in args.split(',') if x)
            key=(c,obf,'('+ad+')'+desc(typ))
        else:
            name=rest; key=(c,obf,None)
        srg.setdefault('k',{})[key]=name
K=srg['k']; out={}
cur=None
for l in tsrg[1:]:
    if not l.startswith('\t'):
        p=l.split(); cur=p[0].replace('/','.') ; continue
    if l.startswith('\t\t'): continue
    p=l.split()
    if len(p)==4: obf,d,s,_=p; name=K.get((cur,obf,d))
    elif len(p)==3: obf,s,_=p; name=K.get((cur,obf,None))
    else: continue
    if (s.startswith('m_') or s.startswith('f_')) and name: out[s]=name
for k,v in sorted(out.items()): print(k,v)
