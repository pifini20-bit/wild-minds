#!/bin/bash
# compile with -Pdragons=$1 (engine|all), write the log to $2, print counts
cd "$(dirname "$0")/../../.." && export JAVA_HOME=/usr/lib/jvm/java-25-openjdk-amd64 PATH=/usr/lib/jvm/java-25-openjdk-amd64/bin:$PATH
timeout 1200 ./gradlew compileJava -Pdragons=$1 --console=plain -q > "$2" 2>&1
# each error is printed twice (javac's output, then the failure summary): count the first copy only
python3 - "$2" <<'PY'
import re,sys,collections
L=open(sys.argv[1]).read().split('\n'); seen=set(); msgs=collections.Counter(); files=collections.Counter()
for i,l in enumerate(L):
    m=re.match(r'\s*(/\S+\.java):(\d+): error: (.*)',l)
    if not m or (m.group(1),m.group(2),m.group(3)) in seen: continue
    seen.add((m.group(1),m.group(2),m.group(3)))
    msg=m.group(3)
    if msg=='cannot find symbol':
        for j in range(i+1,min(i+5,len(L))):
            if 'symbol:' in L[j]: msg='cfs '+L[j].split('symbol:')[1].strip(); break
    msgs[msg]+=1
    files[re.sub(r'.*/java/','',m.group(1)).rsplit('/',1)[0]]+=1
print('errors',len(seen))
for k,v in msgs.most_common(45): print(v,k[:150])
print('--- by package'); [print(v,k) for k,v in files.most_common(25)]
PY
