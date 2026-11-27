package com.wildminds.smithing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * A smeltery: its controller, set in the bottom row of a wall of seared bricks around a hollow (up to seven by seven
 * inside, and eight high) with a seared floor; seared tanks in its walls hold the lava it burns, and seared drains let
 * the metal out (a faucet on a drain pours it into a casting table or basin below). What is put in it (one thing to a
 * slot, a slot for each block of the hollow) melts, slower the hotter its metal melts; the metals pool inside, the
 * first of them at the bottom, which is what pours first; and what goes into an alloy (copper and gold, iron and coal,
 * ancient debris and gold...) alloys as it is there. The pool and what is melting show inside it.
 */
public class Smeltery extends SmithyEntity implements net.minecraft.world.Container {
   private record Slot(ItemStack item, int progress) {
      static final Codec<Slot> CODEC = RecordCodecBuilder.create(i -> i.group(
         ItemStack.CODEC.fieldOf("item").forGetter(Slot::item),
         Codec.INT.fieldOf("progress").forGetter(Slot::progress)
      ).apply(i, Slot::new));
   }

   private record Pool(String id, int mb) {
      static final Codec<Pool> CODEC = RecordCodecBuilder.create(i -> i.group(
         Codec.STRING.fieldOf("id").forGetter(Pool::id),
         Codec.INT.fieldOf("mb").forGetter(Pool::mb)
      ).apply(i, Pool::new));
   }

   static final int MAX_INSIDE = 7;
   static final int MAX_HIGH = 8;
   /** Of each metal, a block's worth for each block of the hollow. */
   static final int PER_BLOCK = Molten.BLOCK;

   /** What melts at once, at most (a slot for each block of its hollow, up to this). */
   public static final int SLOTS = 21;
   private final net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.withSize(SLOTS, ItemStack.EMPTY);
   private final int[] progress = new int[SLOTS];
   /** The molten metals, the bottom first. */
   final LinkedHashMap<Molten, Integer> pool = new LinkedHashMap<>();
   // the structure, as last looked at (not saved: looked at afresh)
   boolean formed;
   private @Nullable String why;
   private int minX;
   private int minZ;
   private int y0;
   private int w;
   private int d;
   private int h;
   private final List<BlockPos> tanks = new ArrayList<>();
   private final List<BlockPos> drains = new ArrayList<>();
   private long nextCheck;
   private boolean dirty = true;

   public Smeltery(BlockPos pos, BlockState state) {
      super(pos, state);
   }

   // ---- saved

   @Override
   protected void saveAdditional(ValueOutput out) {
      super.saveAdditional(out);
      List<Slot> saved = new ArrayList<>();
      for (int i = 0; i < SLOTS; i++) {
         saved.add(new Slot(this.items.get(i), this.progress[i]));
      }

      out.store("slots", Slot.CODEC.listOf(), saved);
      List<Pool> pools = new ArrayList<>();
      this.pool.forEach((m, mb) -> pools.add(new Pool(m.id, mb)));
      out.store("pool", Pool.CODEC.listOf(), pools);
   }

   @Override
   protected void loadAdditional(ValueInput in) {
      super.loadAdditional(in);
      List<Slot> saved = in.read("slots", Slot.CODEC.listOf()).orElse(List.of());
      for (int i = 0; i < SLOTS; i++) {
         this.items.set(i, i < saved.size() ? saved.get(i).item() : ItemStack.EMPTY);
         this.progress[i] = i < saved.size() ? saved.get(i).progress() : 0;
      }
      this.pool.clear();
      for (Pool p : in.read("pool", Pool.CODEC.listOf()).orElse(List.of())) {
         Molten m = Molten.of(p.id());
         if (m != null && p.mb() > 0) {
            this.pool.merge(m, p.mb(), Integer::sum);
         }
      }

      this.dirty = true;
   }

   // ---- its walls

