package pifini20bit.dominanceambitionbookofdragons.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.client.KeyContext;
import com.wildminds.liveengine.platform.client.ClientServices.KeySink;
import com.wildminds.liveengine.ride.client.RideKeys;
import com.wildminds.liveengine.ride.client.RideKeys.Bound;
import net.minecraft.client.KeyMapping;

public final class KeyBindings {
   public static final String KEY_CATEGORY = "key.category.dominanceambitionbookofdragons";
   public static final KeyMapping OPEN_DRAGON_INVENTORY_KEY = key("open_inventory", 71);
   public static final KeyMapping DRAGON_SECONDARY_ABILITY_KEY = key("secondary_ability", 67);
   public static final KeyMapping DRAGON_DEBUG_TOGGLE_KEY = key("debug_toggle", 293);
   public static final KeyMapping DRAGON_SPRINT_KEY = key("dragon_sprint", 341);
   public static final KeyMapping DRAGON_PRIMARY_ABILITY_KEY = mouse("primary_ability", 0);
   public static final KeyMapping DRAGON_FREE_CAMERA_KEY = mouse("free_camera", 1);
   public static final KeyMapping DRAGON_DISMOUNT_KEY = key("dismount", 82);
   public static final KeyMapping DRAGON_GRAB_KEY = key("grab", 88);
   public static final KeyMapping TARGET_LOCK_KEY = key("target_lock", 90);
   public static final KeyMapping ROOST_LINES_KEY = key("roost_lines", 295);

   private KeyBindings() {
   }

   private static KeyMapping key(String name, int code) {
      return Services.client()
         .key("key.dominanceambitionbookofdragons." + name, KeyContext.IN_GAME, Type.KEYSYM, code, "key.category.dominanceambitionbookofdragons");
   }

   private static KeyMapping mouse(String name, int button) {
      return Services.client()
         .key("key.dominanceambitionbookofdragons." + name, KeyContext.IN_GAME, Type.MOUSE, button, "key.category.dominanceambitionbookofdragons");
   }

   public static void register(KeySink event) {
      event.register(OPEN_DRAGON_INVENTORY_KEY);
      event.register(DRAGON_SECONDARY_ABILITY_KEY);
      event.register(DRAGON_SPRINT_KEY);
      event.register(DRAGON_PRIMARY_ABILITY_KEY);
      event.register(DRAGON_FREE_CAMERA_KEY);
      event.register(DRAGON_DISMOUNT_KEY);
      event.register(DRAGON_GRAB_KEY);
      event.register(TARGET_LOCK_KEY);
      if (!Services.platform().isProduction()) {
         event.register(DRAGON_DEBUG_TOGGLE_KEY);
         event.register(ROOST_LINES_KEY);
      }

      RideKeys.bind(
         "dominanceambitionbookofdragons",
         new Bound(
            DRAGON_SPRINT_KEY,
            DRAGON_PRIMARY_ABILITY_KEY,
            DRAGON_SECONDARY_ABILITY_KEY,
            DRAGON_FREE_CAMERA_KEY,
            DRAGON_DISMOUNT_KEY,
            DRAGON_DEBUG_TOGGLE_KEY,
            DRAGON_GRAB_KEY
         )
      );
   }
}
