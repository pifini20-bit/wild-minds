package pifini20bit.dominanceambitionbookofdragons.compat;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import com.wildminds.liveengine.platform.Logs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import org.slf4j.Logger;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;

public final class JourneyMapIcons {
   private static final Logger LOGGER = Logs.get();
   private static final Map<String, String> NAMES = Map.of(
      "nightfury", "night_fury", "monstrousnightmare", "monstrous_nightmare", "deadlynadder", "deadly_nadder"
   );
   private static final Map<EntityType<?>, ResourceLocation> ICONS = new ConcurrentHashMap<>();
   private static Method wrapped;
   private static Method reference;
   private static Method setIcon;

   private JourneyMapIcons() {
   }

   public static void init() {
      Object event;
      Method subscribe;
      try {
         Class<?> registry = Class.forName("journeymap.api.v2.common.event.ClientEventRegistry");
         event = registry.getField("ENTITY_RADAR_UPDATE_EVENT").get(null);
         subscribe = Class.forName("journeymap.api.v2.common.event.impl.Event").getMethod("subscribe", String.class, Consumer.class);
         wrapped = Class.forName("journeymap.api.v2.client.event.EntityRadarUpdateEvent").getMethod("getWrappedEntity");
         Class<?> entity = Class.forName("journeymap.api.v2.client.entity.WrappedEntity");
         reference = entity.getMethod("getEntityRef");
         setIcon = entity.getMethod("setEntityIconLocation", ResourceLocation.class);
      } catch (ClassNotFoundException var5) {
         return;
      } catch (LinkageError | RuntimeException | ReflectiveOperationException var6) {
         LOGGER.warn("[JourneyMap] the radar API is not as expected; dragons keep JourneyMap's own icons: {}", var6.toString());
         return;
      }

      try {
         Consumer<Object> onRadar = JourneyMapIcons::onRadar;
         subscribe.invoke(event, "dominanceambitionbookofdragons", onRadar);
         LOGGER.debug("[JourneyMap] dragons take the book's icons on the radar");
      } catch (RuntimeException | ReflectiveOperationException var4) {
         LOGGER.warn("[JourneyMap] the radar did not take the dragons' icons: {}", var4.toString());
      }
   }

   private static void onRadar(Object radarEvent) {
      try {
         Object entity = wrapped.invoke(radarEvent);
         if (!((entity == null ? null : ((WeakReference)reference.invoke(entity)).get()) instanceof DragonBase dragon)) {
            return;
         }

         setIcon.invoke(entity, ICONS.computeIfAbsent(dragon.getType(), JourneyMapIcons::icon));
      } catch (RuntimeException | ReflectiveOperationException var4) {
      }
   }

   private static ResourceLocation icon(EntityType<?> type) {
      String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
      return ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/" + NAMES.getOrDefault(id, id) + ".png");
   }
}