   /** What a smeltery may be walled and floored with (a block tag: data packs and other mods can add to it). */
   static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> WALLS = net.minecraft.tags.TagKey.create(
      net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.Identifier.fromNamespaceAndPath("wildminds", "smeltery_walls"));

   static boolean seared(BlockState s) {
      Smithy k = Smithy.of(s);
      return s.is(WALLS) || k == Smithy.CONTROLLER || k == Smithy.TANK || k == Smithy.DRAIN;
   }

   /** Looks at its walls afresh: whether it is whole, how big inside, where its tanks and drains are. */
   void check(ServerLevel level) {
      boolean was = this.formed;
      this.formed = false;
      this.tanks.clear();
      this.drains.clear();
      Direction facing = this.getBlockState().getValue(SmithyBlock.FACING);
      BlockPos in = this.worldPosition.relative(facing.getOpposite());
      this.why = null;
      if (!level.getBlockState(in).isAir()) {
         this.why = "smithing.wildminds.smeltery.not_hollow";
         this.after(level, was);
         return;
      }

      int x0 = in.getX();
      int x1 = in.getX();
      int z0 = in.getZ();
      int z1 = in.getZ();
      int y = in.getY();
      while (x1 - x0 < MAX_INSIDE - 1 && level.getBlockState(new BlockPos(x0 - 1, y, in.getZ())).isAir()) {
         x0--;
      }

      while (x1 - x0 < MAX_INSIDE - 1 && level.getBlockState(new BlockPos(x1 + 1, y, in.getZ())).isAir()) {
         x1++;
      }

      while (z1 - z0 < MAX_INSIDE - 1 && level.getBlockState(new BlockPos(in.getX(), y, z0 - 1)).isAir()) {
         z0--;
      }

      while (z1 - z0 < MAX_INSIDE - 1 && level.getBlockState(new BlockPos(in.getX(), y, z1 + 1)).isAir()) {
         z1++;
      }

      // the floor
      for (int x = x0; x <= x1; x++) {
         for (int z = z0; z <= z1; z++) {
            if (!seared(level.getBlockState(new BlockPos(x, y - 1, z)))) {
               this.why = "smithing.wildminds.smeltery.floor";
               this.after(level, was);
               return;
            }
         }
      }

      int high = 0;
      List<BlockPos> tanks = new ArrayList<>();
      List<BlockPos> drains = new ArrayList<>();
      for (int k = 0; k < MAX_HIGH; k++) {
         int ly = y + k;
         if (!layer(level, x0, x1, z0, z1, ly, tanks, drains)) {
            break;
         }

         high++;
      }

      if (high == 0) {
         this.why = "smithing.wildminds.smeltery.wall";
         this.after(level, was);
         return;
      }

      this.formed = true;
      this.minX = x0;
      this.minZ = z0;
      this.y0 = y;
      this.w = x1 - x0 + 1;
      this.d = z1 - z0 + 1;
      this.h = high;
      this.tanks.addAll(tanks);
      this.drains.addAll(drains);
      for (BlockPos p : drains) {
         if (level.getBlockEntity(p) instanceof SearedDrain drain) {
            drain.controller = this.worldPosition;
         }
      }

      if (tanks.isEmpty()) {
         this.why = "smithing.wildminds.smeltery.no_tank";
      }

      this.after(level, was);
   }

   private void after(ServerLevel level, boolean was) {
      if (was != this.formed) {
         this.dirty = true;
         level.playSound(null, this.worldPosition, this.formed ? SoundEvents.FIRECHARGE_USE : SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.6F, 1.0F);
      }
   }

