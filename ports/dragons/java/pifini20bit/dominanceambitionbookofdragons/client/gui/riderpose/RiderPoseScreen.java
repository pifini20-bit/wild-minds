package pifini20bit.dominanceambitionbookofdragons.client.gui.riderpose;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import com.wildminds.liveengine.anim.core.molang.SpringChannelSpec.Channel;
import com.wildminds.liveengine.anim.core.molang.SpringChannelSpec.Spring;
import com.wildminds.liveengine.ride.client.PoseView;
import com.wildminds.liveengine.ride.render.RiderAnimator;
import com.wildminds.liveengine.ride.render.RiderBone;
import com.wildminds.liveengine.ride.render.RiderPoseProfile;
import com.wildminds.liveengine.ride.render.RiderBone.Dof;
import com.wildminds.liveengine.ride.render.RiderQueries.Var;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

public class RiderPoseScreen extends Screen {
   private static final int PX = 8;
   private static final int PY = 8;
   private static final int PW = 464;
   private static final int PH = 250;
   private static final int LIST_X = 14;
   private static final int LIST_Y = 70;
   private static final int LIST_W = 140;
   private static final int ROW_H = 11;
   private static final int ROWS = 11;
   private static final int EDIT_X = 164;
   private static final int EDIT_W = 302;
   private static final int SLIDER_W = 190;
   private static final int SLIDER_H = 16;
   private static final int STEP_Y = 18;
   private final String species;
   private final RiderPoseProfile profile;
   private final CameraType previousCamera;
   private RiderPoseScreen.Tab tab = RiderPoseScreen.Tab.POSE;
   private RiderBone bone = RiderBone.TORSO;
   private String springName;
   private String channelKey;
   private RiderBone addBone = RiderBone.TORSO;
   private Dof addDof = Dof.RX;
   private RiderPoseScreen.View view = RiderPoseScreen.View.ORBIT;
   private boolean orbiting;
   private EditBox expression;
   private final List<RiderPoseScreen.ValueSlider> sliders = new ArrayList<>();
   private String status = "drag outside the panel to turn the view, wheel there to zoom | wheel over a slider nudges (shift x10) | esc closes";

   public RiderPoseScreen(String species, RiderPoseProfile profile) {
      super(Component.literal("Rider Pose"));
      this.species = species;
      this.profile = profile;
      this.previousCamera = Minecraft.getInstance().options.getCameraType();
      if (!profile.motion.springs.isEmpty()) {
         this.springName = (String)profile.motion.springs.keySet().iterator().next();
      }

      if (!profile.motion.channels.isEmpty()) {
         this.channelKey = (String)profile.motion.channels.keySet().iterator().next();
      }
   }

