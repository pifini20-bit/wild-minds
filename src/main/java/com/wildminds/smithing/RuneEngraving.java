package com.wildminds.smithing;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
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
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;

/** A cut in the blade is stored on the sword, independent of the enchantment and book systems. */
public enum RuneEngraving {
   GALE("Wind", "Edge", "Gale", "+12% attack speed", Attributes.ATTACK_SPEED, 0.12, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
   SLIPSTREAM("Wind", "Guard", "Slipstream", "+5% movement speed", Attributes.MOVEMENT_SPEED, 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
   CLEAVE("Stone", "Edge", "Cleave", "+1.5 attack damage", Attributes.ATTACK_DAMAGE, 1.5, AttributeModifier.Operation.ADD_VALUE),
   BULWARK("Stone", "Guard", "Bulwark", "+2 armour", Attributes.ARMOR, 2, AttributeModifier.Operation.ADD_VALUE);

   public final String root, form, title, effect;
   private final Holder<Attribute> attribute;
   private final double amount;
   private final AttributeModifier.Operation operation;
   private static final FontDescription FONT = new FontDescription.Resource(Identifier.withDefaultNamespace("alt"));
   private static final Map<ServerPlayer, Session> SESSIONS = new WeakHashMap<>();

   RuneEngraving(String root, String form, String title, String effect, Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {
      this.root = root;
      this.form = form;
      this.title = title;
      this.effect = effect;
      this.attribute = attribute;
      this.amount = amount;
      this.operation = operation;
   }

   public static Component glyph(String word) {
      return Component.literal(word.substring(0, 1).toLowerCase(Locale.ROOT)).withStyle(s -> s.withFont(FONT).withItalic(false));
   }

   private static Identifier id(String path) { return Identifier.fromNamespaceAndPath("wildminds", path); }

   public record Open(long token) implements CustomPacketPayload {
      public static final Type<Open> TYPE = new Type<>(id("engrave_open"));
      static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of((b,p) -> b.writeLong(p.token), b -> new Open(b.readLong()));
      @Override public Type<Open> type() { return TYPE; }
   }

   public record Cut(long token, int design) implements CustomPacketPayload {
      public static final Type<Cut> TYPE = new Type<>(id("engrave_cut"));
      static final StreamCodec<RegistryFriendlyByteBuf, Cut> CODEC = StreamCodec.of((b,p) -> {
         b.writeLong(p.token);
         b.writeVarInt(p.design);
      }, b -> new Cut(b.readLong(), b.readVarInt()));
      @Override public Type<Cut> type() { return TYPE; }
   }

   private record Session(long token, int slot, ItemStack original) {}

   public static void init() {
      PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(Cut.TYPE, Cut.CODEC);
      ServerPlayNetworking.registerGlobalReceiver(Cut.TYPE, (packet, ctx) -> finish(ctx.player(), packet));
      UseItemCallback.EVENT.register((player, level, hand) -> {
         if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !equipped(player)) return InteractionResult.PASS;
         if (player instanceof ServerPlayer smith) {
            if (!canCut(smith.getMainHandItem())) {
               smith.sendOverlayMessage(Component.literal("This blade already has a distinctive finish."));
            } else if (ServerPlayNetworking.canSend(smith, Open.TYPE)) {
               var session = begin(smith);
               ServerPlayNetworking.send(smith, new Open(session));
            } else {
               smith.sendOverlayMessage(Component.literal("Install Wild Minds on the client to engrave a blade."));
            }
         }
         return InteractionResult.SUCCESS;
      });
   }

   static long begin(ServerPlayer smith) {
      long token = smith.getRandom().nextLong();
      SESSIONS.put(smith, new Session(token, smith.getInventory().getSelectedSlot(), smith.getMainHandItem().copy()));
      return token;
   }

   private static boolean equipped(Player smith) {
      return smith.isAlive() && !smith.isSpectator() && smith.mayBuild() && smith.getMainHandItem().is(ItemTags.SWORDS)
         && smith.getOffhandItem().is(Items.AMETHYST_SHARD);
   }

   static boolean canCut(ItemStack sword) {
      Identifier item = BuiltInRegistries.ITEM.getKey(sword.getItem());
      return sword.is(ItemTags.SWORDS) && item.getNamespace().equals("minecraft") && item.equals(sword.get(DataComponents.ITEM_MODEL));
   }

   static void finish(ServerPlayer smith, Cut cut) {
      Session session = SESSIONS.get(smith);
      if (session == null || cut.token != session.token) return;
      SESSIONS.remove(smith);
      ItemStack sword = smith.getMainHandItem();
      if (!equipped(smith) || !canCut(sword) || session.slot != smith.getInventory().getSelectedSlot()
            || !ItemStack.isSameItemSameComponents(sword, session.original) || cut.design < 0 || cut.design >= values().length) return;
      RuneEngraving rune = values()[cut.design];
      rune.markModel(sword);
      var modifiers = sword.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
      var modifier = new AttributeModifier(id("blade_" + rune.name().toLowerCase(Locale.ROOT)), rune.amount, rune.operation);
      sword.set(DataComponents.ATTRIBUTE_MODIFIERS, modifiers.withModifierAdded(rune.attribute, modifier, EquipmentSlotGroup.MAINHAND));
      var lines = new ArrayList<>(sword.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
      lines.add(Component.empty().append(glyph(rune.root)).append(glyph(rune.form)).append("  " + rune.title)
         .withStyle(ChatFormatting.LIGHT_PURPLE));
      sword.set(DataComponents.LORE, new ItemLore(lines));
      if (!smith.isCreative()) smith.getOffhandItem().shrink(1);
      smith.inventoryMenu.broadcastChanges();
      smith.level().playSound(null, smith.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.1F);
      smith.level().sendParticles(ParticleTypes.ENCHANT, smith.getX(), smith.getEyeY() - 0.35, smith.getZ(), 12, 0.2, 0.15, 0.2, 0.2);
      smith.sendOverlayMessage(Component.literal(rune.title + " engraved"));
   }

   public void markModel(ItemStack sword) {
      sword.set(DataComponents.ITEM_MODEL, id("engraved/" + BuiltInRegistries.ITEM.getKey(sword.getItem()).getPath() + "/" + name().toLowerCase(Locale.ROOT)));
   }
}
