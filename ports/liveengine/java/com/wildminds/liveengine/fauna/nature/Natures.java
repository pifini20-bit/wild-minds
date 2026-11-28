package com.wildminds.liveengine.fauna.nature;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import com.wildminds.liveengine.fauna.api.Arms;
import com.wildminds.liveengine.fauna.api.Gullet;
import com.wildminds.liveengine.fauna.api.Halter;
import com.wildminds.liveengine.fauna.api.SpeciesProfile;
import com.wildminds.liveengine.fauna.behavior.Bring;
import com.wildminds.liveengine.fauna.behavior.Buck;
import com.wildminds.liveengine.fauna.behavior.Contest;
import com.wildminds.liveengine.fauna.behavior.Escort;
import com.wildminds.liveengine.fauna.behavior.Explore;
import com.wildminds.liveengine.fauna.behavior.Flee;
import com.wildminds.liveengine.fauna.behavior.Forage;
import com.wildminds.liveengine.fauna.behavior.Hunt;
import com.wildminds.liveengine.fauna.behavior.Investigate;
import com.wildminds.liveengine.fauna.behavior.Loaf;
import com.wildminds.liveengine.fauna.behavior.Obey;
import com.wildminds.liveengine.fauna.behavior.Perch;
import com.wildminds.liveengine.fauna.behavior.Pilfer;
import com.wildminds.liveengine.fauna.behavior.Play;
import com.wildminds.liveengine.fauna.behavior.Rejoin;
import com.wildminds.liveengine.fauna.behavior.Rescue;
import com.wildminds.liveengine.fauna.behavior.Rest;
import com.wildminds.liveengine.fauna.behavior.Shoo;
import com.wildminds.liveengine.fauna.behavior.Solicit;
import com.wildminds.liveengine.fauna.behavior.Spar;
import com.wildminds.liveengine.fauna.behavior.Unstick;
import com.wildminds.liveengine.fauna.behavior.Wander;
import com.wildminds.liveengine.fauna.behavior.Warn;
import com.wildminds.liveengine.fauna.drive.BegDrive;
import com.wildminds.liveengine.fauna.drive.BringDrive;
import com.wildminds.liveengine.fauna.drive.BuckDrive;
import com.wildminds.liveengine.fauna.drive.CommandDrive;
import com.wildminds.liveengine.fauna.drive.EnmityDrive;
import com.wildminds.liveengine.fauna.drive.ExploreDrive;
import com.wildminds.liveengine.fauna.drive.ForageDrive;
import com.wildminds.liveengine.fauna.drive.FriendDrive;
import com.wildminds.liveengine.fauna.drive.LoafDrive;
import com.wildminds.liveengine.fauna.drive.NoiseDrive;
import com.wildminds.liveengine.fauna.drive.PackDrive;
import com.wildminds.liveengine.fauna.drive.PerchDrive;
import com.wildminds.liveengine.fauna.drive.PilferDrive;
import com.wildminds.liveengine.fauna.drive.PlayDrive;
import com.wildminds.liveengine.fauna.drive.PreyDrive;
import com.wildminds.liveengine.fauna.drive.RescueDrive;
import com.wildminds.liveengine.fauna.drive.RestDrive;
import com.wildminds.liveengine.fauna.drive.RivalDrive;
import com.wildminds.liveengine.fauna.drive.SniffDrive;
import com.wildminds.liveengine.fauna.drive.SpaceDrive;
import com.wildminds.liveengine.fauna.drive.SparDrive;
import com.wildminds.liveengine.fauna.drive.StuckDrive;
import com.wildminds.liveengine.fauna.drive.ThreatDrive;
import com.wildminds.liveengine.fauna.drive.WanderDrive;
import com.wildminds.liveengine.fauna.drive.WarnDrive;
import com.wildminds.liveengine.fauna.know.Beckons;
import com.wildminds.liveengine.fauna.know.Bedding;
import com.wildminds.liveengine.fauna.know.Chests;
import com.wildminds.liveengine.fauna.know.Larder;
import com.wildminds.liveengine.fauna.know.Noises;
import com.wildminds.liveengine.fauna.know.Places;
import com.wildminds.liveengine.fauna.know.Territory;
import com.wildminds.liveengine.platform.Logs;

