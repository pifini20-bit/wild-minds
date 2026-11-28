package pifini20bit.dominanceambitionbookofdragons.entity.component;

import javax.annotation.Nullable;
import com.wildminds.liveengine.chassis.component.IFaunaComponent;
import net.minecraft.world.entity.player.Player;

public interface Washable extends IFaunaComponent {
   boolean wash(@Nullable Player var1);
}
