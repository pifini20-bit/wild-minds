package pifini20bit.dominanceambitionbookofdragons.client.gui.riderpose;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.List;
import java.util.Locale;
import com.wildminds.liveengine.platform.event.ClientEvents;
import com.wildminds.liveengine.ride.render.RiderAnimator;
import com.wildminds.liveengine.ride.render.RiderPoseProfile;
import com.wildminds.liveengine.ride.render.RiderPoses;
import com.wildminds.liveengine.ride.render.RiderQueries.Var;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;

public final class RiderPoseCommand {
   private RiderPoseCommand() {
   }

   public static void clientInit() {
      ClientEvents.CLIENT_COMMANDS.register(RiderPoseCommand::onRegister);
   }

   public static void onRegister(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "riderpose"
                        )
                        .executes(ctx -> {
                           DragonBase dragon = RiderPoser.mount();
                           if (dragon == null) {
                              return fail((CommandSourceStack)ctx.getSource(), "ride a dragon first (third person shows the rider)");
                           } else {
                              String species = RiderPoser.speciesOf(dragon);
                              RiderPoseProfile profile = RiderPoser.profileFor(species);
                              Minecraft mc = Minecraft.getInstance();
                              mc.execute(() -> mc.gui.setScreen(new RiderPoseScreen(species, profile)));
                              return 1;
                           }
                        }))
                     .then(
                        Commands.literal("kick")
                           .then(
                              Commands.argument("spring", StringArgumentType.word())
                                 .suggests((ctx, b) -> {
                                    DragonBase d = RiderPoser.mount();
                                    RiderPoseProfile p = d == null ? null : RiderPoses.get(RiderPoser.speciesOf(d));
                                    return SharedSuggestionProvider.suggest((Iterable)(p == null ? List.of() : p.motion.springs.keySet()), b);
                                 })
                                 .then(
                                    Commands.argument("amount", DoubleArgumentType.doubleArg())
                                       .executes(
                                          ctx -> say(
                                             (CommandSourceStack)ctx.getSource(),
                                             RiderAnimator.kick(StringArgumentType.getString(ctx, "spring"), DoubleArgumentType.getDouble(ctx, "amount"))
                                          )
                                       )
                                 )
                           )
                     ))
                  .then(Commands.literal("static").then(Commands.argument("on", BoolArgumentType.bool()).executes(ctx -> {
                     RiderAnimator.staticPreview = BoolArgumentType.getBool(ctx, "on");
                     return say((CommandSourceStack)ctx.getSource(), "static preview " + (RiderAnimator.staticPreview ? "ON - pose only" : "off"));
                  }))))
               .then(
                  Commands.literal("reload")
                     .executes(
                        ctx -> {
                           DragonBase dragon = RiderPoser.mount();
                           return dragon == null
                              ? fail((CommandSourceStack)ctx.getSource(), "ride a dragon first")
                              : say((CommandSourceStack)ctx.getSource(), RiderPoser.reload(RiderPoser.speciesOf(dragon)));
                        }
                     )
               ))
            .then(Commands.literal("report").executes(ctx -> report((CommandSourceStack)ctx.getSource())))
      );
   }

   private static int report(CommandSourceStack source) {
      DragonBase dragon = RiderPoser.mount();
      if (dragon == null) {
         return fail(source, "ride a dragon first");
      } else {
         String species = RiderPoser.speciesOf(dragon);
         RiderPoseProfile profile = RiderPoses.get(species);
         if (profile == null) {
            return fail(source, species + " has no rider_poses file (the editor makes one)");
         } else {
            say(source, "rider " + species + ": " + (profile.report().isEmpty() ? "clean" : profile.report().size() + " report line(s)"));

            for (String line : profile.report()) {
               say(source, "  " + line);
            }

            int id = Minecraft.getInstance().player.getId();
            if (!RiderAnimator.posed(id)) {
               return say(source, "  not posed yet - look at yourself in third person");
            } else {
               StringBuilder vars = new StringBuilder("  blend " + fmt(RiderAnimator.weight(id)));

               for (Var v : Var.values()) {
                  vars.append("  ").append(v.key).append(' ').append(fmt(RiderAnimator.var(id, v)));
               }

               say(source, vars.toString());
               StringBuilder springs = new StringBuilder("  springs:");

               for (String name : profile.motion.springs.keySet()) {
                  springs.append("  ").append(name).append(' ').append(fmt(RiderAnimator.spring(id, name)));
               }

               return say(source, springs.toString());
            }
         }
      }
   }

   private static String fmt(double v) {
      return String.format(Locale.ROOT, "%+.2f", v);
   }

   private static int say(CommandSourceStack source, String text) {
      source.sendSuccess(() -> Component.literal(text), false);
      return 1;
   }

   private static int fail(CommandSourceStack source, String text) {
      source.sendFailure(Component.literal(text));
      return 0;
   }
}
