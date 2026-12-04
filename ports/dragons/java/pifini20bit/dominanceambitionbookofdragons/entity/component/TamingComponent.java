package pifini20bit.dominanceambitionbookofdragons.entity.component;

import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.CommandComponent;
import com.wildminds.liveengine.chassis.component.IFaunaComponent;
import com.wildminds.liveengine.chassis.component.command.Modifier;
import com.wildminds.liveengine.chassis.component.command.Stance;
import net.minecraft.nbt.CompoundTag;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;

public class TamingComponent implements IFaunaComponent {
   protected FaunaBase dragon;

   public void onAttach(FaunaBase host) {
      this.dragon = host;
   }

   private DragonBase body() {
      return (DragonBase)this.dragon;
   }

   public void serverTick() {
      if (this.body().isAwaitingTamingRitual() && !this.body().isTamingRitualCompleted()) {
         this.failTamingRitual();
      }
   }

   public void save(CompoundTag tag) {
      tag.putBoolean("AwaitingTamingRitual", this.body().isAwaitingTamingRitual());
      tag.putInt("TamingRitualTimer", this.body().getTamingRitualTimer());
      tag.putBoolean("TamingRitualCompleted", this.body().isTamingRitualCompleted());
   }

   public void load(CompoundTag tag) {
      if (tag.contains("TamingRitualCompleted")) {
         this.body().setAwaitingTamingRitual(tag.getBooleanOr("AwaitingTamingRitual", false));
         this.body().setTamingRitualTimer(tag.getIntOr("TamingRitualTimer", 0));
         this.body().setTamingRitualCompleted(tag.getBooleanOr("TamingRitualCompleted", false));
      }
   }

   public void failTamingRitual() {
      this.body().setAwaitingTamingRitual(false);
      this.body().setTamingRitualTimer(0);
      this.dragon.setOwnerReference(null);
      ((CommandComponent)this.dragon.componentRegistry.get(CommandComponent.class)).setCommandForced(Stance.FREE, Modifier.GROUND);
   }
}
