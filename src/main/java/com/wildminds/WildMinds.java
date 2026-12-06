package com.wildminds;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.wildminds.animal.AnimalMinds;
import com.wildminds.fauna.FaunaMind;
import com.wildminds.villager.Conversations;
import com.wildminds.villager.People;
import java.util.Comparator;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Wild Minds: the creature mind of Dragons Library (perception, memory, temper, drives, the arbiter; its taming left
 * out) for vanilla mobs: herds that keep together, stampede and rejoin, animals with tempers of their own; and villagers
 * who behave like people. All in config/wildminds.json, or /wildminds.
 */
public final class WildMinds implements ModInitializer {
   public static final Logger LOGGER = LoggerFactory.getLogger("wildminds");

   @Override
   public void onInitialize() {
      Config.load();
      Memories.init();
      com.wildminds.job.Jobs.init();
      com.wildminds.smithing.PlayerSmithing.init();
      com.wildminds.smithing.RuneEngraving.init();
      com.wildminds.village.Growth.init();
      com.wildminds.village.Land.init();
      com.wildminds.village.Routes.init();
      com.wildminds.village.Wilds.init();
      com.wildminds.guardian.Guardians.init();
      com.wildminds.folk.Folk.init();
      com.wildminds.folk.Voices.init();
      com.wildminds.folk.Music.init();
      com.wildminds.folk.Blooms.init();
      com.wildminds.folk.Landmarks.init();
      com.wildminds.folk.FolkMenu.init();
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.folk.Travelers::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.folk.Champions::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.folk.Reactions::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.folk.Music::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.folk.Performances::tick);
      net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> com.wildminds.folk.Music.left(handler.getPlayer()));
      com.wildminds.village.RealmMap.init();
      // territories: a village's people mind its buildings being broken
      net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, entity) -> {
         if (world instanceof net.minecraft.server.level.ServerLevel level && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            com.wildminds.village.Land.broke(level, sp, pos, state);
         }
      });
      com.wildminds.net.Net.register();
      com.wildminds.job.Counter.register();
      com.wildminds.job.Apprentices.init();
      com.wildminds.job.Practice.init();
      com.wildminds.villager.Families.init();
      com.wildminds.village.Realm.init();
      ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
         com.wildminds.folk.Pastime.loaded(entity);
         if (entity instanceof com.wildminds.folk.WildFolk v) {
            People.pace(v);
            com.wildminds.job.Workshop.loaded(v);
            com.wildminds.villager.Families.born(level, v);
         } else if (entity instanceof net.minecraft.world.entity.item.ItemEntity item) {
            // dropped looking at a villager: a gift for them
            com.wildminds.villager.Gifts.dropped(item);
         } else if (entity instanceof PathfinderMob mob) {
            AnimalMinds.install(mob);
         }
      });
      ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
         if (taken > 0.0F && FaunaMind.of(entity) instanceof FaunaMind mind) {
            mind.hurtBy(source.getEntity() instanceof LivingEntity by ? by : null, taken);
         }

         if (taken > 0.0F) {
            com.wildminds.villager.Families.hurt(entity, source);
         }
      });
      ServerLivingEntityEvents.AFTER_DEATH.register(WildMinds::mourn);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.villager.Status::tick);
      // talking with villagers in chat
      net.fabricmc.fabric.api.message.v1.ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) ->
         com.wildminds.villager.ChatTalk.heard(sender, message.signedContent()));
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.villager.ChatTalk::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.villager.Gifts::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.job.Workshop::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.job.Counter::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.job.Apprentices::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.job.Practice::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.village.Market::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.villager.Families::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.villager.Meals::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.job.Requests::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.village.Realm::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.village.Routes::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.village.Wilds::tick);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s -> {
         if (s.getTickCount() % 10 == 0) {
            com.wildminds.village.Crown.ceremonies(s);
         }
      });
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(com.wildminds.village.Growth::tick);
      // the local language model: looked for (and its model downloaded, if allowed) as the world opens
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(s -> com.wildminds.ai.LocalModel.check());
      // the workshops, among the houses of the game's villages (before any world is made)
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(com.wildminds.village.Workshops::addTo);
      // the structure library: read, and its homes and workshops added to the villages (read again when the data is reloaded)
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(s -> {
         com.wildminds.village.Library.load(s);
         com.wildminds.village.Library.addTo(s);
      });
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, resources, ok) -> {
         if (ok) {
            com.wildminds.village.Library.load(s);
         }
      });
      CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(
         Commands.literal("wildminds")
            // (anyone: who is who in the village near them, and what they are about)
            .then(Commands.literal("village").executes(ctx -> com.wildminds.job.Ledger.show(ctx.getSource())))
            .then(Commands.literal("kingdoms").executes(ctx -> com.wildminds.village.Realm.list(ctx.getSource())))
            .then(Commands.literal("land").executes(ctx -> com.wildminds.village.Land.show(ctx.getSource())))
            .then(Commands.literal("map").executes(ctx -> com.wildminds.village.RealmMap.send(ctx.getSource().getLevel(), ctx.getSource().getPlayerOrException())))
            // (the skin of the nearest of the Wild Folk: a player's, by name, or "clear" for one of Wild Minds' own)
            .then(Commands.literal("skin").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
               .then(Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
                  String name = StringArgumentType.getString(ctx, "name");
                  boolean clear = name.equalsIgnoreCase("clear");
                  if (!clear && !com.wildminds.folk.PlayerSkins.NAME.matcher(name).matches()) {
                     ctx.getSource().sendFailure(Component.translatable("commands.wildminds.skin.name"));
                     return 0;
                  }

                  var from = ctx.getSource().getPosition();
                  var near = com.wildminds.folk.Folk.near(ctx.getSource().getLevel(), new net.minecraft.world.phys.AABB(from, from).inflate(8.0), v -> v.isAlive())
                     .stream().min(java.util.Comparator.comparingDouble(v -> v.distanceToSqr(from))).orElse(null);
                  if (!(near instanceof com.wildminds.folk.WildFolk folk)) {
                     ctx.getSource().sendFailure(Component.translatable("commands.wildminds.skin.none"));
                     return 0;
                  }

                  folk.setSkinName(clear ? "" : name);
                  ctx.getSource().sendSuccess(() -> Component.translatable(clear ? "commands.wildminds.skin.cleared" : "commands.wildminds.skin.set",
                     com.wildminds.villager.Names.of(folk), name), false);
                  return 1;
               })))
            .then(Commands.literal("ai").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
               .executes(WildMinds::aiStatus)
               .then(Commands.literal("check").executes(ctx -> {
                  com.wildminds.ai.LocalModel.reset();
                  com.wildminds.ai.LocalModel.check();
                  ctx.getSource().sendSuccess(() -> Component.translatable("commands.wildminds.ai.checking"), false);
                  return 1;
               }))
               .then(Commands.literal("download").executes(ctx -> {
                  com.wildminds.ai.LocalModel.pull();
                  ctx.getSource().sendSuccess(() -> Component.translatable("commands.wildminds.ai.downloading", Config.get.ai.model), false);
                  return 1;
               }))
               // the model server's settings at once: "raon" (Raon-1 Nano on its llama.cpp server), "ollama" (the defaults)
               .then(Commands.literal("preset").then(Commands.argument("name", StringArgumentType.word())
                  .suggests((ctx, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.List.of("raon", "ollama"), b)).executes(ctx -> {
                     String name = StringArgumentType.getString(ctx, "name").toLowerCase(java.util.Locale.ROOT);
                     if (!Config.get.ai.preset(name)) {
                        ctx.getSource().sendFailure(Component.translatable("commands.wildminds.ai.preset.unknown", name));
                        return 0;
                     }

                     Config.save();
                     com.wildminds.ai.LocalModel.reset();
                     com.wildminds.ai.LocalModel.check();
                     ctx.getSource().sendSuccess(() -> Component.translatable("commands.wildminds.ai.preset." + name, Config.get.ai.url, Config.get.ai.model), true);
                     return 1;
                  }))))
            .then(Commands.literal("reload").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(ctx -> {
               Config.load();
               com.wildminds.ai.LocalModel.reset();
               People.refreshAll(ctx.getSource().getServer());
               ctx.getSource().sendSuccess(() -> Component.translatable("commands.wildminds.reloaded"), true);
               return 1;
            }))
            .then(Commands.literal("get").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(Commands.argument("setting", StringArgumentType.word()).executes(ctx -> {
               String path = StringArgumentType.getString(ctx, "setting");
               String value = Config.read(path);
               if (value == null) {
                  ctx.getSource().sendFailure(Component.translatable("commands.wildminds.unknown", path));
                  return 0;
               }

               ctx.getSource().sendSuccess(() -> Component.translatable("commands.wildminds.value", path, value), false);
               return 1;
            })))
            .then(Commands.literal("set").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).then(Commands.argument("setting", StringArgumentType.word())
               .then(Commands.argument("value", StringArgumentType.greedyString()).executes(ctx -> {
                  String path = StringArgumentType.getString(ctx, "setting");
                  String value = StringArgumentType.getString(ctx, "value");
                  boolean ok;
                  try {
                     ok = Config.set(path, value);
                  } catch (RuntimeException e) {
                     ok = false;
                  }

                  if (!ok) {
                     ctx.getSource().sendFailure(Component.translatable("commands.wildminds.unknown", path));
                     return 0;
                  }

                  People.refreshAll(ctx.getSource().getServer());
                  com.wildminds.ai.LocalModel.reset();
                  ctx.getSource().sendSuccess(() -> Component.translatable("commands.wildminds.value", path, Config.read(path)), true);
                  return 1;
               }))))
            .then(Commands.literal("mind").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(WildMinds::showMind))
      ));
   }

   /** A villager dies: those who saw it stop, look where they fell, shake their heads; and fear whoever did it. */
   static void mourn(LivingEntity dead, net.minecraft.world.damagesource.DamageSource source) {
      if (!(dead instanceof com.wildminds.folk.WildFolk) || !(dead.level() instanceof ServerLevel level) || !Config.get.people() || !Config.get.villagers.mourning) {
         return;
      }

      Conversations.end((Villager)dead);
      com.wildminds.villager.Families.died(level, (Villager)dead);
      com.wildminds.village.Crown.died(level, (Villager)dead);
      LivingEntity killer = source.getEntity() instanceof LivingEntity k ? k : null;
      String name = com.wildminds.villager.Names.of((Villager)dead);
      for (Villager w : com.wildminds.folk.Folk.near(level, dead.getBoundingBox().inflate(16.0), w -> w != dead && w.isAlive() && w.hasLineOfSight(dead))) {
         w.setUnhappyCounter(60);
         // a friend, or a neighbour: grieved for long, or a while (Life, Mood); and said so
         var known = People.mind(w).knowledge().get(dead.getUUID());
         boolean friend = known != null && known.familiarity() > 0.4F;
         com.wildminds.villager.Life.of(w).note(friend ? com.wildminds.villager.Life.FRIEND_DIED : com.wildminds.villager.Life.SAW_DEATH, name,
            level.getGameTime());
         com.wildminds.villager.People.mourn(w, name, killer);
         w.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
         w.getBrain().setMemoryWithExpiry(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(dead.position()), 60L);
         if (killer != null && Config.get.villagers.rememberAttackers) {
            FaunaMind m = People.mind(w);
            m.knowledge().feel(m, killer, 0.5F, 0.3F);
         }
      }
   }

   /** /wildminds ai: the language model's state (where, which, whether it answers, its download). */
   static int aiStatus(CommandContext<CommandSourceStack> ctx) {
      var ai = Config.get.ai;
      var state = com.wildminds.ai.LocalModel.state();
      String progress = com.wildminds.ai.LocalModel.progress();
      ctx.getSource().sendSuccess(() -> Component.translatable("commands.wildminds.ai.status", ai.provider, ai.url, ai.model,
         state.name().toLowerCase(java.util.Locale.ROOT) + (progress.isEmpty() ? "" : " " + progress)), false);
      return 1;
   }

   /** /wildminds mind: the mind of the nearest creature that has one. */
   static int showMind(CommandContext<CommandSourceStack> ctx) {
      var source = ctx.getSource();
      var at = source.getPosition();
      var near = source.getLevel().getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(32.0), m -> FaunaMind.of(m) != null)
         .stream().filter(m -> source.getEntity() != m).min(Comparator.comparingDouble(m -> m.position().distanceToSqr(at)));
      if (near.isEmpty()) {
         source.sendFailure(Component.translatable("commands.wildminds.mind.none"));
         return 0;
      }

      Mob m = near.get();
      source.sendSuccess(() -> Component.translatable("commands.wildminds.mind.of", m.getDisplayName()), false);
      for (String line : FaunaMind.of(m).describe()) {
         source.sendSuccess(() -> Component.translatable("commands.wildminds.mind.line", line), false);
      }

      if (m instanceof com.wildminds.folk.WildFolk v && Conversations.partnerOf(v) != null) {
         source.sendSuccess(() -> Component.translatable("commands.wildminds.mind.talking", Conversations.partnerOf(v).getDisplayName()), false);
      }

      return 1;
   }
}
