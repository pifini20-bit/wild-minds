#!/usr/bin/env python3
"""1.20.1 GUI (GuiGraphics, immediate mode) -> 26.2 (GuiGraphicsExtractor, retained mode), and the 26.2 input events.
Run after tools/port/codemod.py (which renames GuiGraphics). Usage: codemod6.py DIR..."""
import re, sys, os
ARG = r'((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+)'
GT = 'net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED'

def gui(s):
    s = re.sub(r'\.drawString\(', '.text(', s)
    s = re.sub(r'\.drawCenteredString\(', '.centeredText(', s)
    s = re.sub(r'\.drawWordWrap\(', '.textWithWordWrap(', s)
    s = re.sub(r'\.renderItem\(', '.item(', s)
    s = re.sub(r'\.renderFakeItem\(', '.fakeItem(', s)
    s = re.sub(r'\.renderItemDecorations\(', '.itemDecorations(', s)
    s = re.sub(r'(\b\w+)\.renderTooltip\(', r'\1.setTooltipForNextFrame(', s)
    s = re.sub(r'(\b\w+)\.renderComponentTooltip\(', r'\1.setComponentTooltipForNextFrame(', s)
    s = s.replace('.pose().pushPose()', '.pose().pushMatrix()').replace('.pose().popPose()', '.pose().popMatrix()')
    s = re.sub(r'\.pose\(\)\.translate\(' + ARG + r',\s*' + ARG + r',\s*' + ARG + r'\)', r'.pose().translate((float) (\1), (float) (\2))', s)
    s = re.sub(r'\.pose\(\)\.scale\(' + ARG + r',\s*' + ARG + r',\s*' + ARG + r'\)', r'.pose().scale((float) (\1), (float) (\2))', s)
    s = re.sub(r'\.pose\(\)\.mulPose\(Axis\.ZP\.rotationDegrees\(' + ARG + r'\)\)', r'.pose().rotate((float) Math.toRadians(\1))', s)
    # blit(texture, x, y, u, v, w, h) (256x256) / (... texW, texH) / (x, y, w, h, u, v, uw, vh, texW, texH)
    def blit(m):
        args = split_args(m.group(1))
        if not args or args[0].strip().startswith(('RenderPipelines', 'net.minecraft.client.renderer.RenderPipelines')): return m.group(0)
        if len(args) == 7: a = args + ['256', '256']
        elif len(args) == 9: a = args
        elif len(args) == 11:
            t, x, y, w, h, u, v, uw, vh, tw, th = args; a = [t, x, y, u, v, w, h, uw, vh, tw, th]
        else: return m.group(0)
        a[3] = '(float) (' + a[3].strip() + ')'; a[4] = '(float) (' + a[4].strip() + ')'
        return '.blit(' + GT + ', ' + ', '.join(x.strip() for x in a) + ')'
    s = re.sub(r'\.blit\(((?:[^()]|\((?:[^()]|\([^()]*\))*\))*)\)', blit, s)
    s = re.sub(r'\.blitSprite\((?!net\.minecraft\.client\.renderer\.RenderPipelines|RenderPipelines)', '.blitSprite(' + GT + ', ', s)
    return s

def split_args(a):
    out, depth, cur = [], 0, ''
    for ch in a:
        if ch == ',' and depth == 0: out.append(cur); cur = ''; continue
        if ch in '(<[': depth += 1
        if ch in ')>]': depth -= 1
        cur += ch
    if cur.strip(): out.append(cur)
    return out

