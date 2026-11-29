#!/usr/bin/env python3
"""List entries and widgets in 26.2's GUI: entry.render(g, index, top, left, width, height, mx, my, hovered, pt) ->
extractContent(g, mx, my, hovered, pt) with the old bounds from the entry; widget.render(...) -> extractRenderState(...);
sliders' 1.20.1 onClick/onDrag. Usage: codemod9.py DIR..."""
import re, sys, os
def rewrite(s):
    s = re.sub(r'public void render\(\s*GuiGraphicsExtractor (\w+), int (\w+), int (\w+), int (\w+), int (\w+), int (\w+), int (\w+), int (\w+), boolean (\w+), float (\w+)\s*\) \{',
               r'public void extractContent(GuiGraphicsExtractor \1, int \7, int \8, boolean \9, float \10) {\n         int \2 = 0;\n         int \3 = this.getContentY();\n         int \4 = this.getContentX();\n         int \5 = this.getContentWidth();\n         int \6 = this.getContentHeight();', s)
    s = re.sub(r'\b(widget|this\.widget|button|b|w|child|field)\.render\((\w+), (\w+), (\w+), (\w+)\)', r'\1.extractRenderState(\2, \3, \4, \5)', s)
    s = re.sub(r'public void onClick\(double (\w+), double (\w+)\) \{', r'public void onClick(net.minecraft.client.input.MouseButtonEvent event$, boolean doubleClick$) {\n      double \1 = event$.x();\n      double \2 = event$.y();', s)
    s = re.sub(r'protected void onDrag\(double (\w+), double (\w+), double (\w+), double (\w+)\) \{', r'protected void onDrag(net.minecraft.client.input.MouseButtonEvent event$, double \3, double \4) {\n      double \1 = event$.x();\n      double \2 = event$.y();', s)
    s = re.sub(r'\bI18n\.exists\(', 'net.minecraft.locale.Language.getInstance().has(', s)
    return s
for root in sys.argv[1:]:
    for dp, dn, fn in os.walk(root):
        if '/platform/forge' in dp or '/render/gpu' in dp: continue
        for f in fn:
            if f.endswith('.java'):
                p = os.path.join(dp, f); o = open(p).read(); s = rewrite(o)
                if s != o: open(p, 'w').write(s)
