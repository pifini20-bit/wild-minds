package pifini20bit.dominanceambitionbookofdragons.discovery;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.Collection;
import java.util.List;
import com.wildminds.liveengine.platform.event.CommonEvents;
import com.wildminds.liveengine.platform.event.CommonEvents.CommandRegistration;
import com.wildminds.liveengine.variant.CreatureVariant;
import com.wildminds.liveengine.variant.CreatureVariants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import pifini20bit.dominanceambitionbookofdragons.advancement.DragonMilestones;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryData;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.message.SyncDiscoveryDataMessage;

public final class BookFill {
   private BookFill() {
   }

   public static void init() {
      CommonEvents.COMMANDS
         .register(
            (CommandRegistration)(dispatcher, context) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dragonbook").requires(net.minecraft.commands.Commands.hasPermission(net.minecraft.commands.Commands.LEVEL_GAMEMASTERS)))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("fill")
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("all")
                                    .executes(
                                       ctx -> fill(
                                          (CommandSourceStack)ctx.getSource(), List.of(((CommandSourceStack)ctx.getSource()).getPlayerOrException()), DragonType.present()
                                       )
                                    ))
                                 .then(
                                    Commands.argument("targets", EntityArgument.players())
                                       .executes(
                                          ctx -> fill((CommandSourceStack)ctx.getSource(), EntityArgument.getPlayers(ctx, "targets"), DragonType.present())
                                       )
                                 )
                           ))
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("species", StringArgumentType.word())
                                 .suggests(
                                    (ctx, builder) -> SharedSuggestionProvider.suggest(
                                       DragonType.present().stream().map(DragonType::getSerializedName), builder
                                    )
                                 )
                                 .executes(
                                    ctx -> fill(
                                       (CommandSourceStack)ctx.getSource(),
                                       List.of(((CommandSourceStack)ctx.getSource()).getPlayerOrException()),
                                       species(StringArgumentType.getString(ctx, "species"))
                                    )
                                 ))
                              .then(
                                 Commands.argument("targets", EntityArgument.players())
                                    .executes(
                                       ctx -> fill(
                                          (CommandSourceStack)ctx.getSource(),
                                          EntityArgument.getPlayers(ctx, "targets"),
                                          species(StringArgumentType.getString(ctx, "species"))
                                       )
                                    )
                              )
                        )
                  )
            )
         );
   }

   private static List<DragonType> species(String name) {
      for (DragonType type : DragonType.present()) {
         if (type.getSerializedName().equalsIgnoreCase(name)) {
            return List.of(type);
         }
      }

      return List.of();
   }

   private static int fill(CommandSourceStack source, Collection<ServerPlayer> players, List<DragonType> types) {
      if (types.isEmpty()) {
         source.sendFailure(Component.translatable("commands.dominanceambitionbookofdragons.dragonbook.unknown"));
         return 0;
      } else {
         for (ServerPlayer player : players) {
            DiscoveryStore.get(player).ifPresent(data -> {
               for (DragonType type : types) {
                  write(data, type);
               }

               ControlNetwork.sendToPlayer(new SyncDiscoveryDataMessage(data), player);

               for (DragonType type : types) {
                  DragonMilestones.wrote(player, data, type);
               }
            });
         }

         source.sendSuccess(
            () -> Component.translatable("commands.dominanceambitionbookofdragons.dragonbook.filled", new Object[]{types.size(), players.size()}), true
         );
         return players.size();
      }
   }

   private static void write(DragonDiscoveryData data, DragonType type) {
      data.setEncountered(type, true);
      data.setKilled(type, true);
      data.setTamed(type, true);
      data.setBonded(type, true);

      for (String fact : Lore.all(type.getSerializedName())) {
         data.learn(type, fact);
      }

      for (CreatureVariant variant : CreatureVariants.all()) {
         if (variant.type() == type.getEntityType()) {
            data.markVariantSeen(variant.id().toString());
         }
      }
   }
}
