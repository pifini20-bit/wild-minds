package pifini20bit.dominanceambitionbookofdragons.client.gui.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import com.wildminds.liveengine.interop.Winds;
import com.wildminds.liveengine.platform.Services;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec.ConfigValue;
import com.wildminds.port.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import pifini20bit.dominanceambitionbookofdragons.client.DevTools;
import pifini20bit.dominanceambitionbookofdragons.client.gui.hud.HudPlacesScreen;
import pifini20bit.dominanceambitionbookofdragons.client.gui.hud.Reticles;
import pifini20bit.dominanceambitionbookofdragons.config.ModClientConfig;
import pifini20bit.dominanceambitionbookofdragons.config.ModCommonConfig;

public class DragonConfigScreen extends Screen {
   private final Screen parent;
   private ConfigList list;
   private final Map<List<String>, Object> clientBefore = ConfigList.read(ModClientConfig.SPEC);
   private final Map<List<String>, Object> commonBefore = ConfigList.read(ModCommonConfig.SPEC);
   private static final int LIST_TOP = 32;
   private static final int LIST_BOTTOM_MARGIN = 32;
   private static final List<String> COLORS = List.of("#FFFFFF", "#FF6A40", "#FF4040", "#FFD040", "#60FF60", "#40E0FF", "#4080FF", "#FF60FF");

   public DragonConfigScreen(Screen parent) {
      this(Component.translatable("dominanceambitionbookofdragons.config.title"), parent);
   }

   protected DragonConfigScreen(Component title, Screen parent) {
      super(title);
      this.parent = parent;
   }

