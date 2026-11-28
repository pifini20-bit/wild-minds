#!/usr/bin/env python3
"""1.20.1 entities save into a CompoundTag; 26.2's into a ValueOutput. Each engine/Dragons entity keeps its tag code,
renamed saveTag/loadTag; the classes whose parent is vanilla (ROOTS) store that tag under "LiveEngine" in 26.2's
ValueOutput and read it back. Usage: save_bridge.py DIR...   (safe to run again)"""
import re, sys, os
ROOTS = {'FaunaBase', 'AttackProjectileEntity', 'PlushEntity', 'FaunaPartEntity'}
SIG = re.compile(r'(public|protected)\s+void\s+(add|read)AdditionalSaveData\(((?:@[\w.]+\s+)*)CompoundTag\s+(\w+)\)')
BRIDGE = '''
   @Override
   protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
      super.addAdditionalSaveData(output);
      CompoundTag tag = new CompoundTag();
      this.saveTag(tag);
      output.store("LiveEngine", CompoundTag.CODEC, tag);
   }

   @Override
   protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
      super.readAdditionalSaveData(input);
      this.loadTag(input.read("LiveEngine", CompoundTag.CODEC).orElseGet(CompoundTag::new));
   }
}
'''
for root in sys.argv[1:]:
    for dp, dn, fn in os.walk(root):
        for f in fn:
            if not f.endswith('.java'): continue
            p = os.path.join(dp, f); s = open(p).read(); o = s
            if not SIG.search(s): continue
            s = SIG.sub(lambda m: 'public void ' + ('saveTag' if m.group(2) == 'add' else 'loadTag') + '(CompoundTag ' + m.group(4) + ')', s)
            s = re.sub(r'super\.addAdditionalSaveData\((\w+)\);', r'super.saveTag(\1);', s)
            s = re.sub(r'super\.readAdditionalSaveData\((\w+)\);', r'super.loadTag(\1);', s)
            name = f[:-5]
            if name in ROOTS and 'LiveEngine", CompoundTag.CODEC' not in s:
                s = re.sub(r'\n\s*super\.(saveTag|loadTag)\(\w+\);', '', s)
                s = s.rstrip()
                assert s.endswith('}')
                s = s[:-1].rstrip() + '\n' + BRIDGE
            if s != o: open(p, 'w').write(s); print('bridged' if name in ROOTS else 'renamed', p)