   /** Whether the layer at {@code y} is hollow inside and walled all round (its tanks and drains noted). */
   private static boolean layer(ServerLevel level, int x0, int x1, int z0, int z1, int y, List<BlockPos> tanks, List<BlockPos> drains) {
      for (int x = x0; x <= x1; x++) {
         for (int z = z0; z <= z1; z++) {
            if (!level.getBlockState(new BlockPos(x, y, z)).isAir()) {
               return false;
            }
         }
      }

      List<BlockPos> ring = new ArrayList<>();
      for (int x = x0; x <= x1; x++) {
         ring.add(new BlockPos(x, y, z0 - 1));
         ring.add(new BlockPos(x, y, z1 + 1));
      }

      for (int z = z0; z <= z1; z++) {
         ring.add(new BlockPos(x0 - 1, y, z));
         ring.add(new BlockPos(x1 + 1, y, z));
      }

      List<BlockPos> t = new ArrayList<>();
      List<BlockPos> dr = new ArrayList<>();
      for (BlockPos p : ring) {
         BlockState s = level.getBlockState(p);
         if (!seared(s)) {
            return false;
         }

         Smithy k = Smithy.of(s);
         if (k == Smithy.TANK) {
            t.add(p);
         } else if (k == Smithy.DRAIN) {
            dr.add(p);
         }
      }

      tanks.addAll(t);
      drains.addAll(dr);
      return true;
   }

   int volume() {
      return this.formed ? this.w * this.d * this.h : 0;
   }

   int capacity() {
      return this.volume() * PER_BLOCK;
   }

   int held() {
      int n = 0;
      for (int mb : this.pool.values()) {
         n += mb;
      }

      return n;
   }

   int lava(ServerLevel level) {
      int n = 0;
      for (BlockPos p : this.tanks) {
         if (level.getBlockEntity(p) instanceof SearedTank t) {
            n += t.lava;
         }
      }

      return n;
   }

   private boolean burn(ServerLevel level) {
      for (BlockPos p : this.tanks) {
         if (level.getBlockEntity(p) instanceof SearedTank t && t.lava > 0) {
            t.take(level, 1);
            return true;
         }
      }

      return false;
   }

   // ---- at work

   @Override
   void tick(ServerLevel level) {
      long now = level.getGameTime();
      if (now >= this.nextCheck) {
         this.nextCheck = now + 40L;
         this.check(level);
      }

      boolean melting = false;
      if (this.formed && !this.isEmpty()) {
         boolean fuel = this.lava(level) > 0;
         if (fuel) {
            for (int i = 0; i < Math.min(SLOTS, this.volume()); i++) {
               ItemStack s = this.items.get(i);
               Molten.Melt melt = s.isEmpty() ? null : Molten.melt(s);
               if (melt == null) {
                  continue;
               }

               melting = true;
               int need = melt.into().meltTicks(melt.mb());
               if (this.progress[i] < need) {
                  this.progress[i]++;
               } else if (this.held() + melt.mb() <= this.capacity()) {
                  // melted, into the pool
                  this.pool.merge(melt.into(), melt.mb(), Integer::sum);
                  this.items.set(i, ItemStack.EMPTY);
                  this.progress[i] = 0;
                  this.dirty = true;
                  level.playSound(null, this.worldPosition, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.5F, 0.8F + level.getRandom().nextFloat() * 0.4F);
               }
            }

            if (melting && now % 2L == 0L) {
               this.burn(level);
            }
         }
      }

      if (this.formed && now % 10L == 0L && this.alloy()) {
         this.dirty = true;
      }

      BlockState state = this.getBlockState();
      if (state.getValue(SmithyBlock.LIT) != melting && now % 10L == 0L) {
         level.setBlock(this.worldPosition, state.setValue(SmithyBlock.LIT, melting), 3);
      }

      if (melting && now % 8L == 0L) {
         level.sendParticles(ParticleTypes.LAVA, this.minX + this.w / 2.0, this.y0 + 0.2, this.minZ + this.d / 2.0, 1, this.w / 4.0, 0.0, this.d / 4.0,
            0.0);
      }

      if (this.dirty || now % 40L == 0L) {
         this.dirty = false;
         this.setChanged();
         this.show(level);
      }
   }

