package pifini20bit.dominanceambitionbookofdragons.config;

import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec.Builder;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import org.apache.commons.lang3.tuple.Pair;

public class ModCommonConfig {
   public static final ModConfigSpec SPEC;
   public static final ModCommonConfig INSTANCE;
   public final BooleanValue qteTapAssist;
   public final BooleanValue dragonsSetFire;
   public final BooleanValue dragonsBreakBlocks;
   public final BooleanValue grabPlayers;
   public final DoubleValue strangerReaction;
   public final BooleanValue incapacitation;
   public final BooleanValue windEnabled;
   public final DoubleValue windFullStrength;
   public final DoubleValue windTaper;
   public final DoubleValue windFlight;
   public final DoubleValue windLean;
   public final DoubleValue windSway;
   public final DoubleValue windMembranes;
   public final DoubleValue windAttacks;

   private ModCommonConfig(Builder builder) {
      builder.comment("Dragons Common Settings").push("common");
      this.qteTapAssist = builder.comment(
            new String[]{"Accessibility: holding a direction in tap-driven QTEs auto-taps at a fixed", "cadence instead of requiring rapid key drumming"}
         )
         .translation("dominanceambitionbookofdragons.config.qteTapAssist")
         .define("qteTapAssist", false);
      builder.pop();
      builder.comment(
            new String[]{
               "What dragons may do to the terrain. Each breath attack authors its own",
               "sets_fire / breaks_blocks; these switches take precedence and can only forbid."
            }
         )
         .push("griefing");
      this.dragonsSetFire = builder.comment("Dragon attacks and abilities may set fire to blocks. The mobGriefing game rule also applies")
         .translation("dominanceambitionbookofdragons.config.dragonsSetFire")
         .define("dragonsSetFire", false);
      this.dragonsBreakBlocks = builder.comment("Dragon attacks may break blocks (explosive impacts). The mobGriefing game rule also applies")
         .translation("dominanceambitionbookofdragons.config.dragonsBreakBlocks")
         .define("dragonsBreakBlocks", false);
      builder.pop();
      builder.comment("What a dragon's grip may take. Players are taken only where the server allows PvP.").push("grabbing");
      this.grabPlayers = builder.comment("A dragon's grip may take players")
         .translation("dominanceambitionbookofdragons.config.grabPlayers")
         .define("grabPlayers", true);
      builder.pop();
      builder.comment("How dragons treat creatures from other mods.").push("creatures");
      this.strangerReaction = builder.comment(
            new String[]{
               "How strongly a dragon fears, dislikes or attacks a creature from another mod that is not",
               "after it, as a share of its normal reaction. 1.0 is the full reaction, 0.0 ignores it"
            }
         )
         .translation("dominanceambitionbookofdragons.config.strangerReaction")
         .defineInRange("strangerReaction", 1.0, 0.0, 1.0);
      builder.pop();
      builder.comment("What happens to a tamed dragon at low health.").push("tames");
      this.incapacitation = builder.comment(
            new String[]{"A tamed dragon collapses at low health and recovers, instead of dying.", "Off: a tamed dragon dies like any other creature"}
         )
         .translation("dominanceambitionbookofdragons.config.incapacitation")
         .define("incapacitation", true);
      builder.pop();
      builder.comment("How Living Wind's wind works on dragons, when Living Wind is installed.").push("livingwind");
      this.windEnabled = builder.comment("Living Wind's wind works on dragons and their attacks")
         .translation("dominanceambitionbookofdragons.config.wind.enabled")
         .define("enabled", true);
      this.windFullStrength = builder.comment("The Living Wind strength from which the wind works whole; a weaker wind works less")
         .translation("dominanceambitionbookofdragons.config.wind.fullStrength")
         .defineInRange("fullStrength", 1.15, 0.1, 3.0);
      this.windTaper = builder.comment(
            new String[]{
               "How much less a weaker wind works: 0 works every wind whole, 2 works a wind at half",
               "the full strength at a quarter, higher softens light winds more"
            }
         )
         .translation("dominanceambitionbookofdragons.config.wind.taper")
         .defineInRange("taper", 2.0, 0.0, 5.0);
      this.windFlight = builder.comment("How much the wind carries a flying dragon off its line")
         .translation("dominanceambitionbookofdragons.config.wind.flight")
         .defineInRange("flight", 1.0, 0.0, 2.0);
      this.windLean = builder.comment("How much the wind turns and leans a flying dragon as it is drawn")
         .translation("dominanceambitionbookofdragons.config.wind.lean")
         .defineInRange("lean", 1.0, 0.0, 2.0);
      this.windSway = builder.comment("How much the wind sways tails and necks hanging loose")
         .translation("dominanceambitionbookofdragons.config.wind.sway")
         .defineInRange("sway", 1.0, 0.0, 2.0);
      this.windMembranes = builder.comment("How much the wind flutters open wing membranes")
         .translation("dominanceambitionbookofdragons.config.wind.membranes")
         .defineInRange("membranes", 1.0, 0.0, 2.0);
      this.windAttacks = builder.comment("How much the wind carries breath, its particles and shots")
         .translation("dominanceambitionbookofdragons.config.wind.attacks")
         .defineInRange("attacks", 1.0, 0.0, 2.0);
      builder.pop();
   }

   public static boolean dragonsMaySetFire() {
      try {
         return (Boolean)INSTANCE.dragonsSetFire.get();
      } catch (NullPointerException | IllegalStateException var1) {
         return true;
      }
   }

   public static boolean dragonsMayBreakBlocks() {
      try {
         return (Boolean)INSTANCE.dragonsBreakBlocks.get();
      } catch (NullPointerException | IllegalStateException var1) {
         return true;
      }
   }

   public static float strangerReactionShare() {
      try {
         return ((Double)INSTANCE.strangerReaction.get()).floatValue();
      } catch (NullPointerException | IllegalStateException var1) {
         return 1.0F;
      }
   }

   public static boolean incapacitationOn() {
      try {
         return (Boolean)INSTANCE.incapacitation.get();
      } catch (NullPointerException | IllegalStateException var1) {
         return true;
      }
   }

   public static double wind(DoubleValue value, double absent) {
      try {
         return (Double)value.get();
      } catch (NullPointerException | IllegalStateException var4) {
         return absent;
      }
   }

   public static boolean windOn() {
      try {
         return (Boolean)INSTANCE.windEnabled.get();
      } catch (NullPointerException | IllegalStateException var1) {
         return true;
      }
   }

   public static boolean dragonsMayGrabPlayers() {
      try {
         return (Boolean)INSTANCE.grabPlayers.get();
      } catch (NullPointerException | IllegalStateException var1) {
         return true;
      }
   }

   public static boolean isQteTapAssistEnabled() {
      try {
         return (Boolean)INSTANCE.qteTapAssist.get();
      } catch (NullPointerException | IllegalStateException var1) {
         return false;
      }
   }

   static {
      Pair<ModCommonConfig, ModConfigSpec> pair = new Builder().configure(ModCommonConfig::new);
      INSTANCE = (ModCommonConfig)pair.getLeft();
      SPEC = (ModConfigSpec)pair.getRight();
   }
}
