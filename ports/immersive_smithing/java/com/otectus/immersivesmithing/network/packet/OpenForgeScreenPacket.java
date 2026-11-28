package com.otectus.immersivesmithing.network.packet;

import com.otectus.immersivesmithing.port.Port;
import com.otectus.immersivesmithing.client.ClientPacketHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import com.otectus.immersivesmithing.port.Dist;
import com.otectus.immersivesmithing.port.DistExecutor;
import com.otectus.immersivesmithing.port.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

/**
 * Opens the forge's pattern book: every recipe of the forge's metal, each flagged with what keeps it from being made now
 * (shown dimmed with that reason), complete ingredient alternatives, the plan already pinned, and cast outputs. Molten units
 * are the free ones (a committed job's reservation excluded). Protocol 6.
 */
public record OpenForgeScreenPacket(int sessionId, BlockPos pos, Component familyName, int moltenUnits,
                                    @org.jetbrains.annotations.Nullable Identifier plan, List<Entry> entries, List<CastOption> castOptions) {

    public static final int AFFORDABLE = 1;
    public static final int HAS_COMPONENTS = 2;
    public static final int ALLOWED = 4;

    /** One offered recipe. Choosable when every flag is set; otherwise {@code reason} says why not. */
    public record Entry(Identifier recipeId, ItemStack result, int metalUnits, List<ItemStack> auxiliary, int flags,
                        int shortfall, Component reason, List<List<ItemStack>> alternatives, boolean upgrade) {
        public Entry(Identifier recipeId, ItemStack result, int metalUnits, List<ItemStack> auxiliary, int flags,
                     int shortfall, Component reason) {
            this(recipeId, result, metalUnits, auxiliary, flags, shortfall, reason, auxiliary.stream().map(List::of).toList(), false);
        }

        public ItemStack displayAuxiliary(int index, long second) {
            List<ItemStack> choices = index < alternatives.size() ? alternatives.get(index) : List.of();
            return choices.isEmpty() ? auxiliary.get(index) : choices.get(Math.floorMod(second, choices.size()));
        }

        public Component componentNames(int index) {
            var name = Component.empty();
            List<ItemStack> choices = index < alternatives.size() ? alternatives.get(index) : List.of(auxiliary.get(index));
            for (ItemStack choice : choices) {
                if (!name.getString().isEmpty()) name.append(" / ");
                name.append(choice.getHoverName());
            }
            return name;
        }
        public boolean selectable() {
            return flags == (AFFORDABLE | HAS_COMPONENTS | ALLOWED);
        }

        public boolean affordable() {
            return (flags & AFFORDABLE) != 0;
        }
    }

    /** A cast output: the item, the units one costs, and how many the smith can cast right now (metal and inventory room). */
    public record CastOption(ItemStack item, int unitsEach, int max) {}

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(sessionId);
        buf.writeBlockPos(pos);
        Port.writeComponent(buf, familyName);
        buf.writeVarInt(moltenUnits);
        buf.writeBoolean(plan != null);
        if (plan != null) buf.writeIdentifier(plan);
        writeEntries(buf, entries);
        writeCastOptions(buf, castOptions);
    }

    public static OpenForgeScreenPacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        BlockPos pos = buf.readBlockPos();
        Component name = Port.readComponent(buf);
        int molten = buf.readVarInt();
        Identifier plan = buf.readBoolean() ? buf.readIdentifier() : null;
        List<Entry> entries = readEntries(buf);
        List<CastOption> casts = readCastOptions(buf);
        return new OpenForgeScreenPacket(id, pos, name, molten, plan, entries, casts);
    }

    static void writeEntries(FriendlyByteBuf buf, List<Entry> entries) {
        buf.writeCollection(entries, (b, e) -> {
            b.writeIdentifier(e.recipeId());
            Port.writeItem(b, e.result());
            b.writeVarInt(e.metalUnits());
            b.writeCollection(e.auxiliary(), (o, st) -> Port.writeItem(o, st));
            b.writeByte(e.flags());
            b.writeVarInt(e.shortfall());
            Port.writeComponent(b, e.reason());
            b.writeCollection(e.alternatives(), (out, choices) -> out.writeCollection(choices, (o, st) -> Port.writeItem(o, st)));
            b.writeBoolean(e.upgrade());
        });
    }

    static List<Entry> readEntries(FriendlyByteBuf buf) {
        return buf.readList(b -> new Entry(b.readIdentifier(), Port.readItem(b), b.readVarInt(), b.readList(Port::readItem),
                b.readByte(), b.readVarInt(), Port.readComponent(b), b.readList(in -> in.readList(Port::readItem)), b.readBoolean()));
    }

    static void writeCastOptions(FriendlyByteBuf buf, List<CastOption> options) {
        buf.writeCollection(options, (b, o) -> {
            Port.writeItem(b, o.item());
            b.writeVarInt(o.unitsEach());
            b.writeVarInt(o.max());
        });
    }

    static List<CastOption> readCastOptions(FriendlyByteBuf buf) {
        return buf.readList(b -> new CastOption(Port.readItem(b), b.readVarInt(), b.readVarInt()));
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.openForge(this));
    }
}
