#!/usr/bin/env python3
"""1.20.1 vertex chains (vertex().color().uv().overlayCoords().uv2().normal().endVertex()) -> 26.2's setters, on the
statements that end with endVertex(). Usage: codemod5.py DIR..."""
import re, sys, os
ARG = r'((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+)'
def chain(st):
    st = re.sub(r'\.endVertex\(\)', '', st)
    st = re.sub(r'\.vertex\(', '.addVertex(', st)
    st = re.sub(r'\.color\(', '.setColor(', st)
    st = re.sub(r'\.uv\(', '.setUv(', st)
    st = re.sub(r'\.overlayCoords\(' + ARG + r',\s*' + ARG + r'\)', r'.setUv1(\1, \2)', st)
    st = re.sub(r'\.overlayCoords\(', '.setOverlay(', st)
    st = re.sub(r'\.uv2\(' + ARG + r',\s*' + ARG + r'\)', r'.setUv2(\1, \2)', st)
    st = re.sub(r'\.uv2\(', '.setLight(', st)
    # normal(Matrix3f, x, y, z): transform here (26.2 transforms normals by a Pose)
    st = re.sub(r'\.normal\(' + ARG + r',\s*' + ARG + r',\s*' + ARG + r',\s*' + ARG + r'\)',
                lambda m: '.setNormal(com.wildminds.liveengine.compat.client.Normals.x(%s, %s, %s, %s), com.wildminds.liveengine.compat.client.Normals.y(%s, %s, %s, %s), com.wildminds.liveengine.compat.client.Normals.z(%s, %s, %s, %s))' % ((m.group(1), m.group(2), m.group(3), m.group(4)) * 3), st)
    st = re.sub(r'\.normal\(', '.setNormal(', st)
    return st
def rewrite(s):
    return re.sub(r'[^;{}]*\.endVertex\(\)[^;]*;', lambda m: chain(m.group(0)), s)
for root in sys.argv[1:]:
    for dp, dn, fn in os.walk(root):
        if '/render/gpu' in dp: continue
        for f in fn:
            if f.endswith('.java'):
                p = os.path.join(dp, f); o = open(p).read(); s = rewrite(o)
                if s != o: open(p, 'w').write(s)
