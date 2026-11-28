package pifini20bit.dominanceambitionbookofdragons.entity.base.dragon;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import com.wildminds.liveengine.genetics.GeneticsSpawner;
import com.wildminds.liveengine.genetics.GeneticsSpawner.SpawnResult;
import com.wildminds.liveengine.genetics.config.SpeciesGeneticsConfig;
import com.wildminds.liveengine.genetics.config.SpeciesGeneticsConfigRegistry;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.event.CommonEvents.CommandRegistration;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public final class GeneShuffle {
   private static final Map<UUID, Integer> SHUFFLED = new HashMap<>();

   private GeneShuffle() {
   }

   public static void init() {
      CommonEvents.SERVER_TICK_END.register(GeneShuffle::tick);
      CommonEvents.SERVER_STOPPING.register((Consumer<MinecraftServer>)server -> SHUFFLED.clear());
      CommonEvents.COMMANDS
         .register(
            (CommandRegistration)(dispatcher, context) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("geneshuffle").requires(net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS)))
                     .then(Commands.literal("stop").executes(ctx -> {
                        SHUFFLED.clear();
                        ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Gene shuffle stopped"), false);
                        return 1;
                     })))
                  .then(
                     ((RequiredArgumentBuilder)Commands.argument("targets", EntityArgument.entities())
                           .executes(ctx -> start(EntityArgument.getEntities(ctx, "targets"), 10, (CommandSourceStack)ctx.getSource())))
                        .then(
                           Commands.argument("ticks", IntegerArgumentType.integer(0, 1200))
                              .executes(
                                 ctx -> start(
                                    EntityArgument.getEntities(ctx, "targets"), IntegerArgumentType.getInteger(ctx, "ticks"), (CommandSourceStack)ctx.getSource()
                                 )
                              )
                        )
                  )
            )
         );
   }

   private static int start(Collection<? extends Entity> targets, int ticks, CommandSourceStack source) {
      int count = 0;

      for (Entity entity : targets) {
         if (entity instanceof DragonBase) {
            if (ticks == 0) {
               SHUFFLED.remove(entity.getUUID());
            } else {
               SHUFFLED.put(entity.getUUID(), ticks);
            }

            count++;
         }
      }

      int shown = count;
      source.sendSuccess(
         () -> Component.literal(
            ticks == 0 ? "Gene shuffle off for " + shown + " dragon(s)" : "Gene shuffle every " + ticks + " ticks for " + shown + " dragon(s)"
         ),
         false
      );
      return count;
   }

   private static void tick(MinecraftServer server) {
      if (!SHUFFLED.isEmpty()) {
         int now = server.getTickCount();
         SHUFFLED.entrySet().removeIf(entry -> {
            if (now % entry.getValue() != 0) {
               return false;
            } else {
               DragonBase dragon = find(server, entry.getKey());
               if (dragon == null) {
                  return true;
               } else {
                  String species = dragon.speciesId();
                  SpeciesGeneticsConfig config = SpeciesGeneticsConfigRegistry.getConfig(species);
                  SpawnResult rolled = new GeneticsSpawner(dragon.getRandom()).generateWildGenotype(config, species);
                  dragon.setGenotypeAndDraws(rolled.genotype, rolled.paletteDraws);
                  return false;
               }
            }
         });
      }
   }

   private static DragonBase find(MinecraftServer server, UUID id) {
      for (ServerLevel level : server.getAllLevels()) {
         if (level.getEntity(id) instanceof DragonBase dragon) {
            return dragon;
         }
      }

      return null;
   }
}