   /** What alloys as it is there; true if anything did. */
   private boolean alloy() {
      boolean any = false;
      for (Molten.Alloy a : Molten.ALLOYS) {
         int times = 4;
         for (Map.Entry<Molten, Integer> e : a.of().entrySet()) {
            times = Math.min(times, this.pool.getOrDefault(e.getKey(), 0) / e.getValue());
         }

         if (times <= 0) {
            continue;
         }

         for (Map.Entry<Molten, Integer> e : a.of().entrySet()) {
            this.pool.merge(e.getKey(), -e.getValue() * times, Integer::sum);
         }

         this.pool.merge(a.makes(), a.mb() * times, Integer::sum);
         any = true;
      }

      this.pool.values().removeIf(mb -> mb <= 0);
      return any;
   }

   /** The metal that pours first (at the bottom), or null. */
   @Nullable Molten bottom() {
      return this.pool.isEmpty() ? null : this.pool.keySet().iterator().next();
   }

   /** Takes up to {@code mb} of {@code m} out; how much was taken. */
   int drain(Molten m, int mb) {
      int have = this.pool.getOrDefault(m, 0);
      int took = Math.min(have, mb);
      if (took > 0) {
         if (have - took <= 0) {
            this.pool.remove(m);
         } else {
            this.pool.put(m, have - took);
         }

         this.dirty = true;
      }

      return took;
   }

   /** Puts {@code mb} of {@code m} in (as far as there is room); how much went in. */
   int fill(Molten m, int mb) {
      int room = Math.max(0, this.capacity() - this.held());
      int put = Math.min(room, mb);
      if (put > 0) {
         this.pool.merge(m, put, Integer::sum);
         this.dirty = true;
      }

      return put;
   }

   // ---- used

   @Override
   boolean claims(ItemStack stack, Player player) {
      return true;
   }

