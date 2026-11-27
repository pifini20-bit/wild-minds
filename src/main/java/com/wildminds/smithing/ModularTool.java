package com.wildminds.smithing;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A tool put together at a tool station from parts (Tools works out what it does from them). It is named for its head
 * ("Rose Gold Pickaxe"), shows its parts, traits, modifiers and level, and its traits act as it is used. It never
 * breaks away: worn out, it stops working until it is repaired.
 */
public class ModularTool extends Item {
   public final ToolType type;

   public ModularTool(ToolType type, Properties properties) {
      super(properties);
      this.type = type;
   }

   @Override
   public Component getName(ItemStack s) {
      ToolData d = Tools.data(s);
      Component base = super.getName(s);
      if (d == null) {
         return base;
      }

      Component named = Component.translatable("item.wildminds.tool.named", d.material(0).named(), base);
      return d.broken() ? Component.translatable("item.wildminds.tool.broken", named).withStyle(ChatFormatting.RED) : named;
   }

   @Override
   public void appendHoverText(ItemStack s, TooltipContext context, TooltipDisplay display, Consumer<Component> out, TooltipFlag flag) {
      ToolData d = Tools.data(s);
      if (d == null) {
         out.accept(Component.translatable("smithing.wildminds.unmade").withStyle(ChatFormatting.GRAY));
         return;
      }

      if (d.broken()) {
         out.accept(Component.translatable("smithing.wildminds.broken_hint").withStyle(ChatFormatting.RED));
      }

      Tools.Stats st = Tools.stats(this.type, d);
      for (int i = 0; i < this.type.parts.size(); i++) {
         Part p = this.type.parts.get(i);
         Material m = d.material(i);
         out.accept(Component.translatable("item.wildminds." + p.id).withStyle(ChatFormatting.DARK_GRAY).append(": ")
            .append(m.named().copy().withColor(m.colour)));
      }

      for (Trait t : d.traits()) {
         out.accept(t.named().copy().withStyle(ChatFormatting.GOLD).append(Component.literal(" - " + t.does).withStyle(ChatFormatting.GRAY)));
      }

      for (var e : d.modifiers().entrySet()) {
         Modifier m = Modifier.of(e.getKey());
         if (m != null) {
            out.accept(m.named().copy().withStyle(ChatFormatting.AQUA).append(e.getValue() > 1 ? " " + roman(e.getValue()) : ""));
         }
      }

      out.accept(Component.translatable("smithing.wildminds.durability", s.getMaxDamage() - s.getDamageValue(), s.getMaxDamage())
         .withStyle(ChatFormatting.GRAY));
      if (this.type != ToolType.SWORD) {
         out.accept(Component.translatable("smithing.wildminds.mining", Material.tierName(st.tier()), String.format(java.util.Locale.ROOT, "%.1f",
            st.speed())).withStyle(ChatFormatting.GRAY));
      }

      out.accept(d.level() >= ToolData.MAX_LEVEL ? Component.translatable("smithing.wildminds.level_max", d.level()).withStyle(ChatFormatting.YELLOW)
         : Component.translatable("smithing.wildminds.level", d.level(), d.xp(), d.next()).withStyle(ChatFormatting.YELLOW));
      out.accept(Component.translatable("smithing.wildminds.slots", d.free(), d.slots()).withStyle(ChatFormatting.DARK_AQUA));
      if (!d.grade().equals(Grade.PLAIN)) {
         PartItem.grade(d.grade(), out);
      }
   }

   static String roman(int n) {
      return switch (n) {
         case 1 -> "I";
         case 2 -> "II";
         case 3 -> "III";
         case 4 -> "IV";
         case 5 -> "V";
         default -> Integer.toString(n);
      };
   }

   // ---- in use

