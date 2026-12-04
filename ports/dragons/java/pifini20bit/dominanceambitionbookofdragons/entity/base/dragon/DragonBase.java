package pifini20bit.dominanceambitionbookofdragons.entity.base.dragon;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import com.wildminds.liveengine.body.data.FaunaWeightClass;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayProfile;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayRegistry;
import com.wildminds.liveengine.body.gameplay.SpeciesGameplayProfile.SpeciesChannel;
import com.wildminds.liveengine.body.locomotion.LocomotionMode;
import com.wildminds.liveengine.body.part.FaunaPartEntity;
import com.wildminds.liveengine.body.stats.FaunaProfile;
import com.wildminds.liveengine.body.stats.FaunaProfile.Builder;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.FaunaComponentRegistry;
import com.wildminds.liveengine.chassis.component.IncapacitationComponent;
import com.wildminds.liveengine.chassis.component.RollComponent;
import com.wildminds.liveengine.chassis.component.interaction.IFaunaInteractionHandler;
import com.wildminds.liveengine.chassis.component.melee.OmniMeleeAttackHandler;
import com.wildminds.liveengine.chassis.component.ranged.OmniAttackHandler;
import com.wildminds.liveengine.compat.SyncedDataSink;
import com.wildminds.liveengine.fauna.api.Check;
import com.wildminds.liveengine.fauna.api.Delivery;
import com.wildminds.liveengine.fauna.api.MoveIntent;
import com.wildminds.liveengine.fauna.core.FaunaMind;
import com.wildminds.liveengine.fauna.identity.Trait;
import com.wildminds.liveengine.fauna.know.Courtship;
import com.wildminds.liveengine.fauna.know.CourtshipTuning;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.know.Courtship.Act;
import com.wildminds.liveengine.fauna.nature.Nature;
import com.wildminds.liveengine.platform.Services;
import com.wildminds.liveengine.platform.registry.Regs;
import com.wildminds.liveengine.render.FaunaRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import pifini20bit.dominanceambitionbookofdragons.advancement.DragonMilestones;
import pifini20bit.dominanceambitionbookofdragons.compat.PathCosts;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonRegistryData;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryManager;
import pifini20bit.dominanceambitionbookofdragons.effect.Paralysis;
import pifini20bit.dominanceambitionbookofdragons.entity.component.FeedingComponent;
import pifini20bit.dominanceambitionbookofdragons.entity.component.InventoryComponent;
import pifini20bit.dominanceambitionbookofdragons.entity.component.PaintComponent;
import pifini20bit.dominanceambitionbookofdragons.entity.component.RegistryComponent;
import pifini20bit.dominanceambitionbookofdragons.entity.component.ShearingComponent;
import pifini20bit.dominanceambitionbookofdragons.entity.component.TamingComponent;
import pifini20bit.dominanceambitionbookofdragons.entity.component.interaction.FeedingInteractionHandler;
import pifini20bit.dominanceambitionbookofdragons.entity.component.interaction.SaddleInteractionHandler;
import pifini20bit.dominanceambitionbookofdragons.entity.component.interaction.ShearingInteractionHandler;
import pifini20bit.dominanceambitionbookofdragons.entity.component.interaction.SpeciesChannelInteractionHandler;
import pifini20bit.dominanceambitionbookofdragons.entity.component.interaction.TamingInteractionHandler;
import pifini20bit.dominanceambitionbookofdragons.entity.component.interaction.WashingInteractionHandler;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;
import pifini20bit.dominanceambitionbookofdragons.entity.data.PartWounds;
import pifini20bit.dominanceambitionbookofdragons.item.custom.BookOfDragonsItem;
import pifini20bit.dominanceambitionbookofdragons.item.custom.RattlestaffItem;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.Strip;
import pifini20bit.dominanceambitionbookofdragons.network.message.BookStripMessage;
import pifini20bit.dominanceambitionbookofdragons.sound.RefusalTelegraph;