public final class Natures {
   private static final Nature STANDARD = Nature.builder("standard")
      .pursue(CommandDrive::new, Obey::new, ObeyHandoff::new, Halter.class)
      .pursue(BuckDrive::new, Buck::new, BuckHandoff::new, Halter.class)
      .pursue(ThreatDrive::new, Flee::new, FleeHandoff::new)
      .pursue(WarnDrive::new, Warn::new, WarnHandoff::new)
      .pursue(StuckDrive::new, Unstick::new, UnstickHandoff::new)
      .pursue(PreyDrive::new, Hunt::new, HuntHandoff::new, Arms.class)
      .pursue(ForageDrive::new, Forage::new, ForageHandoff::new, Gullet.class)
      .pursue(BegDrive::new, Solicit::new, SolicitHandoff::new, Halter.class)
      .pursue(SniffDrive::new, Solicit::new, SniffHandoff::new, Halter.class)
      .pursue(EnmityDrive::new, Hunt::new, FightHandoff::new, Arms.class)
      .pursue(RivalDrive::new, Contest::new, ContestHandoff::new, Arms.class)
      .pursue(SpaceDrive::new, Shoo::new, ShooHandoff::new)
      .pursue(PackDrive::new, Rejoin::new, RejoinHandoff::new)
      .pursue(FriendDrive::new, Escort::new, EscortHandoff::new)
      .pursue(PlayDrive::new, Play::new, PlayHandoff::new)
      .pursue(SparDrive::new, Spar::new, SparHandoff::new, Arms.class, Halter.class)
      .pursue(RestDrive::new, Rest::new, RestHandoff::new)
      .pursue(NoiseDrive::new, Investigate::new, InvestigateHandoff::new)
      .pursue(ExploreDrive::new, Explore::new, ExploreHandoff::new)
      .pursue(WanderDrive::new, Wander::new, WanderHandoff::new)
      .faculty(Noises::new)
      .faculty(Bedding::new)
      .faculty(Territory::new)
      .faculty(Larder::new)
      .faculty(Places::new)
      .build();
   private static final Nature UNRIDEABLE = STANDARD.without("unrideable", "buck");
   private static final Nature CATALOGUE = STANDARD.extend("catalogue")
      .pursue(LoafDrive::new, Loaf::new, LoafHandoff::new)
      .faculty(Chests::new)
      .pursue(PerchDrive::new, Perch::new, PerchHandoff::new, Halter.class)
      .faculty(Beckons::new)
      .pursue(PilferDrive::new, Pilfer::new, PilferHandoff::new, Gullet.class)
      .pursue(BringDrive::new, Bring::new, BringHandoff::new, Halter.class)
      .pursue(RescueDrive::new, Rescue::new, RescueHandoff::new, Halter.class)
      .build();
   private static final Map<String, List<String>> CATALOGUE_FACULTIES = Map.of("loaf", List.of("chests"), "perch", List.of("beckons"));
   private static final Logger LOGGER = Logs.get("Natures");
   private static final Nature GRAZER = Nature.builder("grazer")
      .pursue(ThreatDrive::new, Flee::new, FleeHandoff::new)
      .pursue(WarnDrive::new, Warn::new, WarnHandoff::new)
      .pursue(StuckDrive::new, Unstick::new, UnstickHandoff::new)
      .pursue(SpaceDrive::new, Shoo::new, ShooHandoff::new)
      .pursue(PackDrive::new, Rejoin::new, RejoinHandoff::new)
      .pursue(FriendDrive::new, Escort::new, EscortHandoff::new)
      .pursue(PlayDrive::new, Play::new, PlayHandoff::new)
      .pursue(RestDrive::new, Rest::new, RestHandoff::new)
      .pursue(NoiseDrive::new, Investigate::new, InvestigateHandoff::new)
      .pursue(ExploreDrive::new, Explore::new, ExploreHandoff::new)
      .pursue(WanderDrive::new, Wander::new, WanderHandoff::new)
      .faculty(Noises::new)
      .faculty(Bedding::new)
      .faculty(Places::new)
      .build();

   private Natures() {
   }

   public static Nature standard() {
      return STANDARD;
   }

   public static Nature unrideable() {
      return UNRIDEABLE;
   }

   public static Nature grazer() {
      return GRAZER;
   }

   public static Nature catalogue() {
      return CATALOGUE;
   }

   public static Nature shape(Nature base, SpeciesProfile.DriveSet drives, String species) {
      if (drives.isNone()) {
         return base;
      } else {
         Nature out = base;
         List<String> drop = new ArrayList<>();

         for (String id : drives.without()) {
            if (base.ids().contains(id)) {
               drop.add(id);
            } else {
               LOGGER.warn("[Natures] {}: drives.without names '{}', which {} does not pursue", new Object[]{species, id, base.name()});
            }
         }

         if (!drop.isEmpty()) {
            out = base.without(base.name() + "-" + String.join("-", drop), drop.toArray(String[]::new));
         }

         List<String> add = new ArrayList<>();

         for (String idx : drives.with()) {
            if (!out.ids().contains(idx)) {
               if (CATALOGUE.recipeOf(idx) != null) {
                  add.add(idx);
               } else {
                  LOGGER.warn("[Natures] {}: drives.with names '{}', which the catalogue does not compose", species, idx);
               }
            }
         }

         if (add.isEmpty()) {
            return out;
         } else {
            Nature.Builder builder = out.extend(out.name() + "+" + String.join("+", add));

            for (String idxx : add) {
               builder.pursue(idxx, CATALOGUE.recipeOf(idxx), CATALOGUE.needsOf(idxx));

               for (String faculty : CATALOGUE_FACULTIES.getOrDefault(idxx, List.of())) {
                  builder.facultyIfAbsent(faculty, CATALOGUE.facultyRecipeOf(faculty));
               }
            }

            return builder.build();
         }
      }
   }
}
