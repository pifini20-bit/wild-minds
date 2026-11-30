package com.wildminds.smithing;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/** A billet carries the pattern, heat and hammer marks with it between stations. */
public final class PlayerSmithing {
   private enum Pattern {
      PICKAXE(3, 2), AXE(3, 2), SHOVEL(1, 2), HOE(2, 2), SWORD(2, 1),
      HELMET(5, 0), CHESTPLATE(8, 0), LEGGINGS(7, 0), BOOTS(4, 0);

      final int ingots;
      final int sticks;

      Pattern(int ingots, int sticks) {
         this.ingots = ingots;
         this.sticks = sticks;
      }

      String id() { return name().toLowerCase(Locale.ROOT); }
      int blows() { return 3 + ingots / 2; }
      String cost() { return ingots + " ingot" + (ingots == 1 ? "" : "s") + (sticks == 0 ? "" : " and " + sticks + (sticks == 1 ? " stick" : " sticks")); }
   }

   private static final Map<Item, String> METALS = Map.of(Items.IRON_INGOT, "iron", Items.COPPER_INGOT, "copper", Items.GOLD_INGOT, "golden");
   private static final Map<Player, Pattern> SELECTED = new WeakHashMap<>();
   private static final int HEAT_TICKS = 240;
   private static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wildminds", "billet"));
   private static final ResourceKey<Item> HAMMER_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wildminds", "smiths_hammer"));
   public static final Item HAMMER = Registry.register(BuiltInRegistries.ITEM, HAMMER_KEY, new Item(new Item.Properties().setId(HAMMER_KEY).durability(384)
      .component(DataComponents.LORE, new ItemLore(List.of(
         Component.literal("Crouch-use a smithing table to choose a pattern.").withStyle(ChatFormatting.GRAY),
         Component.literal("At the anvil: billet in main hand, hammer in off hand.").withStyle(ChatFormatting.GRAY))))));
   private static final Identifier HOT_MODEL = Identifier.fromNamespaceAndPath("wildminds", "hot_billet");
   public static final Item BILLET = Registry.register(BuiltInRegistries.ITEM, KEY, new Item(new Item.Properties().setId(KEY).stacksTo(1)) {
      @Override
      public void inventoryTick(ItemStack stack, ServerLevel level, net.minecraft.world.entity.Entity carrier, net.minecraft.world.entity.EquipmentSlot slot) {
         if (!HOT_MODEL.equals(stack.get(DataComponents.ITEM_MODEL))) return;
         var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
         if (!hot(data, level.getGameTime())) {
            stack.set(DataComponents.ITEM_MODEL, KEY.identifier());
            save(stack, data, "Cold billet. Reheat at a lit furnace");
         }
      }
   });

   private PlayerSmithing() {}

   public static void init() {
      UseBlockCallback.EVENT.register(PlayerSmithing::use);
      net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.modifyOutputEvent(net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES)
         .register(out -> out.accept(HAMMER));
   }

