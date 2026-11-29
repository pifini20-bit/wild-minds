#!/usr/bin/env python3
"""Fifth batch (items, GUI state, misc) of 1.20.1 -> 26.2 rewrites, for Dragons. Usage: codemod7.py DIR..."""
import re, sys, os
ARG = r'((?:[^(),]|\((?:[^()]|\([^()]*\))*\))+)'
def rewrite(s):
    # item use: InteractionResultHolder is gone, the result carries the item
    s = re.sub(r'InteractionResultHolder<ItemStack>', 'InteractionResult', s)
    s = re.sub(r'InteractionResultHolder\.(?:success|sidedSuccess)\(' + ARG + r'(?:,\s*' + ARG + r')?\)', 'InteractionResult.SUCCESS', s)
    s = re.sub(r'InteractionResultHolder\.consume\(' + ARG + r'\)', 'InteractionResult.CONSUME', s)
    s = re.sub(r'InteractionResultHolder\.pass\(' + ARG + r'\)', 'InteractionResult.PASS', s)
    s = re.sub(r'InteractionResultHolder\.fail\(' + ARG + r'\)', 'InteractionResult.FAIL', s)
    s = s.replace('import net.minecraft.world.InteractionResultHolder;\n', '')
    s = re.sub(r'InteractionResult\.sidedSuccess\(' + ARG + r'\)', 'InteractionResult.SUCCESS', s)
    # GUI: blending is the GUI pipeline's own now; shader colour has no immediate-mode counterpart
    s = re.sub(r'\n\s*RenderSystem\.(enableBlend|disableBlend|defaultBlendFunc|enableDepthTest|disableDepthTest|depthMask|setShaderColor|setShader|setShaderTexture|applyModelViewMatrix|enableCull|disableCull|blendFunc|blendFuncSeparate|lineWidth)\([^;]*\);', '', s)
    s = s.replace('.noCollission()', '.noCollision()')
    s = re.sub(r'(?<![\w.])Screen\.has(Shift|Control|Alt)Down\(\)', r'net.minecraft.client.Minecraft.getInstance().has\1Down()', s)
    s = re.sub(r'(?<![\w.])has(Shift|Control|Alt)Down\(\)', r'net.minecraft.client.Minecraft.getInstance().has\1Down()', s)
    s = re.sub(r'\bMinecraft\.ON_OSX\b', '(net.minecraft.util.Util.getPlatform() == net.minecraft.util.Util.OS.OSX)', s)
    s = re.sub(r'(?<![\w.])ON_OSX\b', '(net.minecraft.util.Util.getPlatform() == net.minecraft.util.Util.OS.OSX)', s)
    # appendHoverText(stack, level, list, flag) -> (stack, context, display, adder, flag)
    s = re.sub(r'public void appendHoverText\(([\w.@ ]*ItemStack) (\w+), ([\w.@ ]*(?:Level|TooltipContext)) (\w+), ([\w.@ ]*List<Component>) (\w+), ([\w.@ ]*TooltipFlag) (\w+)\) \{',
               r'public void appendHoverText(\1 \2, net.minecraft.world.item.Item.TooltipContext \4, net.minecraft.world.item.component.TooltipDisplay display$, java.util.function.Consumer<Component> adder$, \7 \8) {\n      List<Component> \6 = new java.util.ArrayList<>();\n      try {\n         this.appendHoverText$(\2, \6, \8);\n      } finally {\n         \6.forEach(adder$);\n      }\n   }\n\n   private void appendHoverText$(\1 \2, \5 \6, \7 \8) {', s)
    s = re.sub(r'\n\s*super\.appendHoverText\(\w+, \w+, \w+, \w+\);', '', s)
    s = re.sub(r'\b(this|entity|mob|body|player|dragon|owner)\.getServer\(\)', r'\1.level().getServer()', s)
    s = re.sub(r'\b(\w+)\.moveTo\(', lambda m: m.group(0) if m.group(1) in ('nav', 'navigation', 'getNavigation()') else m.group(1) + '.snapTo(', s)
    s = re.sub(r'\.displayClientMessage\(([^;]+), true\);', r'.sendOverlayMessage(\1);', s)
    s = re.sub(r'\.displayClientMessage\(([^;]+), false\);', r'.sendSystemMessage(\1);', s)
    return s
for root in sys.argv[1:]:
    for dp, dn, fn in os.walk(root):
        if '/platform/forge' in dp or '/render/gpu' in dp: continue
        for f in fn:
            if f.endswith('.java'):
                p = os.path.join(dp, f); o = open(p).read(); s = rewrite(o)
                if s != o: open(p, 'w').write(s)
