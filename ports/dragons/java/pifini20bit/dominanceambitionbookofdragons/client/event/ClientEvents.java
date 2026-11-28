package pifini20bit.dominanceambitionbookofdragons.client.event;

import java.util.List;
import com.wildminds.liveengine.compat.StackData;
import com.wildminds.liveengine.platform.client.ClientServices.ItemColorSink;
import com.wildminds.liveengine.platform.client.ClientServices.ItemHandSink;
import com.wildminds.liveengine.platform.client.ClientServices.ItemPropertySink;
import com.wildminds.liveengine.platform.client.ClientServices.KeySink;
import com.wildminds.liveengine.platform.client.ClientServices.MenuScreenSink;
import com.wildminds.liveengine.platform.client.ClientServices.ParticleSink;
import com.wildminds.liveengine.platform.client.ClientServices.RendererSink;
import com.wildminds.liveengine.qte.QteType;
import com.wildminds.liveengine.qte.client.QteOverlay;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import pifini20bit.dominanceambitionbookofdragons.client.KeyBindings;
import pifini20bit.dominanceambitionbookofdragons.client.gui.hud.BookStrip;
import pifini20bit.dominanceambitionbookofdragons.client.gui.hud.PinnedHud;
import pifini20bit.dominanceambitionbookofdragons.client.gui.hud.RiderHud;
import pifini20bit.dominanceambitionbookofdragons.client.gui.qte.BreakFreeQteSkin;
import pifini20bit.dominanceambitionbookofdragons.client.gui.qte.BuckingQteSkin;
import pifini20bit.dominanceambitionbookofdragons.client.particle.JacketFlameParticle;
import pifini20bit.dominanceambitionbookofdragons.client.render.misc.HooliganDrifterRenderer;
import pifini20bit.dominanceambitionbookofdragons.compat.JourneyMapIcons;
import pifini20bit.dominanceambitionbookofdragons.entity.ModEntities;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.toy.PlushEntity;
import pifini20bit.dominanceambitionbookofdragons.inventory.DragonInventoryScreen;
import pifini20bit.dominanceambitionbookofdragons.inventory.ModMenuTypes;
import pifini20bit.dominanceambitionbookofdragons.item.ModItems;
import pifini20bit.dominanceambitionbookofdragons.item.custom.DragonWhistleItem;
import pifini20bit.dominanceambitionbookofdragons.item.custom.PaintballItem;
import pifini20bit.dominanceambitionbookofdragons.item.custom.RattlestaffItem;
import pifini20bit.dominanceambitionbookofdragons.particle.ModParticles;

public class ClientEvents {
   public static class ClientModBusEvents {
      public static void clientInit() {
         com.wildminds.liveengine.platform.event.ClientEvents.KEY_MAPPINGS.register(ClientEvents.ClientModBusEvents::onRegisterKeys);
         com.wildminds.liveengine.platform.event.ClientEvents.MENU_SCREENS.register(ClientEvents.ClientModBusEvents::onRegisterMenuScreens);
         com.wildminds.liveengine.platform.event.ClientEvents.ITEM_PROPERTIES.register(ClientEvents.ClientModBusEvents::onRegisterItemProperties);
         com.wildminds.liveengine.platform.event.ClientEvents.ITEM_HANDS.register(ClientEvents.ClientModBusEvents::onRegisterItemHands);
         com.wildminds.liveengine.platform.event.ClientEvents.PARTICLE_PROVIDERS.register(ClientEvents.ClientModBusEvents::registerParticleFactories);
         com.wildminds.liveengine.platform.event.ClientEvents.ENTITY_RENDERERS.register(ClientEvents.ClientModBusEvents::registerRenderers);
         com.wildminds.liveengine.platform.event.ClientEvents.ITEM_COLORS.register(ClientEvents.ClientModBusEvents::registerItemColors);
         BookStrip.clientInit();
         RiderHud.clientInit();
         PinnedHud.clientInit();
         QteOverlay.skin(QteType.TAME_CIRCLE, new BuckingQteSkin());
         QteOverlay.skin(QteType.ARROW_SEQUENCE, new BreakFreeQteSkin());
         com.wildminds.liveengine.platform.event.ClientEvents.CLIENT_SETUP.register(JourneyMapIcons::init);
      }

      public static void onRegisterKeys(KeySink event) {
         KeyBindings.register(event);
      }

      public static void onRegisterMenuScreens(MenuScreenSink event) {
         event.register((MenuType)ModMenuTypes.DRAGON_INVENTORY_MENU.get(), DragonInventoryScreen::new);
      }

      public static void onRegisterItemProperties(ItemPropertySink event) {
         event.register(
            (Item)ModItems.DRAGON_WHISTLE.get(),
            ResourceLocation.fromNamespaceAndPath("minecraft", "tooting"),
            (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F
         );
         event.register(
            (Item)ModItems.BOOK_OF_DRAGONS.get(),
            ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "httyd_variant"),
            (stack, level, entity, seed) -> StackData.hasName(stack) && stack.getHoverName().getString().equals("How to Train your Dragon") ? 1.0F : 0.0F
         );

         for (Item plush : List.of((Item)ModItems.FURY_PLUSH.get(), (Item)ModItems.TERROR_PLUSH.get(), (Item)ModItems.NIGHTMARE_PLUSH.get())) {
            event.register(plush, ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "dye"), (stack, level, entity, seed) -> {
               DyeColor dye = PlushEntity.colorOf(stack);
               return dye == null ? 0.0F : (dye.getId() + 1) / 16.0F;
            });
         }
      }

      public static void onRegisterItemHands(ItemHandSink event) {
         event.register((Item)ModItems.RATTLE_STAFF.get(), new RattlestaffItem.Hand());
      }

      public static void registerParticleFactories(ParticleSink event) {
         event.registerSpriteSet((ParticleType)ModParticles.NIGHTMARE_JACKET_FLAME.get(), JacketFlameParticle.Provider::new);
      }

      public static void registerRenderers(RendererSink event) {
         event.registerEntityRenderer((EntityType)ModEntities.HOOLIGAN_DRIFTER.get(), HooliganDrifterRenderer::new);
      }

      public static void registerItemColors(ItemColorSink event) {
         event.register(
            (stack, tintIndex) -> tintIndex == 1 && stack.getItem() instanceof DragonWhistleItem ? StackData.dyeTint(stack, 10511680) : -1,
            new ItemLike[]{(ItemLike)ModItems.DRAGON_WHISTLE.get()}
         );
         event.register((stack, tintIndex) -> {
            DyeColor dye = PlushEntity.colorOf(stack);
            return tintIndex == 1 && dye != null && dye != DyeColor.WHITE ? 0xFF000000 | dye.getFireworkColor() : -1;
         }, new ItemLike[]{(ItemLike)ModItems.SHEEP_PLUSH.get()});
         event.register(
            (stack, tintIndex) -> tintIndex == 1 ? 0xFF000000 | PaintballItem.rgb(stack) : -1,
            new ItemLike[]{(ItemLike)ModItems.PAINTBALL.get(), (ItemLike)ModItems.GLOW_PAINTBALL.get()}
         );
      }
   }
}