   private static InteractionResult use(Player player, Level world, InteractionHand hand, BlockHitResult hit) {
      if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.mayBuild() || player.isSpectator()) return InteractionResult.PASS;
      BlockPos pos = hit.getBlockPos();
      ItemStack held = player.getMainHandItem();
      BlockState state = world.getBlockState(pos);
      boolean table = state.is(Blocks.SMITHING_TABLE) && (held.is(HAMMER) || METALS.containsKey(held.getItem()));
      boolean furnace = state.is(Blocks.FURNACE) || state.is(Blocks.BLAST_FURNACE);
      if (!table && !(held.is(BILLET) && (furnace || state.is(BlockTags.ANVIL) || state.is(Blocks.CAULDRON) || state.is(Blocks.WATER_CAULDRON)))) {
         return InteractionResult.PASS;
      }
      if (world instanceof ServerLevel level && player instanceof ServerPlayer smith && level.mayInteract(smith, pos)) {
         if (table) start(level, smith, pos, held);
         else work(level, smith, pos, held, state, furnace);
      }
      return InteractionResult.SUCCESS;
   }

   private static void start(ServerLevel level, ServerPlayer smith, BlockPos pos, ItemStack held) {
      Pattern pattern = SELECTED.getOrDefault(smith, Pattern.PICKAXE);
      if (held.is(HAMMER)) {
         pattern = SELECTED.containsKey(smith) ? Pattern.values()[(pattern.ordinal() + 1) % Pattern.values().length] : Pattern.PICKAXE;
         SELECTED.put(smith, pattern);
         hint(smith, "Pattern: " + pattern.id() + " (" + pattern.cost() + "). Use an ingot to start.");
         return;
      }
      if (!smith.isCreative()) {
         var inventory = smith.getInventory();
         var crafting = smith.inventoryMenu.getCraftSlots();
         if (held.getCount() < pattern.ingots || inventory.clearOrCountMatchingItems(s -> s.is(Items.STICK), 0, crafting) < pattern.sticks) {
            hint(smith, "A " + pattern.id() + " needs " + pattern.cost() + ". Hold the ingots in one stack.");
            return;
         }
         if (pattern.sticks > 0) inventory.clearOrCountMatchingItems(s -> s.is(Items.STICK), pattern.sticks, crafting);
      }
      var data = new CompoundTag();
      data.putString("metal", METALS.get(held.getItem()));
      data.putString("pattern", pattern.id());
      var billet = new ItemStack(BILLET);
      billet.set(DataComponents.ITEM_NAME, Component.literal(METALS.get(held.getItem()) + " " + pattern.id() + " billet"));
      save(billet, data, "Heat at a lit furnace or blast furnace");
      var remainder = held.copy();
      if (!smith.isCreative()) remainder.shrink(pattern.ingots);
      smith.setItemInHand(InteractionHand.MAIN_HAND, billet);
      if (!remainder.isEmpty()) smith.getInventory().placeItemBackInInventory(remainder);
      level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
      hint(smith, "Billet cut. Crouch-use a lit furnace to heat it.");
   }

   private static void work(ServerLevel level, ServerPlayer smith, BlockPos pos, ItemStack billet, BlockState state, boolean furnace) {
      CompoundTag data = billet.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
      String metal = data.getStringOr("metal", "");
      Pattern pattern = null;
      for (Pattern candidate : Pattern.values()) {
         if (candidate.id().equals(data.getStringOr("pattern", ""))) pattern = candidate;
      }
      if (pattern == null || !METALS.containsValue(metal)) {
         hint(smith, "Cut a patterned billet at a smithing table first.");
         return;
      }
      long now = level.getGameTime();
      int blows = data.getIntOr("blows", 0);
      if (furnace) {
         if (!state.getValue(BlockStateProperties.LIT)) {
            hint(smith, "The furnace is cold. Light it by smelting something.");
            return;
         }
         data.putLong("heated", now);
         billet.set(DataComponents.ITEM_MODEL, HOT_MODEL);
         save(billet, data, blows == pattern.blows() ? "Quench in a water cauldron" : "Use an anvil with a hammer in your off hand");
         level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 8, 0.16, 0.05, 0.16, 0.015);
         level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.6F, 1.3F);
         hint(smith, blows == pattern.blows() ? "Hot again. Quench it in a water cauldron." : "Orange heat. Strike on the anvil before it cools.");
         return;
      }
      if (!hot(data, now)) {
         hint(smith, "Too cold. Reheat the billet at a lit furnace. Your hammer marks remain.");
         return;
      }
      if (state.is(BlockTags.ANVIL)) {
         if (blows >= pattern.blows()) {
            hint(smith, "The shape is set. Quench it in a water cauldron.");
            return;
         }
         var hammer = smith.getOffhandItem();
         if (!hammer.is(HAMMER)) {
            hint(smith, "Hold a smith's hammer in your off hand to strike.");
            return;
         }
         long interval = now - data.getLongOr("struck", now - 20);
         if (interval < 8) {
            hint(smith, "Let the anvil ring before the next blow.");
            return;
         }
         boolean clean = blows == 0 || (interval >= 12 && interval <= 28);
         if (clean) data.putInt("clean", data.getIntOr("clean", 0) + 1);
         hammer.hurtAndBreak(1, smith, InteractionHand.OFF_HAND);
         smith.swing(InteractionHand.OFF_HAND, true);
         data.putInt("blows", ++blows);
         data.putLong("struck", now);
         String next = blows == pattern.blows() ? "Quench in a water cauldron" : "Aim for one blow per second";
         save(billet, data, blows + "/" + pattern.blows() + " blows. " + next);
         level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, clean ? 1.25F : 0.85F);
         level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, clean ? 10 : 3, 0.15, 0.05, 0.15, 0.12);
         hint(smith, (clean ? "Clean strike" : "Heavy strike") + " (" + blows + "/" + pattern.blows() + "). " + next + ".");
         return;
      }
      if (blows != pattern.blows() || !state.is(Blocks.WATER_CAULDRON)) {
         hint(smith, blows != pattern.blows() ? "Finish shaping the billet on an anvil first." : "Fill the cauldron with water first.");
         return;
      }
      Item result = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(metal + "_" + pattern.id()));
      ItemStack finished = new ItemStack(result);
      int clean = data.getIntOr("clean", 0);
      int bonus = clean == blows ? 35 : clean * 2 >= blows ? 20 : 0;
      finished.set(DataComponents.MAX_DAMAGE, Math.round(finished.getMaxDamage() * (1.0F + bonus / 100.0F)));
      String finish = bonus == 35 ? "Master-tempered" : bonus == 20 ? "Well-tempered" : "Hand-forged";
      finished.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(finish + " by " + smith.getGameProfile().name()).withStyle(ChatFormatting.GOLD))));
      if (!smith.isCreative()) LayeredCauldronBlock.lowerFillLevel(state, level, pos);
      smith.setItemInHand(InteractionHand.MAIN_HAND, finished);
      level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 1.25F);
      level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 12, 0.1, 0.12, 0.1, 0.035);
      hint(smith, finish + " " + pattern.id() + (bonus > 0 ? " (+" + bonus + "% durability)." : "."));
   }

   private static boolean hot(CompoundTag data, long now) {
      long age = now - data.getLongOr("heated", -HEAT_TICKS);
      return age >= 0 && age < HEAT_TICKS;
   }

   private static void save(ItemStack billet, CompoundTag data, String next) {
      billet.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
      billet.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(next).withStyle(ChatFormatting.GRAY))));
   }

   private static void hint(ServerPlayer smith, String text) {
      smith.sendOverlayMessage(Component.literal(text));
   }
}
