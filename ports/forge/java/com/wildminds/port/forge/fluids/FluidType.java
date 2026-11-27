package com.wildminds.port.forge.fluids;

import com.wildminds.port.forge.client.extensions.common.IClientFluidTypeExtensions;
import com.wildminds.port.forge.common.SoundAction;
import com.wildminds.port.forge.common.SoundActions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathType;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Forge's FluidType: the shared properties of a fluid's still and flowing forms. 26.2 fluids have none, so each fluid
 * is mapped to its type when it is made ({@link #bind}), and water and lava get Forge's two vanilla types.
 */
public class FluidType {
    public static final int BUCKET_VOLUME = 1000;
    private static final Map<Fluid, FluidType> BY_FLUID = new IdentityHashMap<>();

    private final String descriptionId;
    private final double motionScale;
    private final boolean canPushEntity, canSwim, canDrown, canExtinguish, canConvertToSource, supportsBoating, canHydrate;
    private final float fallDistanceModifier;
    @Nullable private final PathType pathType, adjacentPathType;
    private final Map<SoundAction, SoundEvent> sounds;
    private final int lightLevel, density, temperature, viscosity;
    private final Rarity rarity;
    @Nullable private IClientFluidTypeExtensions client;

    public FluidType(Properties properties) {
        this.descriptionId = properties.descriptionId;
        this.motionScale = properties.motionScale;
        this.canPushEntity = properties.canPushEntity;
        this.canSwim = properties.canSwim;
        this.canDrown = properties.canDrown;
        this.fallDistanceModifier = properties.fallDistanceModifier;
        this.canExtinguish = properties.canExtinguish;
        this.canConvertToSource = properties.canConvertToSource;
        this.supportsBoating = properties.supportsBoating;
        this.pathType = properties.pathType;
        this.adjacentPathType = properties.adjacentPathType;
        this.sounds = Map.copyOf(properties.sounds);
        this.canHydrate = properties.canHydrate;
        this.lightLevel = properties.lightLevel;
        this.density = properties.density;
        this.temperature = properties.temperature;
        this.viscosity = properties.viscosity;
        this.rarity = properties.rarity;
        initializeClient(ext -> this.client = ext);
    }

    // ---- fluid <-> type ----

    public static final FluidType EMPTY = new FluidType(Properties.create().descriptionId("block.minecraft.air").motionScale(1)
            .canPushEntity(false).canSwim(false).canDrown(false).fallDistanceModifier(1F).pathType(null).adjacentPathType(null)
            .density(0).temperature(0).viscosity(0));
    public static final FluidType WATER = new FluidType(Properties.create().descriptionId("block.minecraft.water")
            .fallDistanceModifier(0F).canExtinguish(true).canConvertToSource(true).supportsBoating(true).canHydrate(true)
            .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
            .sound(SoundActions.FLUID_VAPORIZE, SoundEvents.FIRE_EXTINGUISH));
    public static final FluidType LAVA = new FluidType(Properties.create().descriptionId("block.minecraft.lava").canSwim(false)
            .canDrown(false).pathType(PathType.LAVA).adjacentPathType(null).sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
            .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA).lightLevel(15).density(3000).viscosity(6000).temperature(1300));

    static {
        bind(Fluids.EMPTY, EMPTY);
        bind(Fluids.WATER, WATER);
        bind(Fluids.FLOWING_WATER, WATER);
        bind(Fluids.LAVA, LAVA);
        bind(Fluids.FLOWING_LAVA, LAVA);
    }

    public static synchronized void bind(Fluid fluid, FluidType type) {
        BY_FLUID.put(fluid, type);
    }

    /** The type of a fluid (Forge's {@code Fluid.getFluidType()}); EMPTY when none is bound. */
    public static synchronized FluidType of(Fluid fluid) {
        if (fluid instanceof ForgeFlowingFluid f) return f.getFluidType();
        if (fluid instanceof FluidTypeProvider p) return p.getFluidType();
        FluidType type = BY_FLUID.get(fluid);
        return type != null ? type : EMPTY;
    }

    /** Implemented by fluids that know their type themselves. */
    public interface FluidTypeProvider {
        FluidType getFluidType();
    }

    // ---- properties ----

    public Component getDescription() {
        return Component.translatable(getDescriptionId());
    }

    public Component getDescription(FluidStack stack) {
        return Component.translatable(getDescriptionId(stack));
    }

    public String getDescriptionId() {
        return this.descriptionId;
    }

    public String getDescriptionId(FluidStack stack) {
        return getDescriptionId();
    }

    public double motionScale(net.minecraft.world.entity.Entity entity) { return this.motionScale; }
    public boolean canPushEntity(net.minecraft.world.entity.Entity entity) { return this.canPushEntity; }
    public boolean canSwim(net.minecraft.world.entity.Entity entity) { return this.canSwim; }
    public float getFallDistanceModifier(net.minecraft.world.entity.Entity entity) { return this.fallDistanceModifier; }
    public boolean canExtinguish(net.minecraft.world.entity.Entity entity) { return this.canExtinguish; }
    public boolean canDrownIn(net.minecraft.world.entity.LivingEntity entity) { return this.canDrown; }
    public boolean supportsBoating(net.minecraft.world.entity.Entity boat) { return this.supportsBoating; }
    public boolean canConvertToSource(FluidState state, net.minecraft.world.level.LevelReader reader, BlockPos pos) { return this.canConvertToSource; }
    public boolean canConvertToSource(FluidStack stack) { return this.canConvertToSource; }
    public boolean canHydrate(net.minecraft.world.entity.Entity entity) { return this.canHydrate; }
    @Nullable public PathType getBlockPathType(FluidState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, @Nullable net.minecraft.world.entity.Mob mob, boolean canFluidLog) { return this.pathType; }
    @Nullable public PathType getAdjacentBlockPathType(FluidState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, @Nullable net.minecraft.world.entity.Mob mob, PathType original) { return this.adjacentPathType; }

    @Nullable
    public SoundEvent getSound(SoundAction action) {
        return this.sounds.get(action);
    }

    @Nullable
    public SoundEvent getSound(FluidStack stack, SoundAction action) {
        return getSound(action);
    }

    @Nullable
    public SoundEvent getSound(@Nullable net.minecraft.world.entity.player.Player player, net.minecraft.world.level.BlockGetter getter, BlockPos pos, SoundAction action) {
        return getSound(action);
    }

    public int getLightLevel() { return this.lightLevel; }
    public int getLightLevel(FluidStack stack) { return getLightLevel(); }
    public int getLightLevel(FluidState state, BlockAndTintGetter getter, BlockPos pos) { return getLightLevel(); }
    public int getDensity() { return this.density; }
    public int getDensity(FluidStack stack) { return getDensity(); }
    public int getTemperature() { return this.temperature; }
    public int getTemperature(FluidStack stack) { return getTemperature(); }
    public int getViscosity() { return this.viscosity; }
    public int getViscosity(FluidStack stack) { return getViscosity(); }
    public Rarity getRarity() { return this.rarity; }
    public Rarity getRarity(FluidStack stack) { return getRarity(); }
    public boolean isLighterThanAir() { return this.density <= 0; }
    public boolean isAir() { return this == EMPTY; }
    public boolean isVanilla() { return this == WATER || this == LAVA || this == EMPTY; }

    public ItemStack getBucket(FluidStack stack) {
        return new ItemStack(stack.getFluid().getBucket());
    }

    /** Client properties (colour, textures); filled by subclasses, read by the client half of the port. */
    public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
    }

    @Nullable
    public IClientFluidTypeExtensions clientExtensions() {
        return this.client;
    }

    @Override
    public String toString() {
        return "FluidType[" + this.descriptionId + "]";
    }

    public static final class Properties {
        private String descriptionId;
        private double motionScale = 0.014D;
        private boolean canPushEntity = true, canSwim = true, canDrown = true, canExtinguish, canConvertToSource, supportsBoating, canHydrate;
        private float fallDistanceModifier = 0.5F;
        @Nullable private PathType pathType = PathType.WATER, adjacentPathType = PathType.WATER_BORDER;
        private final Map<SoundAction, SoundEvent> sounds = new HashMap<>();
        private int lightLevel, density = 1000, temperature = 300, viscosity = 1000;
        private Rarity rarity = Rarity.COMMON;

        private Properties() {}

        public static Properties create() { return new Properties(); }
        public Properties descriptionId(String id) { this.descriptionId = id; return this; }
        public Properties motionScale(double v) { this.motionScale = v; return this; }
        public Properties canPushEntity(boolean v) { this.canPushEntity = v; return this; }
        public Properties canSwim(boolean v) { this.canSwim = v; return this; }
        public Properties canDrown(boolean v) { this.canDrown = v; return this; }
        public Properties fallDistanceModifier(float v) { this.fallDistanceModifier = v; return this; }
        public Properties canExtinguish(boolean v) { this.canExtinguish = v; return this; }
        public Properties canConvertToSource(boolean v) { this.canConvertToSource = v; return this; }
        public Properties supportsBoating(boolean v) { this.supportsBoating = v; return this; }
        public Properties pathType(@Nullable PathType v) { this.pathType = v; return this; }
        public Properties adjacentPathType(@Nullable PathType v) { this.adjacentPathType = v; return this; }
        public Properties sound(SoundAction action, SoundEvent sound) { this.sounds.put(action, sound); return this; }
        public Properties canHydrate(boolean v) { this.canHydrate = v; return this; }
        public Properties lightLevel(int v) { this.lightLevel = v; return this; }
        public Properties density(int v) { this.density = v; return this; }
        public Properties temperature(int v) { this.temperature = v; return this; }
        public Properties viscosity(int v) { this.viscosity = v; return this; }
        public Properties rarity(Rarity v) { this.rarity = v; return this; }
    }
}
