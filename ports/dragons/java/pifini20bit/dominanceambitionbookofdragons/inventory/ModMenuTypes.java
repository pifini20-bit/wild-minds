package pifini20bit.dominanceambitionbookofdragons.inventory;

import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.RegEntry;
import com.wildminds.liveengine.platform.registry.Registrar;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;

public class ModMenuTypes {
   public static final Registrar<MenuType<?>> MENU_TYPES = Services.registries().create(Registries.MENU, "dominanceambitionbookofdragons");
   public static final RegEntry<MenuType<DragonInventoryMenu>> DRAGON_INVENTORY_MENU = MENU_TYPES.register(
      "dragon_inventory", () -> Services.menus().type(DragonInventoryMenu::new)
   );

   public static void register() {
   }
}