def events(s):
    # screens and widgets extract instead of rendering
    s = re.sub(r'public void render\(GuiGraphicsExtractor (\w+), int (\w+), int (\w+), float (\w+)\)', r'public void extractRenderState(GuiGraphicsExtractor \1, int \2, int \3, float \4)', s)
    s = re.sub(r'(public|protected) void renderWidget\(GuiGraphicsExtractor', r'\1 void extractWidgetRenderState(GuiGraphicsExtractor', s)
    s = re.sub(r'public void renderBackground\(GuiGraphicsExtractor (\w+), int (\w+), int (\w+), float (\w+)\)', r'public void extractBackground(GuiGraphicsExtractor \1, int \2, int \3, float \4)', s)
    s = re.sub(r'super\.render\((\w+), (\w+), (\w+), (\w+)\);', r'super.extractRenderState(\1, \2, \3, \4);', s)
    s = re.sub(r'super\.renderWidget\(', 'super.extractWidgetRenderState(', s)
    s = re.sub(r'(this\.|\b)renderBackground\((\w+), (\w+), (\w+), (\w+)\);', r'\1extractBackground(\2, \3, \4, \5);', s)
    def mouse(kind):
        nonlocal s
        pat = r'public boolean mouse%s\(double (\w+), double (\w+), int (\w+)\) \{' % kind
        def rep(m):
            return ('public boolean mouse%s(net.minecraft.client.input.MouseButtonEvent event$%s) {\n      double %s = event$.x();\n      double %s = event$.y();\n      int %s = event$.button();'
                    % (kind, ', boolean doubleClick$' if kind == 'Clicked' else '', m.group(1), m.group(2), m.group(3)))
        s = re.sub(pat, rep, s)
        s = re.sub(r'super\.mouse%s\(\w+, \w+, \w+\)' % kind, 'super.mouse%s(event$%s)' % (kind, ', doubleClick$' if kind == 'Clicked' else ''), s)
    mouse('Clicked'); mouse('Released')
    s = re.sub(r'public boolean mouseDragged\(double (\w+), double (\w+), int (\w+), double (\w+), double (\w+)\) \{',
               r'public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event$, double \4, double \5) {\n      double \1 = event$.x();\n      double \2 = event$.y();\n      int \3 = event$.button();', s)
    s = re.sub(r'super\.mouseDragged\(\w+, \w+, \w+, (\w+), (\w+)\)', r'super.mouseDragged(event$, \1, \2)', s)
    s = re.sub(r'public boolean mouseScrolled\(double (\w+), double (\w+), double (\w+)\) \{', r'public boolean mouseScrolled(double \1, double \2, double scrollX$, double \3) {', s)
    s = re.sub(r'super\.mouseScrolled\((\w+), (\w+), (\w+)\)', r'super.mouseScrolled(\1, \2, 0.0, \3)', s)
    s = re.sub(r'public boolean keyPressed\(int (\w+), int (\w+), int (\w+)\) \{',
               r'public boolean keyPressed(net.minecraft.client.input.KeyEvent event$) {\n      int \1 = event$.key();\n      int \2 = event$.scancode();\n      int \3 = event$.modifiers();', s)
    s = re.sub(r'super\.keyPressed\(\w+, \w+, \w+\)', 'super.keyPressed(event$)', s)
    s = re.sub(r'public boolean keyReleased\(int (\w+), int (\w+), int (\w+)\) \{',
               r'public boolean keyReleased(net.minecraft.client.input.KeyEvent event$) {\n      int \1 = event$.key();\n      int \2 = event$.scancode();\n      int \3 = event$.modifiers();', s)
    s = re.sub(r'super\.keyReleased\(\w+, \w+, \w+\)', 'super.keyReleased(event$)', s)
    s = re.sub(r'public boolean charTyped\(char (\w+), int (\w+)\) \{',
               r'public boolean charTyped(net.minecraft.client.input.CharacterEvent event$) {\n      char \1 = (char) event$.codepoint();\n      int \2 = 0;', s)
    s = re.sub(r'super\.charTyped\(\w+, \w+\)', 'super.charTyped(event$)', s)
    return s

for root in sys.argv[1:]:
    for dp, dn, fn in os.walk(root):
        if '/render/gpu' in dp: continue
        for f in fn:
            if f.endswith('.java'):
                p = os.path.join(dp, f); o = open(p).read()
                if 'GuiGraphicsExtractor' not in o and 'Screen' not in o and 'AbstractWidget' not in o: continue
                s = events(gui(o))
                if s != o: open(p, 'w').write(s)