   protected void init() {
      this.list = new ConfigList(this.minecraft, this.width, this.height, 32, this.height - 32);
      this.populate(this.list);
      this.addRenderableWidget(this.list);
      int buttons = 2;
      int gap = 10;
      int buttonWidth = (ConfigList.rowWidth(this.width) - gap) / buttons;
      int left = this.width / 2 - (buttons * buttonWidth + gap) / 2;
      int y = this.height - 27;
      this.addRenderableWidget(
         Button.builder(Component.translatable("dominanceambitionbookofdragons.config.defaults"), button -> this.resetToDefaults())
            .bounds(left, y, buttonWidth, 20)
            .build()
      );
      this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose()).bounds(left + buttonWidth + gap, y, buttonWidth, 20).build());
   }

   protected void populate(ConfigList list) {
      final ModClientConfig client = ModClientConfig.INSTANCE;
      ModCommonConfig common = ModCommonConfig.INSTANCE;
      list.header(Component.translatable("dominanceambitionbookofdragons.config.section.riding"), null);
      list.row(
         ConfigList.cycle(
            client.sprintMode,
            "dominanceambitionbookofdragons.config.sprintmode",
            ModClientConfig.SprintMode.values(),
            mode -> Component.translatable("dominanceambitionbookofdragons.config.sprintmode." + mode.name().toLowerCase(Locale.ROOT))
         ),
         ConfigList.toggle(client.barrelRollEnabled, "dominanceambitionbookofdragons.config.barrelroll")
      );
      list.wide(ConfigList.slider(client.dragonMouseSensitivity, "dominanceambitionbookofdragons.config.dragonmousesensitivity", 0.1, 10.0, 0.1, 1));
      list.header(Component.translatable("dominanceambitionbookofdragons.config.section.camera"), null);
      list.row(
         ConfigList.cycle(
            client.ridingCameraPerspective,
            "dominanceambitionbookofdragons.config.ridingcamera",
            ModClientConfig.CameraPerspective.values(),
            mode -> Component.translatable(
               mode == ModClientConfig.CameraPerspective.FIRST_PERSON
                  ? "dominanceambitionbookofdragons.config.ridingcamera.firstperson"
                  : "dominanceambitionbookofdragons.config.ridingcamera.thirdperson"
            )
         ),
         ConfigList.toggle(client.rememberLastCameraPerspective, "dominanceambitionbookofdragons.config.remembercamera")
      );
      list.row(
         ConfigList.toggle(client.cameraRollEnabled, "dominanceambitionbookofdragons.config.cameraroll"),
         ConfigList.toggle(client.speedFovEffectEnabled, "dominanceambitionbookofdragons.config.speedfov")
      );
      list.row(
         ConfigList.slider(client.thirdPersonDistance, "dominanceambitionbookofdragons.config.thirdpersondistance", 4.0, 100.0, 0.5, 1),
         ConfigList.slider(client.firstPersonFovOffset, "dominanceambitionbookofdragons.config.fovoffset", -50.0, 50.0, 1.0, 0)
      );
      list.wide(ConfigList.slider(client.speedFovEffectStrength, "dominanceambitionbookofdragons.config.speedfovstrength", 0.0, 10.0, 0.1, 1));
      list.row(
         ConfigList.toggle(client.turbulenceEnabled, "dominanceambitionbookofdragons.config.turbulence"),
         ConfigList.toggle(client.speedLinesEnabled, "dominanceambitionbookofdragons.config.speedlines")
      );
      list.wide(ConfigList.slider(client.turbulenceStrength, "dominanceambitionbookofdragons.config.turbulencestrength", 0.0, 3.0, 0.1, 1));
      list.wide(ConfigList.slider(client.viewSwingSeconds, "dominanceambitionbookofdragons.config.viewswing", 0.1, 3.0, 0.05, 2));
      list.header(
         Component.translatable("dominanceambitionbookofdragons.config.section.reticles"),
         Component.translatable("dominanceambitionbookofdragons.config.section.reticles.note")
      );
      this.reticle(list, client.playerReticle, "player");
      list.header(Component.translatable("dominanceambitionbookofdragons.config.section.animation"), null);
      list.wide(ConfigList.toggle(client.proceduralRigEnabled, "dominanceambitionbookofdragons.config.proceduralrig"));
      if (!Services.platform().isProduction()) {
         this.styles(list);
      }

      if (Winds.present()) {
         this.wind(list);
      }

      list.header(Component.translatable("dominanceambitionbookofdragons.config.section.sound"), null);
      list.wide(ConfigList.toggle(client.plushSoundsEnabled, "dominanceambitionbookofdragons.config.plushsounds"));
      list.header(Component.translatable("dominanceambitionbookofdragons.config.section.book"), null);
      list.wide(ConfigList.toggle(client.readableBookFont, "dominanceambitionbookofdragons.config.readablebook"));
      list.wide(ConfigList.toggle(client.bookNewMarks, "dominanceambitionbookofdragons.config.newmarks"));
      list.wide(ConfigList.toggle(client.askPopups, "dominanceambitionbookofdragons.config.askpopups"));
      list.wide(ConfigList.slider(client.askRepeatSeconds, "dominanceambitionbookofdragons.config.askrepeat", 0.0, 120.0, 1.0, 0));
      list.wide(
         new ConfigList.Option() {
            @Override
            public AbstractWidget build(int x, int width) {
               return Button.builder(
                     Component.translatable("dominanceambitionbookofdragons.config.hud.move"),
                     button -> DragonConfigScreen.this.minecraft.gui.setScreen(new HudPlacesScreen(DragonConfigScreen.this))
                  )
                  .bounds(x, 0, width, 20)
                  .build();
            }

            @Override
            public void reset() {
               client.pinnedHud.reset();
               client.stripHud.reset();
               client.buckingHud.reset();
            }
         }
      );
      list.header(
         Component.translatable("dominanceambitionbookofdragons.config.section.cinematic"),
         Component.translatable("dominanceambitionbookofdragons.config.section.cinematic.note")
      );
      list.wide(ConfigList.toggle(client.dragonCameraLooseFollow, "dominanceambitionbookofdragons.config.cinematic"));
      list.row(
         ConfigList.slider(client.cinematicRotStiffness, "dominanceambitionbookofdragons.config.cinematic.rotstiffness", 0.0, 100.0, 1.0, 0),
         ConfigList.slider(client.cinematicRotDamping, "dominanceambitionbookofdragons.config.cinematic.rotdamping", 0.0, 100.0, 1.0, 0)
      );
      list.row(
         ConfigList.slider(client.cinematicPosStiffness, "dominanceambitionbookofdragons.config.cinematic.posstiffness", 0.0, 100.0, 1.0, 0),
         ConfigList.slider(client.cinematicPosDamping, "dominanceambitionbookofdragons.config.cinematic.posdamping", 0.0, 100.0, 1.0, 0)
      );
      list.row(
         ConfigList.slider(client.cinematicRotLooseness, "dominanceambitionbookofdragons.config.cinematic.rotlooseness", 0.0, 1.0, 0.05, 2),
         ConfigList.slider(client.cinematicPosLoosenessLateral, "dominanceambitionbookofdragons.config.cinematic.poslooseness.lateral", 0.0, 1.0, 0.05, 2)
      );
      list.wide(
         ConfigList.slider(client.cinematicPosLoosenessForward, "dominanceambitionbookofdragons.config.cinematic.poslooseness.forward", 0.0, 1.0, 0.05, 2)
      );
      list.header(
         Component.translatable("dominanceambitionbookofdragons.config.section.gameplay"),
         Component.translatable("dominanceambitionbookofdragons.config.section.server.note")
      );
      list.row(
         ConfigList.toggle(common.dragonsSetFire, "dominanceambitionbookofdragons.config.dragonsSetFire"),
         ConfigList.toggle(common.dragonsBreakBlocks, "dominanceambitionbookofdragons.config.dragonsBreakBlocks")
      );
      list.wide(ConfigList.toggle(common.qteTapAssist, "dominanceambitionbookofdragons.config.qteTapAssist"));
      list.wide(ConfigList.toggle(common.grabPlayers, "dominanceambitionbookofdragons.config.grabPlayers"));
      list.wide(ConfigList.slider(common.strangerReaction, "dominanceambitionbookofdragons.config.strangerReaction", 0.0, 1.0, 0.05, 2));
      list.wide(ConfigList.toggle(common.incapacitation, "dominanceambitionbookofdragons.config.incapacitation"));
      list.header(
         Component.translatable("dominanceambitionbookofdragons.config.section.debug"),
         Component.translatable("dominanceambitionbookofdragons.config.section.server.note")
      );
      Consumer<Screen> crucible = DevTools.crucible;
      if (crucible != null) {
         list.widget(
            Button.builder(Component.translatable("dominanceambitionbookofdragons.config.crucible"), button -> crucible.accept(this))
               .bounds(0, 0, 310, 20)
               .build()
         );
      }
   }

   private void reticle(ConfigList list, ModClientConfig.Reticle reticle, String which) {
      String key = "dominanceambitionbookofdragons.config.reticle." + which;
      List<String> styles = Reticles.styles();
      list.row(
         ConfigList.toggle(reticle.shown, key),
         choice(
            reticle.style,
            key + ".style",
            styles,
            style -> Reticles.SHAPES.contains(style)
               ? Component.translatable("dominanceambitionbookofdragons.config.reticle.style." + style)
               : Component.literal(style)
         )
      );
      list.row(
         choice(
            reticle.color,
            key + ".color",
            COLORS,
            color -> Component.translatable("dominanceambitionbookofdragons.config.reticle.color." + color.substring(1).toLowerCase(Locale.ROOT))
         ),
         ConfigList.slider(reticle.size, key + ".size", 4.0, 48.0, 1.0, 0)
      );
      list.wide(ConfigList.slider(reticle.opacity, key + ".opacity", 0.1, 1.0, 0.05, 2));
   }

   private static ConfigList.Option choice(
      final ConfigValue<String> value, final String key, final List<String> values, final Function<String, Component> label
   ) {
      return new ConfigList.Option() {
         @Override
         public AbstractWidget build(int x, int width) {
            List<String> all = new ArrayList<>(values);
            if (!all.contains(value.get())) {
               all.add(0, (String)value.get());
            }

            return CycleButton.builder(v -> (Component)(values.contains(v) ? label.apply(v) : Component.literal(v)))
               .withValues(all)
               .withInitialValue((String)value.get())
               .create(x, 0, width, 20, Component.translatable(key), (button, v) -> value.set(v));
         }

         @Override
         public void reset() {
            value.set((String)value.getDefault());
         }
      };
   }

   private void styles(ConfigList list) {
      list.header(
         Component.translatable("dominanceambitionbookofdragons.config.section.styles"),
         Component.translatable("dominanceambitionbookofdragons.config.section.styles.note")
      );
      list.wide(
         new ConfigList.Option() {
            @Override
            public AbstractWidget build(int x, int width) {
               return Button.builder(
                     Component.translatable("dominanceambitionbookofdragons.config.styles.open"),
                     button -> DragonConfigScreen.this.minecraft.gui.setScreen(new DragonStylesScreen(DragonConfigScreen.this))
                  )
                  .bounds(x, 0, width, 20)
                  .build();
            }

            @Override
            public void reset() {
            }
         }
      );
   }

   private void wind(ConfigList list) {
      list.header(Component.translatable("dominanceambitionbookofdragons.config.section.wind"), null);
      list.wide(
         new ConfigList.Option() {
            @Override
            public AbstractWidget build(int x, int width) {
               return Button.builder(
                     Component.translatable("dominanceambitionbookofdragons.config.wind.open"),
                     button -> DragonConfigScreen.this.minecraft.gui.setScreen(new WindCompatScreen(DragonConfigScreen.this))
                  )
                  .bounds(x, 0, width, 20)
                  .build();
            }

            @Override
            public void reset() {
               ModCommonConfig wind = ModCommonConfig.INSTANCE;
               wind.windEnabled.set((Boolean)wind.windEnabled.getDefault());

               for (DoubleValue value : List.of(
                  wind.windFullStrength, wind.windTaper, wind.windFlight, wind.windLean, wind.windSway, wind.windMembranes, wind.windAttacks
               )) {
                  value.set((Double)value.getDefault());
               }
            }
         }
      );
   }

   private void resetToDefaults() {
      double scroll = this.list.getScrollAmount();
      this.list.resetAll();
      this.rebuildWidgets();
      this.list.setScrollAmount(scroll);
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
      this.renderBackground(graphics);
      super.extractRenderState(graphics, mouseX, mouseY, partialTick);
      graphics.centeredText(this.font, this.title, this.width / 2, 12, 16777215);
   }

   public void onClose() {
      ConfigList.saveChanged(ModClientConfig.SPEC, this.clientBefore);
      ConfigList.saveChanged(ModCommonConfig.SPEC, this.commonBefore);
      this.minecraft.gui.setScreen(this.parent);
   }
}
