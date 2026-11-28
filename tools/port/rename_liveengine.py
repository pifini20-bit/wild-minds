import os,sys
roots=sys.argv[1:]; n=0
for root in roots:
  for dp,_,fs in os.walk(root):
    for f in fs:
      if not f.endswith(('.java','.json','.cfg','.toml','.mcmeta','.vsh','.fsh','.glsl','.txt','.properties')): continue
      p=os.path.join(dp,f)
      try: s=open(p,encoding='utf-8').read()
      except UnicodeDecodeError: continue
      t=s.replace('pifini20bit.dragonslibrary','com.wildminds.liveengine').replace('pifini20bit/dragonslibrary','com/wildminds/liveengine').replace('dragonslibrary','liveengine').replace('DragonsLibrary','LiveEngine')
      if t!=s: open(p,'w',encoding='utf-8').write(t); n+=1
print(n)
