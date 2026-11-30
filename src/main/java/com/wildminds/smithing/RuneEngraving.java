package com.wildminds.smithing;

import java.util.List;
import com.wildminds.job.Quality;
import java.util.function.IntSupplier;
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

   public static final int LIMIT = 5;

   /** The opening pair always takes. Each occupied link makes the next cut harder. */
   public static int successPercent(Quality grade, int occupied) {
      if (occupied >= LIMIT) return 0;
      return 100 - Math.max(0, occupied - 1) * (25 - 3 * grade.ordinal());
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

   public record Open(long token, BlockPos pos) implements CustomPacketPayload {
      public static final Type<Open> TYPE = new Type<>(id("engrave_open"));
      static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of((b,p) -> { b.writeLong(p.token); b.writeBlockPos(p.pos); }, b -> new Open(b.readLong(),b.readBlockPos()));
      @Override public Type<Open> type() { return TYPE; }
   }

   public record Workpiece(BlockPos pos, int smith, int slot, ItemStack sword, int ticks) implements CustomPacketPayload {
      public static final Type<Workpiece> TYPE = new Type<>(id("anvil_workpiece"));
      static final StreamCodec<RegistryFriendlyByteBuf, Workpiece> CODEC = StreamCodec.of((b,p) -> {
         b.writeBlockPos(p.pos); b.writeVarInt(p.smith); b.writeVarInt(p.slot);
         ItemStack.STREAM_CODEC.encode(b,p.sword); b.writeVarInt(p.ticks);
      }, b -> new Workpiece(b.readBlockPos(),b.readVarInt(),b.readVarInt(),ItemStack.STREAM_CODEC.decode(b),b.readVarInt()));
      @Override public Type<Workpiece> type() { return TYPE; }
   }

   private static void showSword(ServerPlayer smith, BlockPos pos, ItemStack item, int ticks) {
      if (!item.is(ItemTags.SWORDS)) return;
      var packet = new Workpiece(pos,smith.getId(),smith.getInventory().getSelectedSlot(),item.copyWithCount(1),ticks);
      for (var viewer : net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(smith.level(),pos)) {
         if (viewer.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) <= 64*64 && ServerPlayNetworking.canSend(viewer,Workpiece.TYPE))
            ServerPlayNetworking.send(viewer,packet);
      }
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
      PayloadTypeRegistry.clientboundPlay().register(Workpiece.TYPE, Workpiece.CODEC);
      PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(Cut.TYPE, Cut.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(Cut.TYPE, (packet, ctx) -> finish(ctx.player(), packet));
      UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
         var pos = hit.getBlockPos();
         if (hand != InteractionHand.MAIN_HAND || !level.getBlockState(pos).is(EngravingAnvil.BLOCK) || player.isSpectator()) return InteractionResult.PASS;
         if (player instanceof ServerPlayer smith && level.mayInteract(smith, pos)) {
            var item = smith.getMainHandItem();
            if (item.isEmpty() || !smith.getOffhandItem().is(Items.AMETHYST_SHARD)) {
               smith.sendOverlayMessage(Component.literal("Hold an item in your main hand and amethyst in your off hand."));
            } else if (marks(item).size() >= LIMIT) {
               smith.sendOverlayMessage(Component.literal("All rune slots are filled."));
            } else if (smith.mayBuild() && ServerPlayNetworking.canSend(smith, Open.TYPE)) {
               ServerPlayNetworking.send(smith, new Open(begin(smith, pos), pos));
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
      finish(smith, cut, () -> smith.getRandom().nextInt(100));
   }

   static void finish(ServerPlayer smith, Cut cut, IntSupplier roll) {
      Session session = SESSIONS.get(smith);
      if (session == null || cut.token != session.token) return;
      SESSIONS.remove(smith);
      ItemStack gear = smith.getMainHandItem();
      if (smith.level() != session.level || !smith.isAlive() || !smith.mayBuild() || smith.isSpectator()
         || !smith.isWithinBlockInteractionRange(session.pos, 0) || !smith.level().mayInteract(smith, session.pos)
         || !smith.level().getBlockState(session.pos).is(EngravingAnvil.BLOCK)
         || gear.isEmpty() || !smith.getOffhandItem().is(Items.AMETHYST_SHARD) || session.slot != smith.getInventory().getSelectedSlot()
         || !ItemStack.isSameItemSameComponents(gear, session.original)) return;
      var old = marks(gear);
      if (!Rune.valid(cut.first) || !Rune.valid(cut.second) || cut.first == cut.second || old.contains(cut.second)
         || old.size() >= LIMIT || (!old.isEmpty() && cut.first != old.getLast())) return;
      if (!smith.isCreative()) smith.getOffhandItem().shrink(1);
      if (roll.getAsInt() >= successPercent(Quality.on(gear), old.size())) {
         var pos = session.pos;
         showSword(smith,pos,gear,26);
         smith.level().sendParticles(EngravingAnvil.FRACTURE, pos.getX()+.5, pos.getY()+.94, pos.getZ()+.5, 1, 0,0,0,0);
         smith.level().playSound(null,pos,SoundEvents.AMETHYST_BLOCK_HIT,SoundSource.BLOCKS,.7F,.55F);
         smith.inventoryMenu.broadcastChanges();
         smith.sendOverlayMessage(Component.literal("The cut failed. Your item and its runes are intact."));
         return;
      }
      ItemStack remainder = gear.getCount() > 1 ? gear.split(gear.getCount() - 1) : ItemStack.EMPTY;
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
      if (!remainder.isEmpty()) smith.getInventory().placeItemBackInInventory(remainder);
      smith.inventoryMenu.broadcastChanges();
      var pos = session.pos;
      smith.level().playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.9F, 1.1F);
      showSword(smith,pos,gear,40);
      smith.level().sendParticles(EngravingAnvil.SEAL, pos.getX()+.5,pos.getY()+.94,pos.getZ()+.5,1,0,0,0,0);
      smith.sendOverlayMessage(Component.literal(first.name() + " + " + second.name() + " engraved"));
   }
}