   @Override
   boolean use(ServerLevel level, Player player, InteractionHand hand, ItemStack stack, BlockHitResult hit) {
      this.check(level);
      if (stack.getItem() instanceof Tongs) {
         // a workpiece, melted back down
         Workpiece piece = Tongs.piece(stack);
         if (piece == null || piece.molten() == null) {
            return false;
         }

         if (!this.formed) {
            tell(player, Component.translatable(this.why == null ? "smithing.wildminds.smeltery.not_whole" : this.why).withStyle(ChatFormatting.RED));
            return true;
         }

         int mb = piece.units() * Molten.INGOT;
         if (this.capacity() - this.held() < mb) {
            tell(player, "smithing.wildminds.smeltery.full");
            return true;
         }

         this.fill(piece.molten(), mb);
         Tongs.set(stack, null, level.getGameTime());
         level.playSound(null, this.worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.2F);
         tell(player, "smithing.wildminds.smeltery.recycled", piece.molten().named());
         this.changed();
         return true;
      }

      // buckets: molten metal taken out, or poured in
      Molten inBucket = Smithing.inBucket(stack);
      if (stack.is(net.minecraft.world.item.Items.BUCKET) || inBucket != null) {
         if (!this.formed) {
            tell(player, Component.translatable(this.why == null ? "smithing.wildminds.smeltery.not_whole" : this.why).withStyle(ChatFormatting.RED));
            return true;
         }

         if (inBucket != null) {
            if (this.capacity() - this.held() < 1000) {
               tell(player, "smithing.wildminds.smeltery.full");
               return true;
            }

            this.fill(inBucket, 1000);
            if (!player.getAbilities().instabuild) {
               player.setItemInHand(hand, new ItemStack(net.minecraft.world.item.Items.BUCKET));
            }

            level.playSound(null, this.worldPosition, SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
         } else {
            Molten m = this.bottom();
            if (m == null || this.pool.getOrDefault(m, 0) < 1000) {
               tell(player, "smithing.wildminds.smeltery.bucket_short");
               return true;
            }

            this.drain(m, 1000);
            consume(player, stack, 1);
            give(player, new ItemStack(Smithing.bucket(m)));
            level.playSound(null, this.worldPosition, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 1.0F, 1.0F);
         }

         this.changed();
         return true;
      }

      if (!stack.isEmpty()) {
         Molten.Melt melt = Molten.melt(stack);
         if (melt == null) {
            tell(player, "smithing.wildminds.smeltery.wont_melt", stack.getHoverName());
            return true;
         }

         if (!this.formed) {
            tell(player, Component.translatable(this.why == null ? "smithing.wildminds.smeltery.not_whole" : this.why).withStyle(ChatFormatting.RED));
            return true;
         }

         int n = 0;
         for (int i = 0; i < Math.min(SLOTS, this.volume()) && n < (player.isShiftKeyDown() ? 1 : stack.getCount()); i++) {
            if (this.items.get(i).isEmpty()) {
               this.items.set(i, stack.copyWithCount(1));
               this.progress[i] = 0;
               n++;
            }
         }

         if (n <= 0) {
            tell(player, "smithing.wildminds.smeltery.slots_full", Math.min(SLOTS, this.volume()));
            return true;
         }

         consume(player, stack, n);
         level.playSound(null, this.worldPosition, SoundEvents.LAVA_POP, SoundSource.BLOCKS, 0.5F, 1.0F);
         if (this.lava(level) <= 0) {
            tell(player, Component.translatable("smithing.wildminds.smeltery.no_fuel").withStyle(ChatFormatting.GOLD));
         }

         this.changed();
         return true;
      }

      if (player.isShiftKeyDown() && this.pool.size() > 1) {
         // the bottom metal to the top: the next one pours first
         Iterator<Map.Entry<Molten, Integer>> it = this.pool.entrySet().iterator();
         Map.Entry<Molten, Integer> first = it.next();
         it.remove();
         this.pool.put(first.getKey(), first.getValue());
         tell(player, "smithing.wildminds.smeltery.pours_first", this.bottom().named());
         this.changed();
         return true;
      }

      player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inv, p) -> new SmelteryMenu(id, inv, this, this.data, this),
         Component.translatable("block.wildminds.smeltery_controller")));
      return true;
   }

   private int free() {
      int n = 0;
      for (ItemStack s : this.items) {
         n += s.isEmpty() ? 1 : 0;
      }

      return n;
   }

   /** The metal {@code i} up from the bottom made the one to pour first. */
   void pourFirst(int i) {
      List<Map.Entry<Molten, Integer>> all = new ArrayList<>(this.pool.entrySet());
      if (i <= 0 || i >= all.size()) {
         return;
      }

      Map.Entry<Molten, Integer> first = all.remove(i);
      this.pool.clear();
      this.pool.put(first.getKey(), first.getValue());
      for (Map.Entry<Molten, Integer> e : all) {
         this.pool.put(e.getKey(), e.getValue());
      }

      this.dirty = true;
   }

   /** What the menu shows, worked out as it asks. */
   final net.minecraft.world.inventory.ContainerData data = new net.minecraft.world.inventory.ContainerData() {
      private int[] now = new int[SmelteryMenu.DATA];
      private long at = Long.MIN_VALUE;

      private int[] values() {
         long t = Smeltery.this.level == null ? 0L : Smeltery.this.level.getGameTime();
         if (t != this.at) {
            this.at = t;
            int[] v = new int[SmelteryMenu.DATA];
            SmelteryMenu.put(v, SmelteryMenu.FUEL, Smeltery.this.level instanceof ServerLevel l ? Smeltery.this.lava(l) : 0);
            SmelteryMenu.put(v, SmelteryMenu.CAPACITY, Smeltery.this.capacity());
            v[SmelteryMenu.VOLUME] = Math.min(SLOTS, Smeltery.this.volume());
            v[SmelteryMenu.FORMED] = Smeltery.this.formed ? 1 : 0;
            int i = 0;
            for (Map.Entry<Molten, Integer> e : Smeltery.this.pool.entrySet()) {
               if (i >= SmelteryMenu.MAX_METALS) {
                  break;
               }

               v[SmelteryMenu.POOL + i * 3] = e.getKey().ordinal();
               SmelteryMenu.put(v, SmelteryMenu.POOL + i * 3 + 1, e.getValue());
               i++;
            }

            v[SmelteryMenu.METALS] = i;
            for (int k = 0; k < SLOTS; k++) {
               ItemStack s = Smeltery.this.items.get(k);
               Molten.Melt melt = s.isEmpty() ? null : Molten.melt(s);
               v[SmelteryMenu.HEAT + k] = melt == null ? 0 : Math.min(100, Smeltery.this.progress[k] * 100 / Math.max(1, melt.into().meltTicks(melt.mb())));
            }

            this.now = v;
         }

         return this.now;
      }

      @Override
      public int get(int i) {
         return this.values()[i];
      }

      @Override
      public void set(int i, int v) {
      }

      @Override
      public int getCount() {
         return SmelteryMenu.DATA;
      }
   };

   // ---- as a container (the menu, hoppers)

   @Override
   public int getContainerSize() {
      return SLOTS;
   }

   @Override
   public boolean isEmpty() {
      for (ItemStack s : this.items) {
         if (!s.isEmpty()) {
            return false;
         }
      }

      return true;
   }

   @Override
   public ItemStack getItem(int i) {
      return this.items.get(i);
   }

   @Override
   public ItemStack removeItem(int i, int n) {
      ItemStack s = net.minecraft.world.ContainerHelper.removeItem(this.items, i, n);
      if (this.items.get(i).isEmpty()) {
         this.progress[i] = 0;
      }

      this.setChanged();
      return s;
   }

   @Override
   public ItemStack removeItemNoUpdate(int i) {
      this.progress[i] = 0;
      return net.minecraft.world.ContainerHelper.takeItem(this.items, i);
   }

   @Override
   public void setItem(int i, ItemStack s) {
      if (!ItemStack.isSameItemSameComponents(this.items.get(i), s)) {
         this.progress[i] = 0;
      }

      this.items.set(i, s);
      this.setChanged();
   }

   @Override
   public int getMaxStackSize() {
      return 1;
   }

   @Override
   public boolean canPlaceItem(int i, ItemStack s) {
      return i < this.volume() && this.items.get(i).isEmpty() && Molten.melt(s) != null;
   }

   @Override
   public boolean stillValid(Player p) {
      return net.minecraft.world.Container.stillValidBlockEntity(this, p);
   }

   @Override
   public void clearContent() {
      this.items.clear();
   }

   /** Tells {@code p} how it is: whole or not, its fuel, what is melting, what is molten. */
   private void report(ServerLevel level, Player p) {
      if (!this.formed) {
         p.sendSystemMessage(Component.translatable("smithing.wildminds.smeltery.not_whole").withStyle(ChatFormatting.RED));
         if (this.why != null) {
            p.sendSystemMessage(Component.translatable(this.why).withStyle(ChatFormatting.GRAY));
         }

         return;
      }

      p.sendSystemMessage(Component.translatable("smithing.wildminds.smeltery.whole", this.w, this.d, this.h, SLOTS - this.free(), Math.min(SLOTS, this.volume()),
         this.lava(level)).withStyle(ChatFormatting.GOLD));
      if (this.tanks.isEmpty()) {
         p.sendSystemMessage(Component.translatable("smithing.wildminds.smeltery.no_tank").withStyle(ChatFormatting.RED));
      }

      if (this.drains.isEmpty()) {
         p.sendSystemMessage(Component.translatable("smithing.wildminds.smeltery.no_drain").withStyle(ChatFormatting.GRAY));
      }

      if (!this.isEmpty()) {
         MutableComponent m = Component.translatable("smithing.wildminds.smeltery.melting").withStyle(ChatFormatting.GRAY);
         int shown = 0;
         for (int i = 0; i < SLOTS; i++) {
            ItemStack it = this.items.get(i);
            Molten.Melt melt = it.isEmpty() ? null : Molten.melt(it);
            if (melt == null || shown++ >= 6) {
               continue;
            }

            int pct = Math.min(100, this.progress[i] * 100 / Math.max(1, melt.into().meltTicks(melt.mb())));
            m.append(" ").append(it.getHoverName()).append(" " + pct + "%");
         }

         p.sendSystemMessage(m);
      }

      if (this.pool.isEmpty()) {
         p.sendSystemMessage(Component.translatable("smithing.wildminds.smeltery.empty").withStyle(ChatFormatting.GRAY));
      } else {
         MutableComponent m = Component.translatable("smithing.wildminds.smeltery.molten", this.held(), this.capacity()).withStyle(ChatFormatting.GRAY);
         for (Map.Entry<Molten, Integer> e : this.pool.entrySet()) {
            m.append(Component.literal(" ")).append(e.getKey().named().copy().withColor(e.getKey().colour))
               .append(Component.literal(" " + e.getValue() + " mB" + (e.getValue() >= Molten.INGOT ? " (" + e.getValue() / Molten.INGOT + " ingots)" : "")));
         }

         p.sendSystemMessage(m);
         p.sendSystemMessage(Component.translatable("smithing.wildminds.smeltery.pours_first", this.bottom().named()).withStyle(ChatFormatting.DARK_GRAY));
      }
   }

   // ---- shown

   @Override
   void show(ServerLevel level) {
      BlockPos at = this.worldPosition;
      // the pool, in layers, the bottom metal lowest
      int i = 0;
      if (this.formed && this.capacity() > 0) {
         float y = 0.0F;
         for (Map.Entry<Molten, Integer> e : this.pool.entrySet()) {
            if (i >= 6) {
               break;
            }

            float high = (float)this.h * e.getValue() / this.capacity();
            Shows.box(level, at, "pool" + i, Smithing.look(e.getKey()),
               new Vector3f(this.minX - at.getX() + 0.02F, this.y0 - at.getY() + y, this.minZ - at.getZ() + 0.02F),
               new Vector3f(this.w - 0.04F, Math.max(0.02F, high), this.d - 0.04F), 12.0);
            y += high;
            i++;
         }
      }

      for (; i < 6; i++) {
         Shows.box(level, at, "pool" + i, null, new Vector3f(), new Vector3f(), 12.0);
      }

      // what is melting, lying on its floor
      for (int j = 0; j < 9; j++) {
         ItemStack s = this.formed && j < SLOTS ? this.items.get(j) : ItemStack.EMPTY;
         float dx = this.formed ? this.minX - at.getX() + ((j % 3) + 0.5F) * this.w / 3.0F - 0.5F : 0;
         float dz = this.formed ? this.minZ - at.getZ() + ((j / 3) + 0.5F) * this.d / 3.0F - 0.5F : 0;
         float dy = this.formed ? this.y0 - at.getY() + 0.15F : 0;
         Shows.item(level, at, "item" + j, s, new Vector3f(dx, dy, dz), 0.4F,
            new org.joml.Quaternionf().rotateY(j * 0.7F).rotateX((float)(-Math.PI / 2)));
      }
   }

   @Override
   void removed(ServerLevel level) {
      for (ItemStack s : this.items) {
         Containers.dropItemStack(level, this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.5, this.worldPosition.getZ() + 0.5, s);
      }

      this.items.clear();
   }

   /** What a smeltery near a villager smith counts for: heat, when it is burning. */
   static boolean heat(BlockState s) {
      return Smithy.of(s) == Smithy.CONTROLLER && s.getValue(SmithyBlock.LIT);
   }
}
