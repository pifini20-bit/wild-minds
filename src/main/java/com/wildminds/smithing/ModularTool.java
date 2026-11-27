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
      if (!this.type.weapon()) {
         out.accept(Component.translatable("smithing.wildminds.mining", Material.tierName(st.tier()), String.format(java.util.Locale.ROOT, "%.1f",
            st.speed())).withStyle(ChatFormatting.GRAY));
      }

      out.accept(d.level() >= ToolData.MAX_LEVEL ? Component.translatable("smithing.wildminds.level_max", d.level()).withStyle(ChatFormatting.YELLOW)
         : Component.translatable("smithing.wildminds.level", d.level(), d.xp(), d.next()).withStyle(ChatFormatting.YELLOW));
      out.accept(Component.translatable("smithing.wildminds.slots", d.free(), d.slots(), d.freeAbilities(), d.abilitySlots())
         .withStyle(ChatFormatting.DARK_AQUA));
      if (this.type.special != ToolType.Special.NONE && this.type.special != ToolType.Special.WEAPON) {
         out.accept(Component.translatable("smithing.wildminds.special." + this.type.special.name().toLowerCase(java.util.Locale.ROOT))
            .withStyle(ChatFormatting.DARK_GREEN));
      }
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
      if (!this.type.armor() && level instanceof ServerLevel server && state.getDestroySpeed(level, pos) != 0.0F) {
         Tools.wear(s, this.type.weapon() ? 2 : 1, miner instanceof ServerPlayer p ? p : null, miner.getRandom());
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

      Tools.wear(s, this.type.weapon() || this.type == ToolType.HAND_AXE || this.type == ToolType.BROAD_AXE ? 1 : 2, attacker instanceof ServerPlayer p ? p : null,
         attacker.getRandom());
      Traits.hit(attacker, d);
      if (d.has(Trait.RADIANT) && attacker.getRandom().nextInt(4) == 0) {
         target.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0), attacker);
      }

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

      if (d.has(Trait.INSATIABLE)) {
         bonus += Traits.streak(by) * 0.5F;
      }

      if (d.has(Trait.HOLY) && target.getType().builtInRegistryHolder().is(net.minecraft.tags.EntityTypeTags.UNDEAD)) {
         bonus += 2.5F;
      }

      if (d.has(Trait.HELLISH) && !target.fireImmune()) {
         bonus += 1.5F;
      }

      if (d.has(Trait.PRICKLY) && by.getRandom().nextInt(3) == 0) {
         bonus += 1.0F;
      }

      return bonus;
   }

   /**
    * Used on a block: an axe strips logs, a shovel-headed tool makes paths, a kama tills, and harvests and replants ripe
    * crops three by three (as the game's own tools do, worn as they are).
    */
   @Override
   public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
      ItemStack s = context.getItemInHand();
      ToolData d = Tools.data(s);
      if (d == null || d.broken() || s.getMaxDamage() - s.getDamageValue() <= 2) {
         return net.minecraft.world.InteractionResult.PASS;
      }

      if (this.type.special == ToolType.Special.HARVEST && context.getLevel() instanceof ServerLevel level
         && level.getBlockState(context.getClickedPos()).getBlock() instanceof net.minecraft.world.level.block.CropBlock) {
         int n = 0;
         int r = this.type == ToolType.SCYTHE ? 2 : 1;
         for (BlockPos at : BlockPos.betweenClosed(context.getClickedPos().offset(-r, 0, -r), context.getClickedPos().offset(r, 0, r))) {
            BlockState st = level.getBlockState(at);
            if (st.getBlock() instanceof net.minecraft.world.level.block.CropBlock crop && crop.isMaxAge(st)) {
               net.minecraft.world.level.block.Block.dropResources(st, level, at, null, context.getPlayer(), s);
               level.setBlock(at, crop.getStateForAge(0), 3);
               n++;
            }
         }

         if (n > 0) {
            level.playSound(null, context.getClickedPos(), net.minecraft.sounds.SoundEvents.CROP_BREAK, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F,
               1.0F);
            Tools.wear(s, 1, context.getPlayer() instanceof ServerPlayer p ? p : null, level.getRandom());
            return net.minecraft.world.InteractionResult.SUCCESS_SERVER;
         }
      }

      net.minecraft.world.item.Item[] as = switch (this.type) {
         case HAND_AXE, BROAD_AXE -> new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.IRON_AXE};
         case MATTOCK -> new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.IRON_AXE, net.minecraft.world.item.Items.IRON_SHOVEL};
         case PICKADZE, EXCAVATOR -> new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.IRON_SHOVEL};
         case KAMA, SCYTHE -> new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.IRON_HOE};
         default -> new net.minecraft.world.item.Item[0];
      };
      for (net.minecraft.world.item.Item like : as) {
         net.minecraft.world.InteractionResult r = like.useOn(context);
         if (r != net.minecraft.world.InteractionResult.PASS) {
            return r;
         }
      }

      return net.minecraft.world.InteractionResult.PASS;
   }

   /** A kama shears a sheep (or anything shearable). */
   @Override
   public net.minecraft.world.InteractionResult interactLivingEntity(ItemStack s, Player player, LivingEntity target, net.minecraft.world.InteractionHand hand) {
      ToolData d = Tools.data(s);
      if (this.type.special == ToolType.Special.HARVEST && d != null && !d.broken() && target instanceof net.minecraft.world.entity.Shearable sheared
         && sheared.readyForShearing()) {
         if (player.level() instanceof ServerLevel level) {
            sheared.shear(level, net.minecraft.sounds.SoundSource.PLAYERS, s);
            Tools.wear(s, 1, player instanceof ServerPlayer p ? p : null, player.getRandom());
         }

         return net.minecraft.world.InteractionResult.SUCCESS;
      }

      return net.minecraft.world.InteractionResult.PASS;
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
