package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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
   private static final Identifier HOSTILE = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/icon_mob_hostile.png"
   );
   private static final Identifier PEACEFUL = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/icon_mob_peaceful.png"
   );
   private static final Identifier GENERIC = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/icon_mob_generic.png"
   );
   private static final int MOB_SIZE = 16;
   private static final Map<String, ItemStack> ITEMS = new HashMap<>();

   private CreatureIcon() {
   }

   public static void draw(GuiGraphicsExtractor graphics, String kind, int x, int y, int size) {
      DragonType dragon = dragon(kind);
      if (dragon != null) {
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DragonListSpread.head(dragon), x, y, (float) (0.0F), (float) (0.0F), size, size, 64, 64, 64, 64);
      } else {
         ItemStack stack = "minecraft:player".equals(kind) ? PLAYER_HEAD : item(kind);
         if (stack.isEmpty()) {
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, mob(kind), x, y, (float) (0.0F), (float) (0.0F), size, size, 16, 16, 16, 16);
         } else {
            graphics.pose().pushMatrix();
            graphics.pose().translate((float) (x), (float) (y));
            graphics.pose().scale((float) (size / 16.0F), (float) (size / 16.0F));
            graphics.item(stack, 0, 0);
            graphics.pose().popMatrix();
         }
      }
   }

   private static Identifier mob(String kind) {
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
      Identifier key = kind != null && !kind.isEmpty() ? Identifier.tryParse(kind) : null;
      return key != null && BuiltInRegistries.ENTITY_TYPE.containsKey(key) ? (EntityType)BuiltInRegistries.ENTITY_TYPE.getValue(key) : null;
   }

   private static ItemStack item(String kind) {
      return ITEMS.computeIfAbsent(kind, k -> {
         EntityType<?> type = type(k);
         if (type != null && type.getCategory() == MobCategory.MISC) {
            Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            return BuiltInRegistries.ITEM.containsKey(key) ? new ItemStack((ItemLike)BuiltInRegistries.ITEM.getValue(key)) : ItemStack.EMPTY;
         } else {
            return ItemStack.EMPTY;
         }
      });
   }
}
