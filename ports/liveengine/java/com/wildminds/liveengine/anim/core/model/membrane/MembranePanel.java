package com.wildminds.liveengine.anim.core.model.membrane;

public record MembranePanel(
   String[] corner,
   float[][] uvTop,
   float[][] uvBottom,
   float[] localDorsal,
   float restRatio,
   String[] foldRef,
   boolean tip,
   String dorsalAnchor,
   int creasePeak,
   float uStart,
   float uEnd
) {
}
