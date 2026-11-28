import re,sys,os
m=dict(l.split() for l in open(sys.argv[1]))
pat=re.compile(r'\b[mf]_\d+_\b'); miss=set(); n=0
for root in sys.argv[2:]:
  for dp,_,fs in os.walk(root):
    for f in fs:
      if not f.endswith(('.java','.json','.cfg')): continue
      p=os.path.join(dp,f); s=open(p,encoding='utf-8').read()
      def r(x):
        k=x.group(0)
        if k in m: return m[k]
        miss.add(k); return k
      t=pat.sub(r,s)
      t=t.replace('net.magister.liberanimalium','pifini20bit.dragonslibrary').replace('net/magister/liberanimalium','pifini20bit/dragonslibrary')
      if t!=s: open(p,'w',encoding='utf-8').write(t); n+=1
print(n,'files changed; unmapped:',len(miss),sorted(miss)[:20])
