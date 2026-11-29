package com.wildminds.job;

import com.wildminds.Config;
import com.wildminds.villager.Names;
import com.wildminds.villager.Status;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * /wildminds village (anyone may ask): the village about them, at a glance. How many of each trade there are (and
 * which are full, by the job limit); then each villager, nearest first: their name, trade and level, what they are
 * doing, the materials they have been brought (or, a miner or lumberjack, carry for the others), and their orders.
 */
public final class Ledger {
   static final int MOST = 24;

   private Ledger() {
   }

   public static int show(CommandSourceStack source) {
      ServerLevel level = source.getLevel();
      Vec3 at = source.getPosition();
      double r = Math.max(8, Config.get.jobs.limitRadius);
      List<Villager> all = level.getEntitiesOfClass(Villager.class, new AABB(at, at).inflate(r, 24.0, r), Villager::isAlive);
      if (all.isEmpty()) {
         source.sendFailure(Component.literal("No villagers within " + (int)r + " blocks."));
         return 0;
      }

      all.sort(Comparator.comparingDouble(v -> v.position().distanceToSqr(at)));
      // how many of each trade (and which are full)
      Map<String, Integer> trades = new TreeMap<>();
      for (Villager v : all) {
         if (!v.isBaby()) {
            trades.merge(Workshop.job(v).getString(), 1, Integer::sum);
         }
      }

      List<String> counts = new ArrayList<>();
      int limit = Config.get.jobs.limit;
      trades.forEach((job, n) -> counts.add(n + " " + job + (limit > 0 && n >= limit && !job.equals("Villager") && !job.equals("Nitwit") ? " (full)" : "")));
      String realm = com.wildminds.village.Realm.said(level, BlockPos.containing(at));
      if (!realm.isEmpty()) {
         source.sendSuccess(() -> Component.literal(realm).withStyle(ChatFormatting.YELLOW), false);
      }

      source.sendSuccess(() -> Component.literal("The village (" + all.size() + "): ").withStyle(ChatFormatting.GOLD)
         .append(Component.literal(String.join(", ", counts)).withStyle(ChatFormatting.GRAY)), false);
      for (var p : com.wildminds.village.Growth.projects(level)) {
         if (p.bell().closerToCenterThan(at, r + 16.0)) {
            source.sendSuccess(() -> Component.literal("A new house is going up (" + p.stage() + "), " + com.wildminds.village.Growth.forWhom(level, p) + ", "
               + (int)Math.sqrt(p.site().distToCenterSqr(at)) + " blocks away.").withStyle(ChatFormatting.AQUA), false);
         }
      }

      int shown = 0;
      for (Villager v : all) {
         if (shown++ >= MOST) {
            int more = all.size() - MOST;
            source.sendSuccess(() -> Component.literal("...and " + more + " more.").withStyle(ChatFormatting.DARK_GRAY), false);
            break;
         }

         source.sendSuccess(() -> line(level, v), false);
      }

      return all.size();
   }

   /** One villager's line. */
   public static Component line(ServerLevel level, Villager v) {
      MutableComponent line = Component.literal(Names.of(v)).withStyle(ChatFormatting.YELLOW)
         .append(Component.literal(", ").withStyle(ChatFormatting.DARK_GRAY))
         .append(Workshop.job(v).copy().withStyle(ChatFormatting.WHITE));
      if (!v.isBaby() && Products.of(v) != null) {
         String how = Practice.on() ? Practice.said(v) : "";
         line.append(Component.literal(how.isEmpty() ? " (level " + v.getVillagerData().level() + ")" : " (" + how + ")").withStyle(ChatFormatting.DARK_GRAY));
      }

      line.append(Component.literal(": " + Status.doing(level, v)).withStyle(ChatFormatting.GRAY));
      Work w = Work.of(v);
      List<String> extra = new ArrayList<>();
      String has = said(w.supplies());
      if (!has.isEmpty()) {
         extra.add("has " + has);
      }

      String carries = said(w.carry());
      if (!carries.isEmpty()) {
         extra.add("carrying " + carries);
      }

      if (!w.orders().isEmpty()) {
         List<String> orders = new ArrayList<>();
         for (Work.Order o : w.orders()) {
            Products.Product p = Products.product(Products.of(v), o.product());
            if (p != null) {
               orders.add(o.name() + "'s " + Workshop.ordered(p, o.times()) + (o.ready() ? " (ready)" : ""));
            }
         }

         extra.add("orders: " + String.join(", ", orders));
      }

      Products.Trade trade = Products.of(v);
      BlockPos site = trade == null || v.isBaby() ? null : Workshop.site(level, v);
      if (site != null && Workshop.steps()) {
         List<String> lack = new ArrayList<>();
         for (Steps.Station st : Steps.missing(level, v, site, trade)) {
            lack.add(st.said);
         }

         if (!lack.isEmpty()) {
            extra.add("workshop needs " + Orders.join(lack));
         }
      }

      int fine = 0;
      for (List<Integer> made : w.made.values()) {
         for (int q : made) {
            if (q >= Quality.FINE.ordinal()) {
               fine++;
            }
         }
      }

      for (Work.Order order : w.orders()) {
         for (int grade : order.grades()) {
            if (grade >= Quality.FINE.ordinal()) fine++;
         }
      }

      if (fine > 0) {
         extra.add(fine + " of fine make or better ready");
      }

      String request = Requests.ledger(v);
      if (!request.isEmpty()) {
         extra.add(request);
      }

      String family = com.wildminds.villager.Families.said(v);
      if (!family.isEmpty()) {
         extra.add(family);
      }

      if (!extra.isEmpty()) {
         line.append(Component.literal(" [" + String.join("; ", extra) + "]").withStyle(ChatFormatting.DARK_AQUA));
      }

      return line;
   }

   /** Materials, said ("3 iron, 16 wood"). */
   static String said(Map<String, Integer> stores) {
      List<String> parts = new ArrayList<>();
      for (Map.Entry<String, Integer> e : stores.entrySet()) {
         Supplies.Supply s = Supplies.Supply.of(e.getKey());
         if (s != null && e.getValue() > 0) {
            parts.add(e.getValue() + " " + s.said);
         }
      }

      return String.join(", ", parts);
   }
}
