package com.wildminds.smithing;

import java.util.List;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.Registry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

/** Permanent equipment inscriptions and server-side engraving station sessions. */
public final class RuneEngraving {
   private RuneEngraving() {}
   private static final Map<ServerPlayer, Session> SESSIONS = new WeakHashMap<>();
   public static final DataComponentType<List<Integer>> MARKS =
      Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("rune_chain"),
         DataComponentType.<List<Integer>>builder()
            .persistent(Codec.intRange(0, 99).listOf(2, 6)).build());

   public static boolean weapon(ItemStack stack) {
      return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.BOW_ENCHANTABLE) || stack.is(ItemTags.CROSSBOW_ENCHANTABLE)
         || stack.is(ItemTags.MELEE_WEAPON_ENCHANTABLE)
         || stack.is(Items.TRIDENT) || stack.is(Items.MACE) || stack.is(ItemTags.SPEARS);
   }
   public static int limit(ItemStack stack) { return weapon(stack) ? 5 : 6; }
   public static boolean eligible(ItemStack stack) {
      return stack.getMaxDamage() > 0 && stack.getMaxStackSize() == 1;
   }

   public static List<Integer> marks(ItemStack stack) {
      var marks = stack.get(MARKS);
      if (marks != null) return marks;
      var model = stack.get(DataComponents.ITEM_MODEL);
      var item = BuiltInRegistries.ITEM.getKey(stack.getItem());
      String prefix = "engraved/" + item.getPath() + "/";
      if (!stack.is(ItemTags.SWORDS) || model == null || !model.getNamespace().equals("wildminds") || !model.getPath().startsWith(prefix)) return List.of();
      return switch (model.getPath().substring(prefix.length())) {
         case "gale" -> List.of(0, 20);
         case "slipstream" -> List.of(0, 21);
         case "cleave" -> List.of(10, 20);
         case "bulwark" -> List.of(10, 21);
         default -> List.of();
      };
   }

   public static void preview(ItemStack stack, int first, int second) {
      var chain = new ArrayList<>(marks(stack));
      if (!chain.isEmpty() && !stack.has(MARKS)) stack.set(DataComponents.ITEM_MODEL, BuiltInRegistries.ITEM.getKey(stack.getItem()));
      if (chain.isEmpty()) chain.add(first);
      chain.add(second);
      stack.set(MARKS, List.copyOf(chain));
   }

   private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("wildminds", path); }

   public record Open(long token) implements CustomPacketPayload {
      public static final Type<Open> TYPE = new Type<>(id("engrave_open"));
      static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of((b,p) -> b.writeLong(p.token), b -> new Open(b.readLong()));
      @Override public Type<Open> type() { return TYPE; }
   }

   public record Cut(long token, int first, int second) implements CustomPacketPayload {
      public static final Type<Cut> TYPE = new Type<>(id("engrave_cut"));
      static final StreamCodec<RegistryFriendlyByteBuf, Cut> CODEC = StreamCodec.of((b,p) -> {
         b.writeLong(p.token);
         b.writeVarInt(p.first);
         b.writeVarInt(p.second);
      }, b -> new Cut(b.readLong(), b.readVarInt(), b.readVarInt()));
      @Override public Type<Cut> type() { return TYPE; }
   }

   private record Session(long token, int slot, ItemStack original, ServerLevel level, BlockPos pos) {}

   public static void init() {
      EngravingAnvil.init();
      PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(Cut.TYPE, Cut.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(Cut.TYPE, (packet, ctx) -> finish(ctx.player(), packet));
      UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
         var pos = hit.getBlockPos();
         if (hand != InteractionHand.MAIN_HAND || !level.getBlockState(pos).is(EngravingAnvil.BLOCK) || player.isSpectator()) return InteractionResult.PASS;
         if (player instanceof ServerPlayer smith && level.mayInteract(smith, pos)) {
            var item = smith.getMainHandItem();
            if (!eligible(item) || !smith.getOffhandItem().is(Items.AMETHYST_SHARD)) {
               smith.sendOverlayMessage(Component.literal("Hold equipment in your main hand and amethyst in your off hand."));
            } else if (marks(item).size() >= limit(item)) {
               smith.sendOverlayMessage(Component.literal("All rune slots are filled."));
            } else if (smith.mayBuild() && ServerPlayNetworking.canSend(smith, Open.TYPE)) {
               ServerPlayNetworking.send(smith, new Open(begin(smith, pos)));
            }
         }
         return InteractionResult.SUCCESS;
      });
   }

   static long begin(ServerPlayer smith, BlockPos pos) {
      long token = smith.getRandom().nextLong();
      SESSIONS.put(smith, new Session(token, smith.getInventory().getSelectedSlot(), smith.getMainHandItem().copy(), smith.level(), pos.immutable()));
      return token;
   }

   static void finish(ServerPlayer smith, Cut cut) {
      Session session = SESSIONS.get(smith);
      if (session == null || cut.token != session.token) return;
      SESSIONS.remove(smith);
      ItemStack gear = smith.getMainHandItem();
      if (smith.level() != session.level || !smith.isAlive() || !smith.mayBuild() || smith.isSpectator()
         || !smith.isWithinBlockInteractionRange(session.pos, 0) || !smith.level().mayInteract(smith, session.pos)
         || !smith.level().getBlockState(session.pos).is(EngravingAnvil.BLOCK)
         || !eligible(gear) || !smith.getOffhandItem().is(Items.AMETHYST_SHARD) || session.slot != smith.getInventory().getSelectedSlot()
         || !ItemStack.isSameItemSameComponents(gear, session.original)) return;
      var old = marks(gear);
      if (!Rune.valid(cut.first) || !Rune.valid(cut.second) || cut.first == cut.second || old.contains(cut.second)
         || old.size() >= limit(gear) || (!old.isEmpty() && cut.first != old.getLast())) return;
      var first = Rune.ALL.get(cut.first);
      var second = Rune.ALL.get(cut.second);
      int link = Math.max(0, old.size() - 1);
      preview(gear, cut.first, cut.second);
      var equipped = gear.get(DataComponents.EQUIPPABLE);
      var slot = equipped != null ? EquipmentSlotGroup.bySlot(equipped.slot()) : gear.is(Items.SHIELD) ? EquipmentSlotGroup.HAND : EquipmentSlotGroup.MAINHAND;
      var modifiers = gear.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
      for (var rune : List.of(first, second)) {
         boolean lead = rune == first;
         var art = rune.art(lead);
         var modifier = new AttributeModifier(id("etch_" + slot.getSerializedName() + "_" + link + (lead ? "_lead" : "_tail")),
            rune.power(lead, link), art.operation());
         modifiers = modifiers.withModifierAdded(art.attribute, modifier, slot);
      }
      gear.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers);
      var lines = new ArrayList<>(gear.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
      lines.add(Component.empty().append(first.glyph()).append(" ").append(second.glyph()).append("  " + first.name() + " + " + second.name()));
      gear.set(DataComponents.LORE, new ItemLore(lines));
      if (!smith.isCreative()) smith.getOffhandItem().shrink(1);
      smith.inventoryMenu.broadcastChanges();
      var pos = session.pos;
      smith.level().playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9F, 1.1F);
      smith.level().sendParticles(ParticleTypes.ENCHANT, pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,12,.2,.15,.2,.2);
      smith.sendOverlayMessage(Component.literal(first.name() + " + " + second.name() + " engraved"));
   }
}
