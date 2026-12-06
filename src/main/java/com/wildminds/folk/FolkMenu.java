package com.wildminds.folk;

import com.wildminds.Config;
import com.wildminds.fauna.Representation;
import com.wildminds.mixin.VillagerAccessor;
import com.wildminds.villager.ChatTalk;
import com.wildminds.villager.Families;
import com.wildminds.villager.Names;
import com.wildminds.villager.People;
import com.wildminds.villager.Voice;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Right-click one of the Wild Folk and its menu opens: its name, how good friends you are (ten hearts), its personality
 * and its trade (as badges), and what you can do: Talk, Gift (what you hold), Follow or Stay, Notes (what you know of it:
 * its nature, family, mood, home, what it likes), its Workshop (if its trade makes things) and Trade (the game's trades).
 * Sneak and right-click for the game's trades at once. Without Wild Minds on the client, the game's own way is kept.
 */
public final class FolkMenu {
   private FolkMenu() {
   }

   public static void init() {
      PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(Act.TYPE, Act.CODEC);
      UseEntityCallback.EVENT.register(FolkMenu::used);
      ServerPlayNetworking.registerGlobalReceiver(Act.TYPE, (a, ctx) -> act(ctx.player(), a.entity(), a.action()));
   }

   static Identifier id(String path) {
      return Identifier.fromNamespaceAndPath("wildminds", path);
   }

   /** The menu, as the server sends it. */
   public record Open(int entity, String name, String personality, String personalityLabel, String job, ItemStack jobIcon, ItemStack personalityIcon,
      int halfHearts, boolean following, boolean workshop, boolean trades, boolean traveller, boolean musician, int mask, List<String> notes) implements CustomPacketPayload {
      public static final Type<Open> TYPE = new Type<>(id("folk_menu"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of((buf, o) -> {
         buf.writeVarInt(o.entity);
         buf.writeUtf(o.name, 64);
         buf.writeUtf(o.personality, 32);
         buf.writeUtf(o.personalityLabel, 32);
         buf.writeUtf(o.job, 64);
         ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, o.jobIcon);
         ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, o.personalityIcon);
         buf.writeVarInt(o.halfHearts);
         buf.writeBoolean(o.following);
         buf.writeBoolean(o.workshop);
         buf.writeBoolean(o.trades);
         buf.writeBoolean(o.traveller);
         buf.writeBoolean(o.musician);
         buf.writeVarInt(o.mask + 1);
         buf.writeVarInt(o.notes.size());
         for (String n : o.notes) {
            buf.writeUtf(n, 256);
         }
      }, buf -> {
         int entity = buf.readVarInt();
         String name = buf.readUtf(64);
         String p = buf.readUtf(32);
         String pl = buf.readUtf(32);
         String job = buf.readUtf(64);
         ItemStack jobIcon = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
         ItemStack pIcon = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
         int hearts = buf.readVarInt();
         boolean following = buf.readBoolean();
         boolean workshop = buf.readBoolean();
         boolean trades = buf.readBoolean();
         boolean traveller = buf.readBoolean();
         boolean musician = buf.readBoolean();
         int mask = buf.readVarInt() - 1;
         int n = Math.min(buf.readVarInt(), 16);
         List<String> notes = new ArrayList<>();
         for (int i = 0; i < n; i++) {
            notes.add(buf.readUtf(256));
         }

         return new Open(entity, name, p, pl, job, jobIcon, pIcon, hearts, following, workshop, trades, traveller, musician, mask, notes);
      });

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   /** What the player chose: talk, gift, follow, stay, workshop, trade. */
   public record Act(int entity, String action) implements CustomPacketPayload {
      public static final Type<Act> TYPE = new Type<>(id("folk_act"));
      public static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Act::entity,
         ByteBufCodecs.stringUtf8(16), Act::action, Act::new);

      @Override
      public Type<? extends CustomPacketPayload> type() {
         return TYPE;
      }
   }

   private static InteractionResult used(Player player, Level level, InteractionHand hand, Entity e, net.minecraft.world.phys.@Nullable EntityHitResult hit) {
      if (!(e instanceof WildFolk v) || player.isSpectator() || player.isSecondaryUseActive()) {
         return InteractionResult.PASS;
      }

      ItemStack held = player.getItemInHand(hand);
      if (held.is(Items.NAME_TAG) || held.is(Items.LEAD) || held.getItem() instanceof SpawnEggItem || !v.isAlive() || v.isSleeping() || v.isTrading()) {
         return InteractionResult.PASS;
      }

      if (level.isClientSide()) {
         return InteractionResult.SUCCESS;
      }

      if (!(player instanceof ServerPlayer sp) || !ServerPlayNetworking.canSend(sp, Open.TYPE)) {
         return InteractionResult.PASS;
      }

      if (hand == InteractionHand.MAIN_HAND) {
         open(sp, v);
      }

      return InteractionResult.SUCCESS;
   }

   /** Opens {@code v}'s menu for {@code p}. */
   public static void open(ServerPlayer p, Villager v) {
      ServerPlayNetworking.send(p, of(p, v));
      v.getLookControl().setLookAt(p);
   }

   public static Open of(ServerPlayer p, Villager v) {
      Personality personality = Personality.of(v);
      String trade = trade(v);
      String job = v.isBaby() ? "Child" : trade.equals("none") ? (Travelers.travelling(v) ? "Traveller" : "No trade yet")
         : v.getVillagerData().profession().value().name().getString();
      boolean workshop = !v.isBaby() && com.wildminds.job.Products.of(v) != null && Config.get.jobs.counter && Config.get.jobs.orders;
      boolean trades = !v.isBaby() && !v.getOffers().isEmpty();
      return new Open(v.getId(), Names.of(v), personality.id, personality.label, job, new ItemStack(jobIcon(trade)), new ItemStack(icon(personality)),
         halfHearts(v, p), ChatTalk.following(v), workshop, trades, Travelers.travelling(v), Performances.musician(v), Champions.is(v) ? ((WildFolk)v).maskMode() : -1, notes((ServerLevel)v.level(), v, p));
   }

   static String trade(Villager v) {
      return v.getVillagerData().profession().unwrapKey().map(k -> k.identifier().getPath()).orElse("none");
   }

   /** How good friends they are, in half hearts (0 to 20): how well it knows you, and what's said of you about the village. */
   public static int halfHearts(Villager v, Player p) {
      Representation r = People.mind(v).knowledge().get(p.getUUID());
      if (r != null && Math.max(r.alarm(), r.anger()) > 0.25F) {
         return 0;
      }

      float known = r == null ? 0.0F : r.familiarity();
      int rep = v.getPlayerReputation(p);
      return Math.max(0, Math.min(20, Math.round(known * 12.0F + Math.max(-10, rep) / 5.0F)));
   }

   /** The personality's badge. */
   static Item icon(Personality p) {
      return switch (p) {
         case SUNNY -> Items.SUNFLOWER;
         case ELEGANT -> Items.DIAMOND;
         case NIGHT_OWL -> Items.CLOCK;
         case TOUGH -> Items.IRON_SWORD;
         case ENERGETIC -> Items.GLOWSTONE_DUST;
         case DREAMY -> Items.FEATHER;
      };
   }

   /** The trade's badge: its workstation. */
   static Item jobIcon(String trade) {
      return switch (trade) {
         case "armorer" -> Items.BLAST_FURNACE;
         case "butcher" -> Items.SMOKER;
         case "cartographer" -> Items.CARTOGRAPHY_TABLE;
         case "cleric" -> Items.BREWING_STAND;
         case "farmer" -> Items.COMPOSTER;
         case "fisherman" -> Items.BARREL;
         case "fletcher" -> Items.FLETCHING_TABLE;
         case "leatherworker" -> Items.CAULDRON;
         case "librarian" -> Items.LECTERN;
         case "mason" -> Items.STONECUTTER;
         case "shepherd" -> Items.LOOM;
         case "toolsmith" -> Items.SMITHING_TABLE;
         case "weaponsmith" -> Items.GRINDSTONE;
         case "nitwit" -> Items.POPPY;
         case "none" -> Items.MAP;
         default -> {
            Item own = BuiltInRegistries.ITEM.getValue(id(switch (trade) {
               case "champion" -> "weapon_rack";
               case "musician" -> "music_stand";
               case "baker" -> "bread_oven";
               case "carpenter" -> "joinery_bench";
               case "beekeeper" -> "honey_extractor";
               case "miner" -> "ore_sluice";
               case "lumberjack" -> "chopping_block";
               default -> trade;
            }));
            yield own == Items.AIR ? Items.MAP : own;
         }
      };
   }

   /** What it likes best of what it can be given (the same for it always). */
   public static Item favourite(Villager v) {
      Item[] by = switch (Personality.of(v)) {
         case SUNNY -> new Item[]{Items.CAKE, Items.SUNFLOWER, Items.HONEY_BOTTLE, Items.COOKIE};
         case ELEGANT -> new Item[]{Items.DIAMOND, Items.AMETHYST_SHARD, Items.GOLD_INGOT, Items.ALLIUM};
         case NIGHT_OWL -> new Item[]{Items.GLOW_BERRIES, Items.ENDER_PEARL, Items.LANTERN, Items.SPYGLASS};
         case TOUGH -> new Item[]{Items.COOKED_BEEF, Items.IRON_INGOT, Items.SHIELD, Items.COOKED_PORKCHOP};
         case ENERGETIC -> new Item[]{Items.SUGAR, Items.SWEET_BERRIES, Items.FIREWORK_ROCKET, Items.MELON_SLICE};
         case DREAMY -> new Item[]{Items.BOOK, Items.FEATHER, Items.CORNFLOWER, Items.PUMPKIN_PIE};
      };
      return by[com.wildminds.fauna.Seeds.mix(v.getUUID(), 0x66617673L) % by.length];
   }

   static List<String> notes(ServerLevel level, Villager v, ServerPlayer p) {
      List<String> n = new ArrayList<>();
      Personality personality = Personality.of(v);
      n.add(personality.label + ": " + personality.nature + ".");
      if (Families.on()) {
         String fam = Families.said(v);
         if (fam != null && !fam.isEmpty()) {
            n.add(fam.substring(0, 1).toUpperCase(Locale.ROOT) + fam.substring(1) + ".");
         }
      }

      n.add("Mood: " + Voice.mood(v).label.toLowerCase(Locale.ROOT) + ".");
      n.add("Loves: " + new ItemStack(favourite(v)).getHoverName().getString() + ".");
      if (Travelers.travelling(v)) {
         n.add(Travelers.note(level, v));
      } else {
         n.add(v.getBrain().getMemory(MemoryModuleType.HOME).isPresent() ? "Lives here, in a home of its own." : "Settled here, but has no bed yet.");
      }

      List<Landmarks.Landmark> marks = Landmarks.near(level, v.blockPosition(), Landmarks.KNOWN);
      if (!marks.isEmpty()) {
         n.add("Likes to visit " + marks.getFirst().name() + ".");
      }

      return n;
   }

   static void act(ServerPlayer p, int id, String action) {
      if (!(p.level().getEntity(id) instanceof WildFolk v) || !v.isAlive() || v.distanceTo(p) > 8.0) {
         return;
      }

      switch (action) {
         case "talk" -> ChatTalk.to(p, v, "hello " + Names.of(v));
         case "gift" -> {
            if (p.getMainHandItem().isEmpty()) {
               p.sendOverlayMessage(Component.translatable("gui.wildminds.folk.gift.empty"));
            } else {
               ChatTalk.to(p, v, "this is for you");
            }
         }
         case "follow" -> ChatTalk.to(p, v, "follow me");
         case "stay" -> ChatTalk.to(p, v, "stay here");
         case "workshop" -> {
            if (com.wildminds.job.Products.of(v) != null) {
               com.wildminds.job.Counter.open(p, v);
            }
         }
         case "music" -> Performances.teach(p, v);
         case "mask" -> Champions.toggleMask(p, v);
         case "trade" -> {
            if (!v.isTrading() && !v.isBaby() && !v.getOffers().isEmpty()) {
               ((VillagerAccessor)v).wildminds$startTrading(p);
            }
         }
         default -> {
         }
      }
   }
}