public abstract class DragonBase extends FaunaBase {
   public static final float DRAGON_SWIM = 0.6F;
   private static final EntityDataAccessor<Boolean> DATA_AWAITING_TAMING_RITUAL = SynchedEntityData.defineId(DragonBase.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> DATA_TAMING_RITUAL_TIMER = SynchedEntityData.defineId(DragonBase.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> DATA_TAMING_RITUAL_COMPLETED = SynchedEntityData.defineId(
      DragonBase.class, EntityDataSerializers.BOOLEAN
   );
   private static final EntityDataAccessor<Integer> DATA_SHEARING_COOLDOWN_TICKS = SynchedEntityData.defineId(
      DragonBase.class, EntityDataSerializers.INT
   );
   public static final TagKey<Item> STAPLE = TagKey.create(Registries.ITEM, Identifier.tryParse("dominanceambitionbookofdragons:dragon_food"));
   private TamingInteractionHandler touchHandler;
   public static final List<Supplier<IFaunaInteractionHandler>> FIRST_HANDLERS = new CopyOnWriteArrayList<>();
   private static final int GROUND_REFUSAL_TICKS = 20;
   private static final double GROUND_REFUSAL_REACH = 3.0;
   private final Set<UUID> refusedOnTheGround = new HashSet<>();
   private boolean wasFlying;
   private boolean wasDodging;
   private static final EntityDataAccessor<Boolean> DATA_WOUND_GROUNDED = SynchedEntityData.defineId(DragonBase.class, EntityDataSerializers.BOOLEAN);
   private float woundDamage;
   private int woundGroundedTicks;
   private static final EntityDataAccessor<Boolean> DATA_HAS_CHEST = SynchedEntityData.defineId(DragonBase.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> DATA_IS_SADDLED = SynchedEntityData.defineId(DragonBase.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Integer> DATA_PAINT = SynchedEntityData.defineId(DragonBase.class, EntityDataSerializers.INT);
   public static final int NO_PAINT = -1;

   public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
      super.onSyncedDataUpdated(key);
      if (getGenotypeData().equals(key) && this.level().isClientSide() && Services.platform().isClient()) {
         FaunaRenderer.clearTextureCache(this.getId());
      }
   }

   public void tellBout(UUID other, boolean opening) {
      if (this.getOwner() instanceof ServerPlayer owner && ((ServerLevel)this.level()).getEntity(other) instanceof LivingEntity rival) {
         AskReading.say(this, owner, opening ? "bout_opens" : "bout_ends", rival.getDisplayName().getString());
      }
   }

   protected boolean treasures(ItemStack stack) {
      return this.isHoardItem(stack);
   }

   @Nullable
   String askFor(ServerPlayer player) {
      FaunaMind mind = this.faunaMind();
      Representation rep = mind == null ? null : mind.knowledge().of(player.getUUID());
      Check asked = rep == null ? null : rep.asked();
      if (asked == null) {
         return null;
      } else {
         String id = asked.id();
         String word = id.substring(id.indexOf(58) + 1);
         String holder = mind.holder() == null ? "" : mind.holder().id();
         if (!holder.equals("enmity") && !holder.equals("rival") && !holder.equals("threat")) {
            Act act = Courtship.actOf(asked);
            if (act == null) {
               return word;
            } else if (!Courtship.possible(act, this.asleep(), false)) {
               return this.asleep() ? "rest" : null;
            } else {
               return switch (act) {
                  case HEED -> holder.equals("sniff")
                     ? word + ".sniff"
                     : (
                        !holder.equals("warn")
                           ? word + ".still"
                           : word
                              + (
                                 rep.tooClose() && rep.pressedIn()
                                    ? ".back"
                                    : (!rep.atLine() && !(mind.temper().get(Trait.NERVOUSNESS) >= 0.5F) ? ".close" : ".still")
                              )
                     );
                  case GIFT -> this.carriesTreasure(player) ? word + ".carried" : word;
                  case TOUCH -> this.wantsHand(player.getUUID()) ? word + ".hand" : word;
                  case WALK -> holder.equals("friend") ? word + ".trail" : (mind.temper().get(Trait.DOMINANCE) < 0.5F ? null : word);
                  default -> word;
               };
            }
         } else {
            return null;
         }
      }
   }

   @org.jetbrains.annotations.Nullable
   String waitFor(ServerPlayer player) {
      FaunaMind mind = this.faunaMind();
      Representation rep = mind == null ? null : mind.knowledge().of(player.getUUID());
      if (rep == null) {
         return null;
      } else {
         String holder = mind.holder() == null ? "" : mind.holder().id();
         if (!holder.equals("enmity") && !holder.equals("rival") && !holder.equals("threat")) {
            return rep.asked() == null ? "waits.near" : null;
         } else {
            return "waits.wary";
         }
      }
   }

   private boolean carriesTreasure(ServerPlayer player) {
      for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
         if (!stack.isEmpty() && this.treasures(stack)) {
            return true;
         }
      }

      return false;
   }

   public void tellBucks(UUID courter, int landed, int target) {
      if (this.level().getPlayerByUUID(courter) instanceof ServerPlayer player) {
         AskReading.say(this, player, "bucks", landed + "/" + target);
      }
   }

   protected void sayToCourter(Player who, String kind, @org.jetbrains.annotations.Nullable Check check, Component line) {
      if (who instanceof ServerPlayer player) {
         if (!kind.equals("sniff")) {
            String id = check == null ? "" : check.id();
            AskReading.say(this, player, kind, id.substring(id.indexOf(58) + 1));
         }
      }
   }

   public void awardGift(LivingEntity giver, ItemStack stack, Delivery delivery) {
      if (giver instanceof ServerPlayer player && !stack.isEmpty()) {
         boolean gift = delivery == Delivery.GIFT;
         DiscoveryManager.learn(player, this.getDragonType(), (gift ? "gift:" : "food:") + BuiltInRegistries.ITEM.getKey(stack.getItem()));
      }

      super.awardGift(giver, stack, delivery);
   }

   public DragonBase(EntityType<? extends TamableAnimal> entityType, Level level) {
      super(entityType, level);
      PathCosts.applyDragon(this);
   }

   protected static Builder dragonProfile() {
      return FaunaProfile.builder().canFly(true).canBeRidden(true).tameable(true).locomotion(LocomotionMode.WALK, 1.0F).locomotion(LocomotionMode.SWIM, 0.6F);
   }

   protected final void registerJawsAndBreath(FaunaComponentRegistry registry) {
      registry.register(OmniMeleeAttackHandler.fromGameplay());
      registry.register(new OmniAttackHandler());
   }

   public boolean canFreeze() {
      return false;
   }

   public static EntityDataAccessor<Integer> getShearingCooldownTicksData() {
      return DATA_SHEARING_COOLDOWN_TICKS;
   }

   public boolean isTame() {
      return this.getOwnerUUID() != null && this.isTamingRitualCompleted();
   }

   public void adopt(UUID courter) {
      if (!this.level().isClientSide()) {
         this.setTamingRitualCompleted(true);
      }

      super.adopt(courter);
   }

   public boolean isAwaitingTamingRitual() {
      return (Boolean)this.entityData.get(DATA_AWAITING_TAMING_RITUAL);
   }

   public void setAwaitingTamingRitual(boolean awaiting) {
      this.entityData.set(DATA_AWAITING_TAMING_RITUAL, awaiting);
   }

   public int getTamingRitualTimer() {
      return (Integer)this.entityData.get(DATA_TAMING_RITUAL_TIMER);
   }

   public void setTamingRitualTimer(int timer) {
      this.entityData.set(DATA_TAMING_RITUAL_TIMER, timer);
   }

   public boolean isTamingRitualCompleted() {
      return (Boolean)this.entityData.get(DATA_TAMING_RITUAL_COMPLETED);
   }

   public void setTamingRitualCompleted(boolean completed) {
      this.entityData.set(DATA_TAMING_RITUAL_COMPLETED, completed);
   }

   public String speciesId() {
      return this.getDragonType().getSerializedName();
   }

   public abstract DragonType getDragonType();

   public FaunaWeightClass getWeightClass() {
      SpeciesGameplayProfile gameplay = this.gameplay();
      return gameplay != null && gameplay.weightClass() != null ? gameplay.weightClass() : SpeciesGameplayRegistry.weightOf(this.speciesId());
   }

   @Nullable
   public SpeciesChannel speciesChannel() {
      SpeciesGameplayProfile profile = this.gameplay();
      return profile == null ? null : profile.channel();
   }

   public ItemStack getScaleItem() {
      return ItemStack.EMPTY;
   }

   @org.jetbrains.annotations.Nullable
   public AgeableMob getBreedOffspring(ServerLevel serverLevel, AgeableMob ageableMob) {
      return null;
   }

   public boolean isFavoriteFood(ItemStack stack) {
      SpeciesGameplayProfile profile = this.gameplay();
      return profile != null && !stack.isEmpty() && profile.favoriteFoods().contains(Regs.itemKey(stack.getItem()));
   }

   public boolean isSpecialFood(ItemStack stack) {
      SpeciesGameplayProfile profile = this.gameplay();
      return profile != null && !stack.isEmpty() && profile.specialFoods().contains(Regs.itemKey(stack.getItem()));
   }

   public boolean isGeneralFood(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else if (stack.is(STAPLE)) {
         return true;
      } else {
         SpeciesGameplayProfile profile = this.gameplay();
         return profile != null && profile.generalFoods().contains(Regs.itemKey(stack.getItem()));
      }
   }

   public boolean isDislikedFood(ItemStack stack) {
      SpeciesGameplayProfile profile = this.gameplay();
      return profile != null && !stack.isEmpty() && profile.dislikedFoods().contains(Regs.itemKey(stack.getItem()));
   }

   public void refuse(Player who, ItemStack stack) {
      if (who instanceof ServerPlayer player) {
         RefusalTelegraph.emit(this);
         String item = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
         DiscoveryManager.learn(player, this.getDragonType(), "dislike:" + item);
         ControlNetwork.sendToPlayer(new BookStripMessage(this.getId(), "refuses", item), player);
      }
   }

   protected float relish(ItemStack stack) {
      if (this.isSpecialFood(stack)) {
         return CourtshipTuning.MEAL_TREAT.f();
      } else {
         return this.isFavoriteFood(stack) ? CourtshipTuning.MEAL_FAVOURITE.f() : 1.0F;
      }
   }

   public boolean isHoardItem(ItemStack stack) {
      SpeciesGameplayProfile profile = this.gameplay();
      return profile != null && !stack.isEmpty() && profile.hoardItems().contains(Regs.itemKey(stack.getItem()));
   }

   public boolean isFood(ItemStack pStack) {
      return !this.isDislikedFood(pStack) && (this.isFavoriteFood(pStack) || this.isSpecialFood(pStack) || this.isGeneralFood(pStack));
   }

   protected float tierCraving(ItemStack stack) {
      if (this.isDislikedFood(stack)) {
         return 0.0F;
      } else if (this.isFavoriteFood(stack) || this.isHoardItem(stack)) {
         return 1.0F;
      } else if (this.isSpecialFood(stack)) {
         return 0.66F;
      } else {
         return this.isGeneralFood(stack) ? 0.33F : 0.12F;
      }
   }

   public Nature nature() {
      return DragonNatures.of(this.getDragonType());
   }

   public int getShearingCooldownTicks() {
      return ((ShearingComponent)this.componentRegistry.get(ShearingComponent.class)).getShearingCooldownTicks();
   }

   public void setShearingCooldownTicks(int ticks) {
      ((ShearingComponent)this.componentRegistry.get(ShearingComponent.class)).setShearingCooldownTicks(ticks);
   }

   protected void registerHostComponents(FaunaComponentRegistry registry) {
      registry.register(new InventoryComponent());
      registry.register(new TamingComponent());
      registry.register(new FeedingComponent());
      registry.register(new RegistryComponent());
      registry.register(new ShearingComponent());
      registry.register(new PaintComponent());
   }

   protected List<IFaunaInteractionHandler> buildInteractionHandlers() {
      List<IFaunaInteractionHandler> chain = new ArrayList<>();

      for (Supplier<IFaunaInteractionHandler> first : FIRST_HANDLERS) {
         chain.add(first.get());
      }

      chain.add(new WashingInteractionHandler());
      chain.add(new ShearingInteractionHandler());
      if (this.supportsRiding()) {
         chain.add(new SaddleInteractionHandler());
      }

      chain.addAll(super.buildInteractionHandlers());
      chain.add(new FeedingInteractionHandler());
      chain.add(new SpeciesChannelInteractionHandler());
      this.touchHandler = new TamingInteractionHandler();
      chain.add(this.touchHandler);
      return chain;
   }

   protected void tickHostInteractions() {
      this.touchHandler.tickHolds(this);
   }

   protected void tickHost() {
      if (!this.level().isClientSide()) {
         this.tickRideMilestones();
         this.tickWound();
         if (this.tickCount % 20 == 0) {
            this.refuseOnTheGround();
         }
      }
   }

   private void refuseOnTheGround() {
      if (this.refusedOnTheGround.size() > 32) {
         this.refusedOnTheGround.clear();
      }

      for (ItemEntity item : this.level().getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(3.0))) {
         if (this.isDislikedFood(item.getItem()) && this.refusedOnTheGround.add(item.getUUID()) && item.getOwner() instanceof Player dropper) {
            this.refuse(dropper, item.getItem());
         }
      }
   }

   private void tickRideMilestones() {
      boolean flying = this.isFlying();
      RollComponent roll = (RollComponent)this.componentRegistry.get(RollComponent.class);
      boolean dodging = roll != null && roll.dodging();
      if (this.getControllingPassenger() instanceof Player rider) {
         if (flying && !this.wasFlying) {
            DragonMilestones.reach(rider, "takeoff", this);
         }

         if (dodging && !this.wasDodging) {
            DragonMilestones.reach(rider, "dodge", this);
         }
      }

      this.wasFlying = flying;
      this.wasDodging = dodging;
   }

   @org.jetbrains.annotations.Nullable
   private PartWounds.Wound wound() {
      return PartWounds.of(this.speciesId());
   }

   public boolean isGroundedByWound() {
      return (Boolean)this.entityData.get(DATA_WOUND_GROUNDED);
   }

   public boolean hurtThrough(FaunaPartEntity part, DamageSource source, float amount) {
      boolean hurt = super.hurtThrough(part, source, amount);
      if (hurt && !this.level().isClientSide() && !this.isGroundedByWound()) {
         PartWounds.Wound wound = this.wound();
         if (wound != null && part.partName.equals(wound.part())) {
            this.woundDamage += amount;
            if (this.woundDamage >= wound.limit()) {
               this.woundGroundedTicks = wound.groundedTicks();
               this.entityData.set(DATA_WOUND_GROUNDED, true);
               this.tellWound(wound, "lame");
            }

            return hurt;
         } else {
            return hurt;
         }
      } else {
         return hurt;
      }
   }

   private void tickWound() {
      if (this.isGroundedByWound()) {
         if (--this.woundGroundedTicks <= 0) {
            this.woundDamage = 0.0F;
            this.entityData.set(DATA_WOUND_GROUNDED, false);
            PartWounds.Wound wound = this.wound();
            if (wound != null) {
               this.tellWound(wound, "mended");
            }
         }
      } else if (this.woundDamage > 0.0F) {
         PartWounds.Wound wound = this.wound();
         this.woundDamage = wound == null ? 0.0F : Math.max(0.0F, this.woundDamage - wound.mendPerTick());
      }
   }

   private void tellWound(PartWounds.Wound wound, String state) {
      Component line = Component.translatable("book.dominanceambitionbookofdragons.strip." + wound.line() + "." + state, new Object[]{this.getDisplayName()});
      Player told = this.getControllingPassenger() instanceof Player rider ? rider : null;
      if (told != null) {
         Strip.say(told, line);
      }

      if (this.getOwner() instanceof Player owner && owner != told) {
         Strip.say(owner, line);
      }
   }

   public void saveTag(CompoundTag tag) {
      super.saveTag(tag);
      tag.putFloat("WoundDamage", this.woundDamage);
      tag.putInt("WoundGroundedTicks", this.isGroundedByWound() ? this.woundGroundedTicks : 0);
   }

   public void loadTag(CompoundTag tag) {
      super.loadTag(tag);
      this.woundDamage = tag.getFloatOr("WoundDamage", 0.0F);
      this.woundGroundedTicks = tag.getIntOr("WoundGroundedTicks", 0);
      this.entityData.set(DATA_WOUND_GROUNDED, this.woundGroundedTicks > 0);
   }

   public boolean isParalysed() {
      return Paralysis.is(this);
   }

   public void applyMove(@org.jetbrains.annotations.Nullable MoveIntent intent) {
      super.applyMove(this.isParalysed() ? null : intent);
   }

   public boolean isModeAvailable(LocomotionMode mode) {
      if (mode == LocomotionMode.FLY && this.isParalysed() && !this.isFlying()) {
         return false;
      } else {
         return mode == LocomotionMode.FLY && this.isGroundedByWound() ? false : super.isModeAvailable(mode);
      }
   }

   protected boolean heldStill() {
      return this.isParalysed();
   }

   public boolean strike(UUID targetId) {
      return !this.isParalysed() && super.strike(targetId);
   }

   public boolean hop(double rise) {
      return !this.isParalysed() && super.hop(rise);
   }

   protected boolean canCall() {
      return super.canCall() && !this.isParalysed();
   }

   public void holdTrigger(boolean pressed) {
      if (!pressed || !this.isParalysed()) {
         super.holdTrigger(pressed);
         if (pressed && !this.level().isClientSide() && this.getControllingPassenger() instanceof Player rider) {
            DragonMilestones.reach(rider, "breath", this);
         }
      }
   }

   public int touchHold(UUID courter) {
      return this.touchHandler.holdFor(courter);
   }

   public void startEating(ItemEntity foodItem) {
      ((FeedingComponent)this.componentRegistry.get(FeedingComponent.class)).startEating(foodItem);
   }

   public void startEatingCarried() {
      ((FeedingComponent)this.componentRegistry.get(FeedingComponent.class)).startEatingCarried();
   }

   public boolean isEating() {
      return ((FeedingComponent)this.componentRegistry.get(FeedingComponent.class)).isEating();
   }

   protected void defineData(SyncedDataSink data) {
      super.defineData(data);
      data.define(DATA_AWAITING_TAMING_RITUAL, false);
      data.define(DATA_TAMING_RITUAL_TIMER, 0);
      data.define(DATA_TAMING_RITUAL_COMPLETED, false);
      data.define(DATA_SHEARING_COOLDOWN_TICKS, 0);
      data.define(DATA_HAS_CHEST, false);
      data.define(DATA_IS_SADDLED, false);
      data.define(DATA_WOUND_GROUNDED, false);
      data.define(DATA_PAINT, -1);
   }

   public int paint() {
      return (Integer)this.entityData.get(DATA_PAINT);
   }

   public void setPaint(int rgb) {
      this.entityData.set(DATA_PAINT, rgb < 0 ? -1 : rgb & 16777215);
   }

   public boolean requiresCustomPersistence() {
      PaintComponent paint = this.componentRegistry == null ? null : (PaintComponent)this.componentRegistry.get(PaintComponent.class);
      return super.requiresCustomPersistence() || paint != null && paint.keeps();
   }

   public int getTeamColor() {
      int rgb = this.paint();
      return rgb != -1 && this.getTeam() == null ? rgb : super.getTeamColor();
   }

   public static EntityDataAccessor<Boolean> getHasChestData() {
      return DATA_HAS_CHEST;
   }

   public static EntityDataAccessor<Boolean> getIsSaddledData() {
      return DATA_IS_SADDLED;
   }

   public boolean isSaddled() {
      return (Boolean)this.entityData.get(DATA_IS_SADDLED);
   }

   public void setSaddled(boolean saddled) {
      this.entityData.set(DATA_IS_SADDLED, saddled);
   }

   public boolean hasChest() {
      return (Boolean)this.entityData.get(DATA_HAS_CHEST);
   }

   public void setHasChest(boolean hasChest) {
      this.entityData.set(DATA_HAS_CHEST, hasChest);
   }

   public boolean isSaddleable() {
      return this.supportsRiding() && !this.refusesTack() ? this.isTame() : false;
   }

   public void equipSaddle(@org.jetbrains.annotations.Nullable SoundSource pSource) {
      this.setSaddled(true);
      if (pSource != null) {
         this.level().playSound(null, this, SoundEvents.HORSE_SADDLE.value(), pSource, 0.5F, 1.0F);
      }
   }

   public SimpleContainer getInventory() {
      return ((InventoryComponent)this.componentRegistry.get(InventoryComponent.class)).getInventory();
   }

   public void openGui(Player player) {
      if (player instanceof ServerPlayer serverPlayer) {
         ((InventoryComponent)this.componentRegistry.get(InventoryComponent.class)).openGui(serverPlayer);
      }
   }

   protected void shedTack() {
      ((InventoryComponent)this.componentRegistry.get(InventoryComponent.class)).dropSaddle();
   }

   @Override
   protected void dropEquipment(net.minecraft.server.level.ServerLevel serverLevel) {
      super.dropEquipment(serverLevel);
      ((InventoryComponent)this.componentRegistry.get(InventoryComponent.class)).dropEquipment();
   }

   public InteractionResult mobInteract(Player pPlayer, InteractionHand pHand) {
      ItemStack itemstack = pPlayer.getItemInHand(pHand);
      boolean isOwner = this.getOwnerUUID() != null && pPlayer.getUUID().equals(this.getOwnerUUID());
      if (itemstack.getItem() instanceof BookOfDragonsItem book && this.isTame() && isOwner) {
         return book.interactLivingEntity(itemstack, pPlayer, this, pHand);
      } else {
         return itemstack.getItem() instanceof RattlestaffItem && this.isTame() && isOwner ? InteractionResult.PASS : super.mobInteract(pPlayer, pHand);
      }
   }

   public void notePlace() {
      if (this.level() instanceof ServerLevel server) {
         DragonRegistryData var3 = DragonRegistryData.get(server.getServer());
         if (this.isTame()) {
            var3.moved(this.getUUID(), this.blockPosition(), server.dimension());
         }

         var3.painted().moved(this.getUUID(), this.getX(), this.getY(), this.getZ(), server.dimension().identifier().toString());
      }
   }

   public void setPos(double x, double y, double z) {
      super.setPos(x, y, z);
      if (this.componentRegistry != null && this.level() instanceof ServerLevel server && !server.isPositionEntityTicking(this.blockPosition())) {
         this.notePlace();
      }
   }

   protected void onOwnerChanged(UUID was, @org.jetbrains.annotations.Nullable UUID now) {
      if (now != null && this.level() instanceof ServerLevel server) {
         DragonRegistryData.get(server.getServer()).painted().forget(this.getUUID(), now);
      }

      RegistryComponent registry = (RegistryComponent)this.componentRegistry.get(RegistryComponent.class);
      if (now == null) {
         this.setTamingRitualCompleted(false);
         this.setAwaitingTamingRitual(false);
         ((InventoryComponent)this.componentRegistry.get(InventoryComponent.class)).dropEquipment();
         registry.removeFromRegistry(was);
      } else {
         registry.handedOver(was);
      }
   }

   public void die(DamageSource pDamageSource) {
      IncapacitationComponent incap = (IncapacitationComponent)this.componentRegistry.get(IncapacitationComponent.class);
      if (incap == null || !incap.spares(pDamageSource)) {
         ((RegistryComponent)this.componentRegistry.get(RegistryComponent.class)).removeFromRegistry();
         PaintComponent.of(this).gone();
      }

      super.die(pDamageSource);
   }

   public void remove(RemovalReason pReason) {
      if (pReason == RemovalReason.KILLED || pReason == RemovalReason.DISCARDED) {
         ((RegistryComponent)this.componentRegistry.get(RegistryComponent.class)).removeFromRegistry();
         if (!this.level().isClientSide()) {
            PaintComponent.of(this).gone();
         }
      }

      super.remove(pReason);
   }
}