   protected void init() {
      this.sliders.clear();
      this.expression = null;
      Minecraft.getInstance().options.setCameraType(this.view == RiderPoseScreen.View.FRONT ? CameraType.THIRD_PERSON_FRONT : CameraType.THIRD_PERSON_BACK);
      if (this.view == RiderPoseScreen.View.ORBIT) {
         if (!PoseView.active()) {
            Minecraft mc = Minecraft.getInstance();
            PoseView.open(mc.player != null && mc.player.getVehicle() != null ? mc.player.getVehicle().getYRot() : 0.0F);
         }
      } else {
         PoseView.close();
      }

      int y = 26;
      int x = 14;

      for (RiderPoseScreen.Tab t : RiderPoseScreen.Tab.values()) {
         this.addRenderableWidget(Button.builder(Component.literal(this.tab == t ? "● " + t : t.name()), b -> {
            this.tab = t;
            this.rebuildWidgets();
         }).bounds(x, y, 86, 18).build());
         x += 88;
      }

      this.addRenderableWidget(Button.builder(Component.literal(RiderAnimator.staticPreview ? "static: ON" : "static: off"), b -> {
         RiderAnimator.staticPreview = !RiderAnimator.staticPreview;
         this.rebuildWidgets();
      }).bounds(x + 6, y, 84, 18).build());
      this.addRenderableWidget(Button.builder(Component.literal("camera: " + this.view.name().toLowerCase(Locale.ROOT)), b -> {
         this.view = RiderPoseScreen.View.values()[(this.view.ordinal() + 1) % RiderPoseScreen.View.values().length];
         this.rebuildWidgets();
      }).bounds(x + 94, y, 96, 18).build());
      switch (this.tab) {
         case POSE:
            this.initPose();
            break;
         case SPRINGS:
            this.initSprings();
            break;
         case CHANNELS:
            this.initChannels();
      }

      int by = 236;
      this.addRenderableWidget(
         Button.builder(Component.literal("SAVE " + this.species + ".json"), b -> this.status = RiderPoser.save(this.species, this.profile))
            .bounds(14, by, 170, 18)
            .build()
      );
      this.addRenderableWidget(Button.builder(Component.literal("reload from disk"), b -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal(RiderPoser.reload(this.species)));
         }

         this.onClose();
      }).bounds(188, by, 120, 18).build());
      this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> this.onClose()).bounds(312, by, 80, 18).build());
   }

   public void removed() {
      RiderAnimator.staticPreview = false;
      PoseView.close();
      Minecraft.getInstance().options.setCameraType(this.previousCamera);
      super.removed();
   }

   public void tick() {
      if (this.expression != null) {
         this.expression.tick();
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private void initPose() {
      int y = 70;

      for (Dof d : Dof.values()) {
         boolean rot = d.rotation();
         int b = this.bone.ordinal();
         int i = d.ordinal();
         this.stepped(
            164,
            y,
            this.bone.key + "." + d.key,
            rot ? -180.0 : -16.0,
            rot ? 180.0 : 16.0,
            rot ? 0.5 : 0.05,
            rot ? 0.5 : 0.1,
            rot ? "°" : " px",
            () -> this.profile.pose[b][i],
            v -> this.profile.pose[b][i] = (float)v
         );
         y += 18;
      }

      y += 2;
      this.addRenderableWidget(Button.builder(Component.literal("zero " + this.bone.key), bx -> {
         Arrays.fill(this.profile.pose[this.bone.ordinal()], 0.0F);
         this.refreshSliders();
      }).bounds(164, y, 100, 16).build());
      if (this.bone.mirror() != this.bone) {
         this.addRenderableWidget(
            Button.builder(Component.literal("mirror -> " + this.bone.mirror().key), bx -> this.mirror()).bounds(268, y, 150, 16).build()
         );
      }

      int gy = 70 + RiderBone.COUNT * 11 + 6;
      this.plain(14, gy, 140, "follow", 0.0, 1.0, 0.01, "", () -> this.profile.headFollow, v -> this.profile.headFollow = (float)v);
      this.plain(14, gy + 18, 140, "blend in", 0.0, 40.0, 1.0, " t", () -> this.profile.blendInTicks, v -> this.profile.blendInTicks = (float)v);
      this.plain(14, gy + 36, 140, "smooth", 0.05, 6.0, 0.05, " t", () -> this.profile.loadSmoothingTicks, v -> this.profile.loadSmoothingTicks = (float)v);
   }

   private void mirror() {
      RiderBone to = this.bone.mirror();

      for (Dof d : Dof.values()) {
         float v = this.profile.pose[this.bone.ordinal()][d.ordinal()];
         this.profile.pose[to.ordinal()][d.ordinal()] = d.mirrorNegates() ? -v : v;
      }

      this.status = "mirrored " + this.bone.key + " onto " + to.key;
   }

   private void initSprings() {
      Spring s = this.springName == null ? null : (Spring)this.profile.motion.springs.get(this.springName);
      if (s != null) {
         int y = 70;
         this.stepped(164, y, "frequency", 0.05, 6.0, 0.05, 0.05, " Hz", () -> s.frequency, v -> s.frequency = (float)v);
         y += 18;
         this.stepped(164, y, "damping", 0.0, 2.0, 0.01, 0.01, "", () -> s.damping, v -> s.damping = (float)v);
         y += 18;
         this.stepped(164, y, "limit", 0.0, 90.0, 0.5, 0.5, "", () -> s.limit, v -> s.limit = (float)v);
         y += 22;
         double kick = Math.max(s.limit, 5.0F) * 4.0;
         this.addRenderableWidget(
            Button.builder(Component.literal("kick +"), b -> this.status = RiderAnimator.kick(s.name, kick)).bounds(164, y, 70, 16).build()
         );
         this.addRenderableWidget(
            Button.builder(Component.literal("kick −"), b -> this.status = RiderAnimator.kick(s.name, -kick)).bounds(238, y, 70, 16).build()
         );
         this.expressionBox(y + 32, s.targetSource(), src -> {
            s.setTarget(src);
            this.profile.validate();
            this.status = this.firstLine("springs." + s.name);
         });
      }
   }

   private void initChannels() {
      int y = 84;
      Channel c = this.channelKey == null ? null : (Channel)this.profile.motion.channels.get(this.channelKey);
      if (c != null) {
         this.addRenderableWidget(Button.builder(Component.literal("remove " + c.key()), b -> {
            this.profile.motion.channels.remove(c.key());
            this.profile.validate();
            this.channelKey = this.profile.motion.channels.isEmpty() ? null : (String)this.profile.motion.channels.keySet().iterator().next();
            this.rebuildWidgets();
         }).bounds(164, y, 150, 16).build());
         this.expressionBox(y + 32, c.source(), src -> {
            c.setSource(src);
            this.profile.validate();
            this.status = this.firstLine("channels." + c.key());
         });
      }

      y += 60;
      this.addRenderableWidget(Button.builder(Component.literal(this.addBone.key + " ▸"), b -> {
         this.addBone = RiderBone.values()[(this.addBone.ordinal() + 1) % RiderBone.COUNT];
         this.rebuildWidgets();
      }).bounds(164, y, 90, 16).build());
      this.addRenderableWidget(Button.builder(Component.literal(this.addDof.key + " ▸"), b -> {
         this.addDof = Dof.values()[(this.addDof.ordinal() + 1) % Dof.COUNT];
         this.rebuildWidgets();
      }).bounds(258, y, 50, 16).build());
      this.addRenderableWidget(Button.builder(Component.literal("add channel"), b -> {
         String key = Channel.key(this.addBone.key, this.addDof.key);
         if (!this.profile.motion.channels.containsKey(key)) {
            this.profile.motion.channels.put(key, new Channel(this.addBone.key, this.addDof.key, "0"));
            this.profile.validate();
         }

         this.channelKey = key;
         this.rebuildWidgets();
      }).bounds(312, y, 100, 16).build());
   }

   private void stepped(int x, int y, String label, double min, double max, double step, double wheel, String unit, DoubleSupplier get, DoubleConsumer set) {
      RiderPoseScreen.ValueSlider s = new RiderPoseScreen.ValueSlider(x + 26, y, 190, 16, label, min, max, step, wheel, unit, get, set);
      this.addRenderableWidget(Button.builder(Component.literal("−"), b -> s.nudge(-wheel * (net.minecraft.client.Minecraft.getInstance().hasShiftDown() ? 10 : 1))).bounds(x, y, 22, 16).build());
      this.sliders.add((RiderPoseScreen.ValueSlider)this.addRenderableWidget(s));
      this.addRenderableWidget(Button.builder(Component.literal("+"), b -> s.nudge(wheel * (net.minecraft.client.Minecraft.getInstance().hasShiftDown() ? 10 : 1))).bounds(x + 30 + 190, y, 22, 16).build());
   }

   private void plain(int x, int y, int w, String label, double min, double max, double step, String unit, DoubleSupplier get, DoubleConsumer set) {
      this.sliders.add((RiderPoseScreen.ValueSlider)this.addRenderableWidget(new RiderPoseScreen.ValueSlider(x, y, w, 16, label, min, max, step, step, unit, get, set)));
   }

   private void refreshSliders() {
      for (RiderPoseScreen.ValueSlider s : this.sliders) {
         s.refresh();
      }
   }

   private void expressionBox(int y, String value, Consumer<String> onChange) {
      this.expression = new EditBox(this.font, 164, y, 302, 16, Component.literal("expression"));
      this.expression.setMaxLength(1024);
      this.expression.setValue(value);
      this.expression.setResponder(onChange);
      this.addRenderableWidget(this.expression);
   }

   private String firstLine(String where) {
      for (String line : this.profile.report()) {
         if (line.startsWith(where)) {
            return line;
         }
      }

      return where + ": ok";
   }

   private List<String> listItems() {
      return (List<String>)(switch (this.tab) {
         case POSE -> {
            List<String> out = new ArrayList<>();

            for (RiderBone b : RiderBone.values()) {
               out.add(b.key);
            }

            yield out;
         }
         case SPRINGS -> new ArrayList(this.profile.motion.springs.keySet());
         case CHANNELS -> new ArrayList(this.profile.motion.channels.keySet());
      });
   }

   private String selectedItem() {
      return switch (this.tab) {
         case POSE -> this.bone.key;
         case SPRINGS -> this.springName;
         case CHANNELS -> this.channelKey;
      };
   }

   private void select(String item) {
      switch (this.tab) {
         case POSE:
            this.bone = RiderBone.byKey(item);
            break;
         case SPRINGS:
            this.springName = item;
            break;
         case CHANNELS:
            this.channelKey = item;
      }

      this.rebuildWidgets();
   }

   private String listValue(String item) {
      int id = playerId();

      return switch (this.tab) {
         case POSE -> {
            boolean posed = false;

            for (float f : this.profile.pose[RiderBone.byKey(item).ordinal()]) {
               posed |= f != 0.0F;
            }

            yield posed ? "●" : "";
         }
         case SPRINGS -> fmt(RiderAnimator.spring(id, item));
         case CHANNELS -> fmt(RiderAnimator.channel(id, item));
      };
   }

   public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event$, boolean doubleClick$) {
      double mx = event$.x();
      double my = event$.y();
      int button = event$.button();
      if (this.view == RiderPoseScreen.View.ORBIT && !inPanel(mx, my)) {
         this.orbiting = true;
         return true;
      } else {
         List<String> items = this.listItems();
         int rows = this.tab == RiderPoseScreen.Tab.POSE ? RiderBone.COUNT : 11;
         if (button == 0 && mx >= 14.0 && mx < 154.0 && my >= 70.0 && my < 70 + rows * 11) {
            int row = (int)((my - 70.0) / 11.0);
            if (row < items.size()) {
               this.select(items.get(row));
            }

            return true;
         } else {
            return super.mouseClicked(event$, doubleClick$);
         }
      }
   }

   public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event$, double dx, double dy) {
      double mx = event$.x();
      double my = event$.y();
      int button = event$.button();
      if (this.orbiting) {
         PoseView.turn(dx * 0.5, dy * 0.5);
         return true;
      } else {
         return super.mouseDragged(event$, dx, dy);
      }
   }

   public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event$) {
      double mx = event$.x();
      double my = event$.y();
      int button = event$.button();
      this.orbiting = false;
      return super.mouseReleased(event$);
   }

   public boolean mouseScrolled(double mx, double my, double scrollX$, double delta) {
      return super.mouseScrolled(mx, my, 0.0, delta) ? true : this.zoom(mx, my, delta);
   }

   private boolean zoom(double mx, double my, double delta) {
      if (this.view == RiderPoseScreen.View.ORBIT && !inPanel(mx, my) && delta != 0.0) {
         PoseView.zoom(delta > 0.0 ? 0.9 : 1.1111111111111112);
         return true;
      } else {
         return false;
      }
   }

   private static boolean inPanel(double mx, double my) {
      return mx >= 8.0 && mx < 472.0 && my >= 8.0 && my < 258.0;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      g.fill(8, 8, 472, 258, -1342177280);
      boolean clean = this.profile.report().isEmpty();
      g.text(
         this.font,
         "RIDER POSE - " + this.species + (clean ? "" : "   (" + this.profile.report().size() + " report line(s): /riderpose report)"),
         14,
         13,
         clean ? 16777045 : 16755285
      );
      this.drawReadout(g, 50);
      List<String> items = this.listItems();
      String selected = this.selectedItem();
      g.text(
         this.font,
         this.tab == RiderPoseScreen.Tab.POSE ? "bones (● posed)" : (this.tab == RiderPoseScreen.Tab.SPRINGS ? "springs (live)" : "channels (live)"),
         14,
         59,
         11184810
      );

      for (int i = 0; i < Math.min(items.size(), 11); i++) {
         int y = 70 + i * 11;
         String item = items.get(i);
         boolean sel = item.equals(selected);
         if (sel) {
            g.fill(14, y - 1, 154, y + 11 - 1, 1728053077);
         }

         g.text(this.font, item, 16, y, sel ? 16777215 : 13421772);
         String v = this.listValue(item);
         g.text(this.font, v, 152 - this.font.width(v), y, 8969727);
      }

      if (items.size() > 11) {
         g.text(this.font, "+" + (items.size() - 11) + " more (edit the file)", 16, 191, 8947848);
      }

      if (items.isEmpty()) {
         g.text(this.font, this.tab == RiderPoseScreen.Tab.SPRINGS ? "none - declare springs in the file" : "none", 16, 70, 8947848);
      }

      if (this.expression != null) {
         g.text(
            this.font,
            this.tab == RiderPoseScreen.Tab.SPRINGS ? "target (" + this.springName + "):" : "expression (" + this.channelKey + "):",
            164,
            this.expression.getY() - 10,
            11184810
         );
      }

      if (this.tab == RiderPoseScreen.Tab.CHANNELS && this.channelKey != null) {
         g.text(
            this.font,
            this.channelKey + " adds " + fmt(RiderAnimator.channel(playerId(), this.channelKey)) + (this.channelKey.contains(".r") ? "°" : " px") + " now",
            164,
            70,
            16777215
         );
      }

      g.text(this.font, this.clip(this.status, 448), 14, 224, 11184810);
      super.extractRenderState(g, mouseX, mouseY, partialTick);
   }

   private void drawReadout(GuiGraphicsExtractor g, int y) {
      int id = playerId();
      if (!RiderAnimator.posed(id)) {
         g.text(this.font, "not posed - the rider is drawn in third person only", 14, y, 16746632);
      } else {
         String line = "blend "
            + fmt(RiderAnimator.weight(id))
            + "  load f "
            + fmt(RiderAnimator.var(id, Var.LOAD_FORWARD))
            + " r "
            + fmt(RiderAnimator.var(id, Var.LOAD_RIGHT))
            + " u "
            + fmt(RiderAnimator.var(id, Var.LOAD_UP))
            + "  grav f "
            + fmt(RiderAnimator.var(id, Var.GRAVITY_FORWARD))
            + " r "
            + fmt(RiderAnimator.var(id, Var.GRAVITY_RIGHT))
            + "  speed "
            + fmt(RiderAnimator.var(id, Var.SPEED));
         g.text(this.font, this.clip(line, 448), 14, y, 8969727);
      }
   }

   private static int playerId() {
      Minecraft mc = Minecraft.getInstance();
      return mc.player == null ? -1 : mc.player.getId();
   }

   private String clip(String s, int width) {
      return this.font.width(s) <= width ? s : this.font.plainSubstrByWidth(s, width - this.font.width("...")) + "...";
   }

   private static String fmt(double v) {
      return String.format(Locale.ROOT, "%+.2f", v);
   }

   private static enum Tab {
      POSE,
      SPRINGS,
      CHANNELS;
   }

   private final class ValueSlider extends AbstractSliderButton {
      private final String label;
      private final String unit;
      private final double min;
      private final double max;
      private final double step;
      private final double wheel;
      private final DoubleSupplier get;
      private final DoubleConsumer set;

      ValueSlider(
         int x, int y, int w, int h, String label, double min, double max, double step, double wheel, String unit, DoubleSupplier get, DoubleConsumer set
      ) {
         super(x, y, w, h, Component.empty(), 0.0);
         this.label = label;
         this.unit = unit;
         this.min = min;
         this.max = max;
         this.step = step;
         this.wheel = wheel;
         this.get = get;
         this.set = set;
         this.refresh();
      }

      void refresh() {
         this.value = Mth.clamp((this.get.getAsDouble() - this.min) / (this.max - this.min), 0.0, 1.0);
         this.updateMessage();
      }

      void nudge(double by) {
         this.set.accept(this.snap(Mth.clamp(this.get.getAsDouble() + by, this.min, this.max)));
         this.refresh();
      }

      private double snap(double v) {
         return Math.round(v / this.step) * this.step;
      }

      protected void updateMessage() {
         this.setMessage(Component.literal(this.label + "  " + String.format(Locale.ROOT, "%.2f", this.get.getAsDouble()) + this.unit));
      }

      protected void applyValue() {
         this.set.accept(this.snap(this.min + this.value * (this.max - this.min)));
      }

      public boolean mouseScrolled(double mx, double my, double scrollX$, double delta) {
         if (!this.isMouseOver(mx, my)) {
            return false;
         } else {
            this.nudge(Math.signum(delta) * this.wheel * (net.minecraft.client.Minecraft.getInstance().hasShiftDown() ? 10 : 1));
            return true;
         }
      }
   }

   private static enum View {
      ORBIT,
      BACK,
      FRONT;
   }
}
