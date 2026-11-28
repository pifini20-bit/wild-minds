package com.wildminds.liveengine.chassis.component.ranged;

import com.wildminds.liveengine.chassis.component.IFaunaComponent;

public interface IPrimaryAttackHandler extends IFaunaComponent {
   boolean isAttacking();

   void handlePlayerAttack(boolean var1);

   boolean canAttack();
}
