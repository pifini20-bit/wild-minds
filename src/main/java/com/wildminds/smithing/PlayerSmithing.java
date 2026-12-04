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
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
      HELMET(5, 0), CHESTPLATE(8, 0), LEGGINGS(7, 0), BOOTS(4, 0),
      GLAIVE(4, 2, "sword", Attributes.BLOCK_INTERACTION_RANGE, .75, "+0.75 block reach"),
      WARHAMMER(4, 2, "axe", Attributes.ATTACK_DAMAGE, 2.0, "+2 attack damage"),
      ARCANE_STAFF(3, 2, "hoe", Attributes.MOVEMENT_SPEED, .08, "+8% movement speed"),
      AEGIS(5, 0, "shield", Attributes.ARMOR, 3.0, "+3 armour");

      final int ingots;
      final int sticks;
      final String baseItem;
      final net.minecraft.core.Holder<Attribute> formAttribute;
      final double formPower;
      final String formGift;

      Pattern(int ingots, int sticks) {
         this(ingots, sticks, null, null, 0, "");
      }

      Pattern(int ingots, int sticks, String baseItem, net.minecraft.core.Holder<Attribute> formAttribute, double formPower, String formGift) {
         this.ingots = ingots;
         this.sticks = sticks;
         this.baseItem = baseItem;
         this.formAttribute = formAttribute;
         this.formPower = formPower;
         this.formGift = formGift;
      }

      String id() { return name().toLowerCase(Locale.ROOT); }
      String display() { return id().replace('_', ' '); }
      Item result(String material) {
         if (baseItem == null) {
            Item found = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(material + "_" + id()));
            if (found != Items.AIR) return found;
            return BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("iron_" + id()));
         }
         if (baseItem.equals("shield")) return Items.SHIELD;
         Item found = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(material + "_" + baseItem));
         return found == Items.AIR ? BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("iron_" + baseItem)) : found;
      }
      int blows() { return 3 + ingots / 2; }
      String cost() { return ingots + " material unit" + (ingots == 1 ? "" : "s") + (sticks == 0 ? "" : " and " + sticks + (sticks == 1 ? " stick" : " sticks")); }
      String cost(Material material) { return ingots + " " + material.unit + (ingots == 1 ? "" : "s") + (sticks == 0 ? "" : " and " + sticks + (sticks == 1 ? " stick" : " sticks")); }
   }

   private record Material(String itemId, String unit, String forgeName, net.minecraft.core.Holder<Attribute> attunement, double power, String gift) {}
   private static final Map<Item, Material> MATERIALS = Map.of(
      Items.IRON_INGOT, new Material("iron", "iron ingot", "Ember-forged iron", Attributes.ATTACK_DAMAGE, .5, "+0.5 attack damage"),
      Items.COPPER_INGOT, new Material("copper", "copper ingot", "Storm-bronze", Attributes.ATTACK_SPEED, .08, "+8% attack speed"),
      Items.GOLD_INGOT, new Material("golden", "gold ingot", "Sun-gilt gold", Attributes.LUCK, 1.0, "+1 luck"),
      Items.DIAMOND, new Material("diamond", "diamond", "Starglass", Attributes.MOVEMENT_SPEED, .06, "+6% movement speed"),
      Items.NETHERITE_INGOT, new Material("netherite", "netherite ingot", "Abyssal netherite", Attributes.KNOCKBACK_RESISTANCE, .15, "+15% knockback resistance"));
   private static final Map<Player, Pattern> SELECTED = new WeakHashMap<>();
   private static final int HEAT_TICKS = 240;
   private static final ResourceKey<Item> KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wildminds", "billet"));
   private static final ResourceKey<Item> HAMMER_KEY = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("wildminds", "smiths_hammer"));
   public static final Item HAMMER = Registry.register(BuiltInRegistries.ITEM, HAMMER_KEY, new Item(new Item.Properties().setId(HAMMER_KEY).durability(384)
      .component(DataComponents.LORE, new ItemLore(List.of(
         Component.literal("Use a smithing table to plan a form in the Wild Forge.").withStyle(ChatFormatting.GRAY),
         Component.literal("Heat the billet in a lit furnace; strike it while it glows bright.").withStyle(ChatFormatting.GRAY),
         Component.literal("At the anvil: billet in main hand, hammer in off hand, about a blow a second.").withStyle(ChatFormatting.GRAY),
         Component.literal("Quench in water while it still glows for the best temper.").withStyle(ChatFormatting.DARK_PURPLE))))));
   /** Ticks a billet glows bright (blows land clean, a quench tempers best); after that it dims until it is cold. */
   private static final int BRIGHT_TICKS = 160;
   public static final Item BILLET = Registry.register(BuiltInRegistries.ITEM, KEY, new Item(new Item.Properties().setId(KEY).stacksTo(1)) {
      @Override
      public void inventoryTick(ItemStack stack, ServerLevel level, net.minecraft.world.entity.Entity carrier, net.minecraft.world.entity.EquipmentSlot slot) {
         var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
         if (!data.contains("heated")) return;
         Identifier look = look(data, level.getGameTime());
         if (!look.equals(stack.get(DataComponents.ITEM_MODEL))) {
            boolean cooled = heat(data, level.getGameTime()) == 0;
            stack.set(DataComponents.ITEM_MODEL, look);
            if (cooled) save(stack, data, "Cold billet. Reheat at a lit furnace");
            else save(stack, data, "Dimming: strike or quench soon, or reheat");
         }
      }
   });

   private PlayerSmithing() {}

   public static void init() {
      UseBlockCallback.EVENT.register(PlayerSmithing::use);
      SmithingTableNet.init();
      net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents.modifyOutputEvent(net.minecraft.world.item.CreativeModeTabs.TOOLS_AND_UTILITIES)
         .register(out -> out.accept(HAMMER));
   }

   private static InteractionResult use(Player player, Level world, InteractionHand hand, BlockHitResult hit) {
      if (hand != InteractionHand.MAIN_HAND || !player.mayBuild() || player.isSpectator()) return InteractionResult.PASS;
      BlockPos pos = hit.getBlockPos();
      BlockState state = world.getBlockState(pos);
      if (state.is(Blocks.SMITHING_TABLE) && !player.isShiftKeyDown()) {
         if (player instanceof ServerPlayer smith && world instanceof ServerLevel level && level.mayInteract(smith, pos)) SmithingTableNet.open(smith, pos);
         return InteractionResult.SUCCESS;
      }
      if (!player.isShiftKeyDown()) return InteractionResult.PASS;
      ItemStack held = player.getMainHandItem();
      boolean table = state.is(Blocks.SMITHING_TABLE) && (held.is(HAMMER) || MATERIALS.containsKey(held.getItem()));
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

   static List<String> formNames() { return java.util.Arrays.stream(Pattern.values()).map(p -> title(p.display())).toList(); }
   static int selectedIndex(Player player) { return SELECTED.getOrDefault(player, Pattern.PICKAXE).ordinal(); }
   static void select(Player player, int index) { SELECTED.put(player, Pattern.values()[index]); }
   static String heldMaterialName(Player player) {
      Material material = MATERIALS.get(player.getMainHandItem().getItem());
      return material == null ? "No usable metal or gem held" : material.forgeName;
   }
   static List<String> previews(Player player) {
      Material material = MATERIALS.get(player.getMainHandItem().getItem());
      return java.util.Arrays.stream(Pattern.values()).map(pattern -> "Cost: " + (material == null ? pattern.cost() : pattern.cost(material))
         + " · " + (material == null ? "Choose an ingot or gem" : material.gift)
         + (pattern.formGift.isEmpty() ? "" : " · " + pattern.formGift)).toList();
   }
   static void beginFromTable(ServerLevel level, ServerPlayer smith, BlockPos pos) {
      ItemStack held = smith.getMainHandItem();
      if (!MATERIALS.containsKey(held.getItem())) {
         hint(smith, "Hold iron, copper, gold, diamond, or netherite to cut a billet.");
         return;
      }
      start(level, smith, pos, held);
   }

   private static void start(ServerLevel level, ServerPlayer smith, BlockPos pos, ItemStack held) {
      Pattern pattern = SELECTED.getOrDefault(smith, Pattern.PICKAXE);
      if (held.is(HAMMER)) {
         pattern = SELECTED.containsKey(smith) ? Pattern.values()[(pattern.ordinal() + 1) % Pattern.values().length] : Pattern.PICKAXE;
         SELECTED.put(smith, pattern);
         hint(smith, "Pattern: " + title(pattern.display()) + " (" + pattern.cost() + "). Offer a fitting metal or gem to begin.");
         return;
      }
      if (!smith.isCreative()) {
         var inventory = smith.getInventory();
         var crafting = smith.inventoryMenu.getCraftSlots();
         if (held.getCount() < pattern.ingots || inventory.clearOrCountMatchingItems(s -> s.is(Items.STICK), 0, crafting) < pattern.sticks) {
            var material = MATERIALS.get(held.getItem());
            hint(smith, "The " + pattern.id() + " pattern demands " + pattern.cost(material) + ". Keep the metal or gems together in one stack.");
            return;
         }
         if (pattern.sticks > 0) inventory.clearOrCountMatchingItems(s -> s.is(Items.STICK), pattern.sticks, crafting);
      }
      var data = new CompoundTag();
      Material material = MATERIALS.get(held.getItem());
      data.putString("metal", material.itemId);
      data.putString("pattern", pattern.id());
      var billet = new ItemStack(BILLET);
      data.putString("forgeName", material.forgeName);
      billet.set(DataComponents.ITEM_NAME, Component.literal(material.forgeName + " " + title(pattern.display()) + " billet"));
      billet.set(DataComponents.ITEM_MODEL, id("billet_" + material.itemId));
      save(billet, data, "Wake the forge-fire, then shape at an anvil");
      var remainder = held.copy();
      if (!smith.isCreative()) remainder.shrink(pattern.ingots);
      smith.setItemInHand(InteractionHand.MAIN_HAND, billet);
      if (!remainder.isEmpty()) smith.getInventory().placeItemBackInInventory(remainder);
      level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.8F, 1.0F);
      hint(smith, "The " + material.forgeName + " billet is cut. Wake it in a lit forge.");
   }

   private static void work(ServerLevel level, ServerPlayer smith, BlockPos pos, ItemStack billet, BlockState state, boolean furnace) {
      CompoundTag data = billet.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
      String metal = data.getStringOr("metal", "");
      Pattern pattern = null;
      for (Pattern candidate : Pattern.values()) {
         if (candidate.id().equals(data.getStringOr("pattern", ""))) pattern = candidate;
      }
      if (pattern == null || MATERIALS.values().stream().noneMatch(material -> material.itemId.equals(metal))) {
         hint(smith, "Cut a patterned billet at a smithing table first.");
         return;
      }
      long now = level.getGameTime();
      int blows = data.getIntOr("blows", 0);
      if (furnace) {
         if (!state.getValue(BlockStateProperties.LIT)) {
            hint(smith, "The forge is cold. Feed the furnace fuel and let its fire wake.");
            return;
         }
         data.putLong("heated", now);
         billet.set(DataComponents.ITEM_MODEL, look(data, now));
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
         boolean bright = heat(data, now) == 2;
         boolean inRhythm = blows == 0 || (interval >= 12 && interval <= 28);
         boolean clean = bright && inRhythm;
         if (clean) data.putInt("clean", data.getIntOr("clean", 0) + 1);
         hammer.hurtAndBreak(1, smith, InteractionHand.OFF_HAND);
         smith.swing(InteractionHand.OFF_HAND, true);
         data.putInt("blows", ++blows);
         data.putLong("struck", now);
         billet.set(DataComponents.ITEM_MODEL, look(data, now));
         String next = blows == pattern.blows() ? "Quench in a water cauldron" : "Aim for one blow per second";
         save(billet, data, blows + "/" + pattern.blows() + " blows. " + next);
         level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, clean ? 1.25F : 0.85F);
         level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, clean ? 10 : 3, 0.15, 0.05, 0.15, 0.12);
         String how = clean ? "Clean strike" : !bright ? "Heavy strike: the metal is dimming, reheat for clean blows"
            : interval < 12 ? "Rushed strike: let the anvil ring" : "Late strike: keep the rhythm";
         hint(smith, how + " (" + blows + "/" + pattern.blows() + "). " + next + ".");
         return;
      }
      if (blows != pattern.blows() || !state.is(Blocks.WATER_CAULDRON)) {
         hint(smith, blows != pattern.blows() ? "Finish shaping the billet on an anvil first." : "Fill the cauldron with water first.");
         return;
      }
      Item result = pattern.result(metal);
      ItemStack finished = new ItemStack(result);
      String forgeName = data.getStringOr("forgeName", metal);
      finished.set(DataComponents.ITEM_NAME, Component.literal(forgeName + " " + title(pattern.display())));
      Identifier mythicLook = mythic(pattern, metal);
      if (mythicLook != null) finished.set(DataComponents.ITEM_MODEL, mythicLook);
      int clean = data.getIntOr("clean", 0);
      int grade = clean == blows ? 2 : clean * 2 >= blows ? 1 : 0;
      boolean dim = heat(data, level.getGameTime()) == 1;
      if (dim) grade = Math.max(0, grade - 1);
      int bonus = grade == 2 ? 35 : grade == 1 ? 20 : 0;
      finished.set(DataComponents.MAX_DAMAGE, Math.round(finished.getMaxDamage() * (1.0F + bonus / 100.0F)));
      String finish = bonus == 35 ? "Master-tempered" : bonus == 20 ? "Well-tempered" : "Hand-forged";
      Material material = MATERIALS.values().stream().filter(candidate -> candidate.itemId.equals(metal)).findFirst().orElseThrow();
      var equippable = finished.get(DataComponents.EQUIPPABLE);
      var slot = pattern == Pattern.AEGIS ? EquipmentSlotGroup.HAND
         : equippable == null ? EquipmentSlotGroup.MAINHAND : EquipmentSlotGroup.bySlot(equippable.slot());
      var modifiers = finished.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
      var operation = material.attunement == Attributes.MOVEMENT_SPEED || material.attunement == Attributes.ATTACK_SPEED
         ? AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : AttributeModifier.Operation.ADD_VALUE;
      modifiers = modifiers.withModifierAdded(material.attunement,
         new AttributeModifier(Identifier.fromNamespaceAndPath("wildminds", "forge_gift_" + metal), material.power, operation), slot);
      if (pattern.formAttribute != null) {
         var formOperation = pattern.formAttribute == Attributes.MOVEMENT_SPEED
            ? AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : AttributeModifier.Operation.ADD_VALUE;
         modifiers = modifiers.withModifierAdded(pattern.formAttribute,
            new AttributeModifier(Identifier.fromNamespaceAndPath("wildminds", "forge_form_" + pattern.id()), pattern.formPower, formOperation), slot);
      }
      finished.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
      var lore = new java.util.ArrayList<Component>();
      lore.add(Component.literal(forgeName + " · " + finish + " by " + smith.getGameProfile().name()).withStyle(ChatFormatting.GOLD));
      lore.add(Component.literal("Attunement: " + material.gift).withStyle(ChatFormatting.DARK_PURPLE));
      if (!pattern.formGift.isEmpty()) lore.add(Component.literal("Form: " + pattern.formGift).withStyle(ChatFormatting.AQUA));
      finished.set(DataComponents.LORE, new ItemLore(lore));
      if (!smith.isCreative()) LayeredCauldronBlock.lowerFillLevel(state, level, pos);
      smith.setItemInHand(InteractionHand.MAIN_HAND, finished);
      level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 1.25F);
      level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 12, 0.1, 0.12, 0.1, 0.035);
      hint(smith, finish + " " + forgeName + " " + title(pattern.display()) + (bonus > 0 ? " (+" + bonus + "% durability)" : "")
         + (dim ? ". Quenched dimming: a grade lost." : "."));
   }

   private static String title(String words) {
      var result = new StringBuilder();
      for (String word : words.split(" ")) {
         if (result.length() > 0) result.append(' ');
         result.append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
      }
      return result.toString();
   }

   private static boolean hot(CompoundTag data, long now) {
      return heat(data, now) > 0;
   }

   /** The billet's heat: 2 bright, 1 dimming, 0 cold. */
   private static int heat(CompoundTag data, long now) {
      long age = now - data.getLongOr("heated", -HEAT_TICKS);
      return age < 0 || age >= HEAT_TICKS ? 0 : age < BRIGHT_TICKS ? 2 : 1;
   }

   private static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("wildminds", path);
   }

   /** How the billet looks: its metal when cold, glowing when hot, dimming as it cools; a hammered blank once shaped. */
   static Identifier look(CompoundTag data, long now) {
      Pattern pattern = pattern(data.getStringOr("pattern", ""));
      boolean shaped = pattern != null && data.getIntOr("blows", 0) >= pattern.blows();
      String metal = data.getStringOr("metal", "iron");
      return switch (heat(data, now)) {
         case 2 -> id(shaped ? "hot_shaped_billet" : "hot_billet");
         case 1 -> id(shaped ? "warm_shaped_billet" : "warm_billet");
         default -> id((shaped ? "shaped_billet_" : "billet_") + (MATERIALS.values().stream().anyMatch(m -> m.itemId.equals(metal)) ? metal : "iron"));
      };
   }

   private static @org.jspecify.annotations.Nullable Pattern pattern(String id) {
      for (Pattern candidate : Pattern.values()) {
         if (candidate.id().equals(id)) return candidate;
      }
      return null;
   }

   // ---- for the Wild Forge screen (the client draws from these; the server decides)

   /** A form as the planner shows it. */
   public record Form(String id, String name, int units, int sticks, int blows, String gift) {}

   public static List<Form> forms() {
      return java.util.Arrays.stream(Pattern.values()).map(p -> new Form(p.id(), title(p.display()), p.ingots, p.sticks, p.blows(), p.formGift)).toList();
   }

   /** Whether {@code item} can be cut into a billet. */
   public static boolean isMaterial(Item item) {
      return MATERIALS.containsKey(item);
   }

   /** Its forge name ("Starglass"), what it awakens ("+6% movement speed"), its unit and its metal; null if it cannot be forged. */
   public static @org.jspecify.annotations.Nullable String[] material(Item item) {
      Material m = MATERIALS.get(item);
      return m == null ? null : new String[] {m.forgeName, m.gift, m.unit, m.itemId};
   }

   /** A billet of {@code metal} as the planner draws it: cold, hot, or (for the last step) shaped. */
   public static ItemStack billetIcon(String metal, String stage) {
      ItemStack out = new ItemStack(BILLET);
      out.set(DataComponents.ITEM_MODEL, id(switch (stage) {
         case "hot" -> "hot_billet";
         case "shaped" -> "hot_shaped_billet";
         default -> "billet_" + (MATERIALS.values().stream().anyMatch(m -> m.itemId.equals(metal)) ? metal : "iron");
      }));
      return out;
   }

   /** What form {@code index} comes out as, forged of {@code material}: its item, its look and its name. */
   public static ItemStack preview(int index, Item material) {
      Pattern p = Pattern.values()[Math.floorMod(index, Pattern.values().length)];
      Material m = MATERIALS.getOrDefault(material, MATERIALS.get(Items.IRON_INGOT));
      ItemStack out = new ItemStack(p.result(m.itemId));
      Identifier look = mythic(p, m.itemId);
      if (look != null) out.set(DataComponents.ITEM_MODEL, look);
      out.set(DataComponents.ITEM_NAME, Component.literal(m.forgeName + " " + title(p.display())));
      return out;
   }

   /** The mythic forms' own look in each metal (the aegis: its own face in the inventory, a frame or on the ground; the
    * shield's model in the hand, so it blocks as a shield does). */
   private static @org.jspecify.annotations.Nullable Identifier mythic(Pattern p, String metal) {
      return switch (p) {
         case GLAIVE, WARHAMMER, ARCANE_STAFF, AEGIS -> id(p.id() + "_" + metal);
         default -> null;
      };
   }

   private static void save(ItemStack billet, CompoundTag data, String next) {
      billet.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
      billet.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(next).withStyle(ChatFormatting.GRAY))));
   }

   private static void hint(ServerPlayer smith, String text) {
      smith.sendOverlayMessage(Component.literal(text));
   }
}
