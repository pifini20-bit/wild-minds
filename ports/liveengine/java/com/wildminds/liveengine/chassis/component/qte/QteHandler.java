package com.wildminds.liveengine.chassis.component.qte;

import com.wildminds.liveengine.qte.QteOutcome;

@FunctionalInterface
public interface QteHandler {
   void accept(QteOutcome var1, float var2);
}
