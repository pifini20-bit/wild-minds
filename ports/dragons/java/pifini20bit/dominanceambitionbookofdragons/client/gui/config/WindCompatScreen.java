package pifini20bit.dominanceambitionbookofdragons.client.gui.config;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pifini20bit.dominanceambitionbookofdragons.config.ModCommonConfig;

public class WindCompatScreen extends DragonConfigScreen {
   public WindCompatScreen(Screen parent) {
      super(Component.translatable("dominanceambitionbookofdragons.config.section.wind"), parent);
   }

   @Override
   protected void populate(ConfigList list) {
      ModCommonConfig common = ModCommonConfig.INSTANCE;
      list.header(
         Component.translatable("dominanceambitionbookofdragons.config.section.wind.response"),
         Component.translatable("dominanceambitionbookofdragons.config.section.wind.note")
      );
      list.wide(ConfigList.toggle(common.windEnabled, "dominanceambitionbookofdragons.config.wind.enabled"));
      list.row(
         ConfigList.slider(common.windFullStrength, "dominanceambitionbookofdragons.config.wind.fullStrength", 0.1, 3.0, 0.05, 2),
         ConfigList.slider(common.windTaper, "dominanceambitionbookofdragons.config.wind.taper", 0.0, 5.0, 0.1, 1)
      );
      list.header(Component.translatable("dominanceambitionbookofdragons.config.section.wind.effects"), null);
      list.row(
         ConfigList.slider(common.windFlight, "dominanceambitionbookofdragons.config.wind.flight", 0.0, 2.0, 0.05, 2),
         ConfigList.slider(common.windLean, "dominanceambitionbookofdragons.config.wind.lean", 0.0, 2.0, 0.05, 2)
      );
      list.row(
         ConfigList.slider(common.windSway, "dominanceambitionbookofdragons.config.wind.sway", 0.0, 2.0, 0.05, 2),
         ConfigList.slider(common.windMembranes, "dominanceambitionbookofdragons.config.wind.membranes", 0.0, 2.0, 0.05, 2)
      );
      list.wide(ConfigList.slider(common.windAttacks, "dominanceambitionbookofdragons.config.wind.attacks", 0.0, 2.0, 0.05, 2));
   }
}
