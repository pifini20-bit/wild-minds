package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.DragonListSpread;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public final class CreatureIcon {
   private static final String PLAYER = "minecraft:player";
   private static final ItemStack PLAYER_HEAD = new ItemStack(Items.PLAYER_HEAD);
   private static final ResourceLocation HOSTILE = ResourceLocation.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/icon_mob_hostile.png"
   );
   private static final ResourceLocation PEACEFUL = ResourceLocation.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/icon_mob_peaceful.png"
   );
   private static final ResourceLocation GENERIC = ResourceLocation.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/icon_mob_generic.png"
   );
   private static final int MOB_SIZE = 16;
   private static final Map<String, ItemStack> ITEMS = new HashMap<>();

   private CreatureIcon() {
   }

   public static void draw(GuiGraphics graphics, String kind, int x, int y, int size) {
      DragonType dragon = dragon(kind);
      if (dragon != null) {
         graphics.blit(DragonListSpread.head(dragon), x, y, size, size, 0.0F, 0.0F, 64, 64, 64, 64);
      } else {
         ItemStack stack = "minecraft:player".equals(kind) ? PLAYER_HEAD : item(kind);
         if (stack.isEmpty()) {
            graphics.blit(mob(kind), x, y, size, size, 0.0F, 0.0F, 16, 16, 16, 16);
         } else {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0.0F);
            graphics.pose().scale(size / 16.0F, size / 16.0F, 1.0F);
            graphics.renderItem(stack, 0, 0);
            graphics.pose().popPose();
         }
      }
   }

   private static ResourceLocation mob(String kind) {
      EntityType<?> type = type(kind);
      if (type == null) {
         return GENERIC;
      } else {
         return switch (type.getCategory()) {
            case MONSTER -> HOSTILE;
            case CREATURE, AMBIENT, AXOLOTLS, UNDERGROUND_WATER_CREATURE, WATER_CREATURE, WATER_AMBIENT -> PEACEFUL;
            default -> GENERIC;
         };
      }
   }

   @Nullable
   public static Component name(String kind) {
      EntityType<?> type = type(kind);
      return type == null ? null : Component.translatable(type.getDescriptionId());
   }

   @Nullable
   public static DragonType dragon(String kind) {
      EntityType<?> type = type(kind);
      if (type == null) {
         return null;
      } else {
         for (DragonType dragon : DragonType.values()) {
            if (dragon.getEntityType() == type) {
               return dragon;
            }
         }

         return null;
      }
   }

   @Nullable
   private static EntityType<?> type(String kind) {
      ResourceLocation key = kind != null && !kind.isEmpty() ? ResourceLocation.tryParse(kind) : null;
      return key != null && BuiltInRegistries.ENTITY_TYPE.containsKey(key) ? (EntityType)BuiltInRegistries.ENTITY_TYPE.get(key) : null;
   }

   private static ItemStack item(String kind) {
      return ITEMS.computeIfAbsent(kind, k -> {
         EntityType<?> type = type(k);
         if (type != null && type.getCategory() == MobCategory.MISC) {
            ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            return BuiltInRegistries.ITEM.containsKey(key) ? new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(key)) : ItemStack.EMPTY;
         } else {
            return ItemStack.EMPTY;
         }
      });
   }
}
