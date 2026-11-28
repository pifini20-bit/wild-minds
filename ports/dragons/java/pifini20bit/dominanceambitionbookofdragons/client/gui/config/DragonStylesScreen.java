package pifini20bit.dominanceambitionbookofdragons.client.gui.config;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pifini20bit.dominanceambitionbookofdragons.client.DragonStyles;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClassProgress;
import pifini20bit.dominanceambitionbookofdragons.config.ModClientConfig;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;

public class DragonStylesScreen extends DragonConfigScreen {
   public DragonStylesScreen(Screen parent) {
      super(Component.translatable("dominanceambitionbookofdragons.config.section.styles"), parent);
   }

   @Override
   protected void populate(ConfigList list) {
      list.header(Component.translatable("dominanceambitionbookofdragons.config.section.styles.note"), null);
      list.row(
         this.button("dominanceambitionbookofdragons.config.styles.allbod", () -> setStyles(false)),
         this.button("dominanceambitionbookofdragons.config.styles.allnbd", () -> setStyles(true))
      );

      for (DragonType dragon : DragonType.present()) {
         if (ClassProgress.shown(dragon)) {
            list.wide(style(dragon));
         }
      }
   }

   private ConfigList.Option button(final String key, final Runnable action) {
      return new ConfigList.Option() {
         @Override
         public AbstractWidget build(int x, int width) {
            return Button.builder(Component.translatable(key), b -> {
               action.run();
               DragonStylesScreen.this.rebuildWidgets();
            }).bounds(x, 0, width, 20).build();
         }

         @Override
         public void reset() {
         }
      };
   }

   private static ConfigList.Option style(final DragonType dragon) {
      final String id = dragon.getSerializedName();
      final boolean available = DragonStyles.hasNbd(id);
      return new ConfigList.Option() {
         @Override
         public AbstractWidget build(int x, int width) {
            CycleButton<Boolean> button = CycleButton.builder(
                  nbd -> Component.translatable(nbd ? "dominanceambitionbookofdragons.config.styles.nbd" : "dominanceambitionbookofdragons.config.styles.bod")
               )
               .withValues(new Boolean[]{false, true})
               .withInitialValue(available && ModClientConfig.isNbd(id))
               .withTooltip(v -> available ? null : Tooltip.create(Component.translatable("dominanceambitionbookofdragons.config.styles.missing")))
               .create(x, 0, width, 20, dragon.getEntityType().getDescription(), (b, nbd) -> DragonStylesScreen.setStyle(id, nbd));
            button.active = available;
            return button;
         }

         @Override
         public void reset() {
            DragonStylesScreen.setStyle(id, false);
         }
      };
   }

   private static void setStyle(String dragon, boolean nbd) {
      Set<String> chosen = new TreeSet<>((Collection<? extends String>)ModClientConfig.INSTANCE.nbdDragons.get());
      if (nbd) {
         chosen.add(dragon);
      } else {
         chosen.remove(dragon);
      }

      ModClientConfig.INSTANCE.nbdDragons.set(List.copyOf(chosen));
   }

   private static void setStyles(boolean nbd) {
      Set<String> chosen = new TreeSet<>();
      if (nbd) {
         for (DragonType dragon : DragonType.present()) {
            if (DragonStyles.hasNbd(dragon.getSerializedName())) {
               chosen.add(dragon.getSerializedName());
            }
         }
      }

      ModClientConfig.INSTANCE.nbdDragons.set(List.copyOf(chosen));
   }
}
