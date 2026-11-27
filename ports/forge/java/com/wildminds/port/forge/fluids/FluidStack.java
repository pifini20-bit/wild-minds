package com.wildminds.port.forge.fluids;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/** Forge's FluidStack: a fluid, an amount in millibuckets and an optional tag. */
public class FluidStack {
    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, 0);

    private final Fluid fluid;
    private int amount;
    @Nullable
    private CompoundTag tag;

    public FluidStack(Fluid fluid, int amount) {
        this.fluid = fluid == null ? Fluids.EMPTY : fluid;
        this.amount = amount;
    }

    public FluidStack(Fluid fluid, int amount, @Nullable CompoundTag tag) {
        this(fluid, amount);
        if (tag != null) this.tag = tag.copy();
    }

    public FluidStack(FluidStack stack, int amount) {
        this(stack.getFluid(), amount, stack.tag);
    }

    public final Fluid getFluid() {
        return isEmpty() ? Fluids.EMPTY : this.fluid;
    }

    public final Fluid getRawFluid() {
        return this.fluid;
    }

    public FluidType getFluidType() {
        return FluidType.of(getFluid());
    }

    public boolean isEmpty() {
        return this.amount <= 0 || this.fluid == Fluids.EMPTY;
    }

    public int getAmount() {
        return isEmpty() ? 0 : this.amount;
    }

    public void setAmount(int amount) {
        if (this == EMPTY) throw new IllegalStateException("Can't modify the empty stack.");
        this.amount = amount;
    }

    public void grow(int amount) {
        setAmount(this.amount + amount);
    }

    public void shrink(int amount) {
        setAmount(this.amount - amount);
    }

    public boolean hasTag() {
        return this.tag != null;
    }

    @Nullable
    public CompoundTag getTag() {
        return this.tag;
    }

    public void setTag(@Nullable CompoundTag tag) {
        if (this == EMPTY) throw new IllegalStateException("Can't modify the empty stack.");
        this.tag = tag;
    }

    public CompoundTag getOrCreateTag() {
        if (this.tag == null) setTag(new CompoundTag());
        return this.tag;
    }

    @Nullable
    public CompoundTag getChildTag(String key) {
        return this.tag == null ? null : this.tag.getCompound(key).orElse(null);
    }

    public CompoundTag getOrCreateChildTag(String key) {
        CompoundTag root = getOrCreateTag();
        if (!root.contains(key)) root.put(key, new CompoundTag());
        return root.getCompoundOrEmpty(key);
    }

    public void removeChildTag(String key) {
        if (this.tag != null) this.tag.remove(key);
    }

    public Component getDisplayName() {
        return getFluidType().getDescription(this);
    }

    public String getTranslationKey() {
        return getFluidType().getDescriptionId(this);
    }

    public FluidStack copy() {
        return isEmpty() ? EMPTY : new FluidStack(getFluid(), this.amount, this.tag);
    }

    public boolean isFluidEqual(FluidStack other) {
        return getFluid() == other.getFluid() && Objects.equals(this.tag, other.tag);
    }

    public boolean isFluidEqual(net.minecraft.world.item.ItemStack other) {
        return FluidUtil.getFluidContained(other).map(this::isFluidEqual).orElse(false);
    }

    public boolean isFluidStackIdentical(FluidStack other) {
        return isFluidEqual(other) && this.amount == other.amount;
    }

    public boolean containsFluid(FluidStack other) {
        return isFluidEqual(other) && this.amount >= other.amount;
    }

    public static boolean areFluidStackTagsEqual(FluidStack a, FluidStack b) {
        return Objects.equals(a.tag, b.tag);
    }

    // ---- NBT and network, in Forge's format ----

    public static FluidStack loadFluidStackFromNBT(@Nullable CompoundTag nbt) {
        if (nbt == null) return EMPTY;
        String name = nbt.getStringOr("FluidName", "");
        Identifier id = Identifier.tryParse(name);
        if (id == null || !BuiltInRegistries.FLUID.containsKey(id)) return EMPTY;
        Fluid fluid = BuiltInRegistries.FLUID.getValue(id);
        FluidStack stack = new FluidStack(fluid, nbt.getIntOr("Amount", 0));
        nbt.getCompound("Tag").ifPresent(t -> stack.tag = t);
        return stack;
    }

    public CompoundTag writeToNBT(CompoundTag nbt) {
        nbt.putString("FluidName", BuiltInRegistries.FLUID.getKey(getFluid()).toString());
        nbt.putInt("Amount", getAmount());
        if (this.tag != null) nbt.put("Tag", this.tag);
        return nbt;
    }

    public void writeToPacket(FriendlyByteBuf buf) {
        buf.writeBoolean(!isEmpty());
        if (isEmpty()) return;
        buf.writeIdentifier(BuiltInRegistries.FLUID.getKey(getFluid()));
        buf.writeVarInt(getAmount());
        buf.writeNbt(this.tag);
    }

    public static FluidStack readFromPacket(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) return EMPTY;
        Fluid fluid = BuiltInRegistries.FLUID.getValue(buf.readIdentifier());
        int amount = buf.readVarInt();
        CompoundTag tag = buf.readNbt();
        return new FluidStack(fluid, amount, tag);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof FluidStack other && isFluidEqual(other);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getFluid(), this.tag);
    }

    @Override
    public String toString() {
        return getAmount() + " " + BuiltInRegistries.FLUID.getKey(getFluid());
    }
}
