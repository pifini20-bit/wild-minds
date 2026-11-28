package pifini20bit.dominanceambitionbookofdragons.config;

import com.wildminds.liveengine.config.RideSettings;
import com.wildminds.liveengine.config.WindSettings;
import com.wildminds.liveengine.config.WorldRules;
import com.wildminds.liveengine.config.RideSettings.Source;

public final class DragonSettings {
   private DragonSettings() {
   }

   public static void install() {
      RideSettings.install("dominanceambitionbookofdragons", new DragonSettings.Ride());
      WorldRules.install(new DragonSettings.World());
      WindSettings.install(new DragonSettings.Wind());
   }

   private static final class Ride implements Source {
      public boolean sprintToggles() {
         return ModClientConfig.isSprintToggleMode();
      }

      public boolean cameraRoll() {
         return ModClientConfig.isCameraRollEnabled();
      }

      public double thirdPersonDistance() {
         return ModClientConfig.getThirdPersonDistance();
      }

      public double firstPersonFovOffset() {
         return ModClientConfig.getFirstPersonFovOffset();
      }

      public boolean barrelRoll() {
         return ModClientConfig.isBarrelRollEnabled();
      }

      public boolean speedFov() {
         return ModClientConfig.isSpeedFovEffectEnabled();
      }

      public double speedFovStrength() {
         return ModClientConfig.getSpeedFovEffectStrength();
      }

      public double mouseSensitivity() {
         return ModClientConfig.getDragonMouseSensitivity();
      }

      public boolean ridesInFirstPerson() {
         return ModClientConfig.getRidingCameraPerspective() == ModClientConfig.CameraPerspective.FIRST_PERSON;
      }

      public boolean remembersLastPerspective() {
         return ModClientConfig.isRememberLastCameraPerspective();
      }

      public boolean cameraLooseFollow() {
         return ModClientConfig.isCameraLooseFollowEnabled();
      }

      public double cinematicRotStiffness() {
         return ModClientConfig.getCinematicRotStiffness();
      }

      public double cinematicRotDamping() {
         return ModClientConfig.getCinematicRotDamping();
      }

      public double cinematicPosStiffness() {
         return ModClientConfig.getCinematicPosStiffness();
      }

      public double cinematicPosDamping() {
         return ModClientConfig.getCinematicPosDamping();
      }

      public double cinematicRotLooseness() {
         return ModClientConfig.getCinematicRotLooseness();
      }

      public double cinematicPosLoosenessLateral() {
         return ModClientConfig.getCinematicPosLoosenessLateral();
      }

      public double cinematicPosLoosenessForward() {
         return ModClientConfig.getCinematicPosLoosenessForward();
      }

      public boolean proceduralRig() {
         return ModClientConfig.isProceduralRigEnabled();
      }

      public boolean turbulence() {
         return ModClientConfig.isTurbulenceEnabled();
      }

      public double turbulenceStrength() {
         return ModClientConfig.getTurbulenceStrength();
      }

      public boolean speedLines() {
         return ModClientConfig.isSpeedLinesEnabled();
      }

      public double viewSwingSeconds() {
         return ModClientConfig.getViewSwingSeconds();
      }
   }

   private static final class Wind implements com.wildminds.liveengine.config.WindSettings.Source {
      public boolean enabled() {
         return ModCommonConfig.windOn();
      }

      public double fullStrength() {
         return ModCommonConfig.wind(ModCommonConfig.INSTANCE.windFullStrength, 1.15);
      }

      public double taper() {
         return ModCommonConfig.wind(ModCommonConfig.INSTANCE.windTaper, 2.0);
      }

      public double flight() {
         return ModCommonConfig.wind(ModCommonConfig.INSTANCE.windFlight, 1.0);
      }

      public double lean() {
         return ModCommonConfig.wind(ModCommonConfig.INSTANCE.windLean, 1.0);
      }

      public double sway() {
         return ModCommonConfig.wind(ModCommonConfig.INSTANCE.windSway, 1.0);
      }

      public double membranes() {
         return ModCommonConfig.wind(ModCommonConfig.INSTANCE.windMembranes, 1.0);
      }

      public double attacks() {
         return ModCommonConfig.wind(ModCommonConfig.INSTANCE.windAttacks, 1.0);
      }
   }

   private static final class World implements com.wildminds.liveengine.config.WorldRules.Source {
      public boolean maySetFire() {
         return ModCommonConfig.dragonsMaySetFire();
      }

      public boolean mayBreakBlocks() {
         return ModCommonConfig.dragonsMayBreakBlocks();
      }

      public boolean qteTapAssist() {
         return ModCommonConfig.isQteTapAssistEnabled();
      }

      public boolean grabPlayers() {
         return ModCommonConfig.dragonsMayGrabPlayers();
      }

      public float strangerShare() {
         return ModCommonConfig.strangerReactionShare();
      }

      public boolean incapacitation() {
         return ModCommonConfig.incapacitationOn();
      }
   }
}
