package com.wildminds.liveengine.ride.client;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.entity.Entity;
import com.wildminds.liveengine.body.SpeciesAssets;

public final class RideKeys {
   public static final RideKeys.Bound NONE = new RideKeys.Bound(null, null, null, null, null, null);
   private static final Map<String, RideKeys.Bound> HOSTS = Collections.synchronizedMap(new LinkedHashMap<>());

   private RideKeys() {
   }

   @Nullable
   public static String moveKeyName(int dir) {
      Options options = Minecraft.getInstance().options;
      KeyMapping[] keys = new KeyMapping[]{options.keyLeft, options.keyRight, options.keyUp, options.keyDown};
      return dir >= 0 && dir < keys.length ? keys[dir].getTranslatedKeyMessage().getString() : null;
   }

   public static void bind(String namespace, RideKeys.Bound keys) {
      HOSTS.put(namespace, keys);
   }

   public static String hostOf(Entity mount) {
      return mount == null ? null : SpeciesAssets.hostOf(mount);
   }

   public static RideKeys.Bound of(Entity mount) {
      String host = hostOf(mount);
      RideKeys.Bound keys = host == null ? null : HOSTS.get(host);
      return keys == null ? NONE : keys;
   }

   public static Collection<RideKeys.Bound> all() {
      synchronized (HOSTS) {
         return List.copyOf(HOSTS.values());
      }
   }

   public static boolean down(KeyMapping key) {
      return key != null && key.isDown();
   }

   public static boolean clicked(KeyMapping key) {
      return key != null && key.consumeClick();
   }

   public static boolean onMouse(KeyMapping key, int button) {
      return key != null && key.matchesMouse(new net.minecraft.client.input.MouseButtonEvent(0.0, 0.0, new net.minecraft.client.input.MouseButtonInfo(button, 0)));
   }

   public record Bound(
      KeyMapping sprint,
      KeyMapping primaryAbility,
      KeyMapping secondaryAbility,
      KeyMapping freeCamera,
      KeyMapping dismount,
      KeyMapping flightHud,
      KeyMapping grab,
      KeyMapping fins
   ) {
      public Bound(
         KeyMapping sprint,
         KeyMapping primaryAbility,
         KeyMapping secondaryAbility,
         KeyMapping freeCamera,
         KeyMapping dismount,
         KeyMapping flightHud,
         KeyMapping grab
      ) {
         this(sprint, primaryAbility, secondaryAbility, freeCamera, dismount, flightHud, grab, null);
      }

      public Bound(KeyMapping sprint, KeyMapping primaryAbility, KeyMapping secondaryAbility, KeyMapping freeCamera, KeyMapping dismount, KeyMapping flightHud) {
         this(sprint, primaryAbility, secondaryAbility, freeCamera, dismount, flightHud, null, null);
      }

      void drain() {
         for (KeyMapping key : new KeyMapping[]{this.sprint, this.primaryAbility, this.secondaryAbility, this.freeCamera, this.dismount, this.grab, this.fins}) {
            while (RideKeys.clicked(key)) {
            }
         }
      }
   }
}