   @Override
   public float getDestroySpeed(ItemStack s, BlockState state) {
      float speed = super.getDestroySpeed(s, state);
      ToolData d = Tools.data(s);
      if (d == null || d.broken() || speed <= 1.0F) {
         return speed;
      }

      float worn = s.getMaxDamage() <= 0 ? 0.0F : (float)s.getDamageValue() / s.getMaxDamage();
      if (d.has(Trait.STONEBOUND)) {
         speed *= 1.0F + 0.5F * worn;
      }

      if (d.has(Trait.CRYSTALLINE) && worn < 0.5F) {
         speed *= 1.25F;
      }

      if (d.has(Trait.DWARVEN)) {
         // (how deep its holder is, kept on it as they go: below sea level faster, the deeper the more)
         speed *= 1.0F + Math.max(-0.1F, Math.min(0.6F, (63 - d.depth()) / 160.0F));
      }

      return speed;
   }

   @Override
   public boolean mineBlock(ItemStack s, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
      if (level instanceof ServerLevel server && state.getDestroySpeed(level, pos) != 0.0F) {
         Tools.wear(s, this.type == ToolType.SWORD ? 2 : 1, miner instanceof ServerPlayer p ? p : null, miner.getRandom());
         ToolData d = Tools.data(s);
         if (d != null && miner instanceof ServerPlayer p && !d.broken()) {
            Traits.mined(server, p, s, d, state, pos);
         }
      }

      return true;
   }

   @Override
   public void postHurtEnemy(ItemStack s, LivingEntity target, LivingEntity attacker) {
      ToolData d = Tools.data(s);
      if (d == null || d.broken()) {
         return;
      }

      Tools.wear(s, this.type == ToolType.SWORD || this.type == ToolType.HATCHET ? 1 : 2, attacker instanceof ServerPlayer p ? p : null,
         attacker.getRandom());
      if (d.has(Trait.SPLINTERING) && attacker.getRandom().nextInt(4) == 0) {
         target.addEffect(new MobEffectInstance(MobEffects.POISON, 50, 0), attacker);
      }
   }

   @Override
   public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
      if (!(source.getEntity() instanceof LivingEntity by)) {
         return 0.0F;
      }

      ItemStack s = by.getMainHandItem();
      ToolData d = s.getItem() == this ? Tools.data(s) : null;
      if (d == null || d.broken() || s.getMaxDamage() <= 0) {
         return 0.0F;
      }

      float worn = (float)s.getDamageValue() / s.getMaxDamage();
      float bonus = 0.0F;
      if (d.has(Trait.JAGGED)) {
         bonus += 2.0F * worn;
      }

      if (d.has(Trait.STONEBOUND)) {
         bonus -= 1.0F * worn;
      }

      if (d.has(Trait.CRYSTALLINE) && worn < 0.5F) {
         bonus += 1.0F;
      }

      return bonus;
   }

   @Override
   public boolean isCorrectToolForDrops(ItemStack s, BlockState state) {
      ToolData d = Tools.data(s);
      return (d == null || !d.broken()) && super.isCorrectToolForDrops(s, state);
   }

   @Override
   public void inventoryTick(ItemStack s, ServerLevel level, Entity owner, EquipmentSlot slot) {
      ToolData d = Tools.data(s);
      if (d == null || !(owner instanceof Player player)) {
         return;
      }

      long now = level.getGameTime();
      boolean held = slot == EquipmentSlot.MAINHAND;
      if (held && d.has(Trait.DWARVEN) && now % 20L == 0L) {
         int depth = (int)Math.floor(owner.getY());
         // (kept to steps of eight, so it is not written afresh as they move a block)
         int band = Math.floorDiv(depth, 8) * 8;
         if (band != d.depth()) {
            s.set(Smithing.TOOL_DATA, d.withDepth(band));
         }
      }

      if (!s.isDamaged() || d.broken() || player.getAbilities().instabuild) {
         return;
      }

      if (d.has(Trait.ECOLOGICAL) && now % 400L == (owner.getId() & 0xFF) % 400L) {
         Tools.mend(s, 1, level.registryAccess());
      }

      if (held && d.has(Trait.OVERSLIME) && now % 60L == 0L) {
         Tools.mend(s, 1, level.registryAccess());
      }
   }
}
