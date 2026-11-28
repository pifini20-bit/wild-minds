package com.wildminds.liveengine.qte.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.wildminds.liveengine.qte.QteRenderState;

@FunctionalInterface
public interface QteSkin {
   void render(GuiGraphicsExtractor var1, QteRenderState var2, int var3, int var4);
}
