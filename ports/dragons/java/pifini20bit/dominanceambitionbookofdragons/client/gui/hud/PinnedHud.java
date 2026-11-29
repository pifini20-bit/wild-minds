package pifini20bit.dominanceambitionbookofdragons.client.gui.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.wildminds.liveengine.platform.event.ClientEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookCompass;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookRenderHelper;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.BookText;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.ClientDragonPages;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.DragonListSpread;
import pifini20bit.dominanceambitionbookofdragons.config.ModClientConfig;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonBase;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonNames;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;
import pifini20bit.dominanceambitionbookofdragons.network.message.PinnedPlacesMessage;

public final class PinnedHud {
   public static final int ROW_W = 112;
   public static final int ROW_H = 30;
   private static final int GAP = 2;
   private static final int HEAD = 16;
   private static final int SPLAT = 22;
   private static final int SPLAT_LEFT = 2;
   private static final int INK = 4144959;
   private static final int FADED = 9075298;
   private static final Identifier SPLAT_TEXTURE = Identifier.fromNamespaceAndPath(
      "dominanceambitionbookofdragons", "textures/gui/book/paint_splat.png"
   );
   private static List<PinnedPlacesMessage.Place> places = List.of();

   private PinnedHud() {
   }

   public static void clientInit() {
      ClientEvents.HUD_AFTER_HOTBAR.register(PinnedHud::render);
   }

   public static void update(List<PinnedPlacesMessage.Place> incoming) {
      places = List.copyOf(incoming);
   }

   public static void clear() {
      places = List.of();
   }

   public static List<PinnedPlacesMessage.Place> places() {
      return places;
   }

   private static void render(GuiGraphicsExtractor graphics, float partialTick) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.gui.hud.isHidden() && !places.isEmpty() && !(mc.gui.screen() instanceof HudPlacesScreen)) {
         int[] box = box(graphics.guiWidth(), graphics.guiHeight(), places.size());
         draw(graphics, mc.font, box[0], box[1], places, partialTick);
      }
   }

   public static int[] box(int screenW, int screenH, int rows) {
      int w = 112;
      int h = Math.max(30, rows * 32 - 2);
      int[] at = ModClientConfig.INSTANCE.pinnedHud.place(screenW, screenH, w, h);
      return new int[]{at[0], at[1], w, h};
   }

   public static void draw(GuiGraphicsExtractor graphics, Font font, int x, int y, List<PinnedPlacesMessage.Place> rows, float partialTick) {
      for (int i = 0; i < rows.size(); i++) {
         row(graphics, font, rows.get(i), x, y + i * 32, partialTick);
      }
   }

   private static void row(GuiGraphicsExtractor graphics, Font font, PinnedPlacesMessage.Place place, int x, int y, float partialTick) {
      BookRenderHelper.renderStrip(graphics, x, y, 112, 30, 1);
      Vec3 at = target(place, partialTick);
      BookCompass.draw(graphics, x + 2, y + 2, 26, at, partialTick, 4144959, 9075298);
      int iconX = x + 26 + 4;
      int cy = y + 15;
      if (place.rgb() >= 0) {
         int rgb = place.rgb();
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderColor((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, 1.0F);
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, SPLAT_TEXTURE, iconX + -3 - 2, cy - 11, (float) (0.0F), (float) (0.0F), 22, 22, 22, 22);
         RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
         RenderSystem.disableBlend();
      }

      DragonType type = type(place.species());
      if (type != null) {
         graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, DragonListSpread.head(type), iconX, cy - 8, (float) (0.0F), (float) (0.0F), 16, 16, 64, 64, 64, 64);
      }

      int textX = iconX + 16 + 4;
      int textW = x + 112 - 4 - textX;
      Component name = (Component)(place.name().isEmpty() && type != null
         ? Component.translatable(type.getEntityType().getDescriptionId())
         : DragonNames.shown(place.name()));
      graphics.text(font, fit(font, name.getString(), textW), textX, cy - 9, 4144959, false);
      graphics.text(font, fit(font, distance(at, place).getString(), textW), textX, cy + 1, 9075298, false);
   }

   private static Vec3 target(PinnedPlacesMessage.Place place, float partialTick) {
      DragonBase body = ClientDragonPages.loaded(place.dragon());
      if (body != null) {
         return body.getPosition(partialTick);
      } else {
         Minecraft mc = Minecraft.getInstance();
         return place.known() && mc.player != null && place.dimension().equals(mc.player.level().dimension().identifier().toString())
            ? new Vec3(place.x(), place.y(), place.z())
            : null;
      }
   }

   private static Component distance(Vec3 at, PinnedPlacesMessage.Place place) {
      Minecraft mc = Minecraft.getInstance();
      if (at != null && mc.player != null) {
         double dx = at.x() - mc.player.getX();
         double dz = at.z() - mc.player.getZ();
         return Component.translatable("book.dominanceambitionbookofdragons.pinned.distance", new Object[]{(int)Math.round(Math.sqrt(dx * dx + dz * dz))});
      } else {
         return Component.translatable(
            place.kept()
               ? "book.dominanceambitionbookofdragons.dragon.where.kept"
               : (place.known() ? "book.dominanceambitionbookofdragons.dragon.where.other_world" : "book.dominanceambitionbookofdragons.dragon.where.lost")
         );
      }
   }

   private static Component fit(Font font, String text, int width) {
      Component out;
      for (out = BookText.literal(text); font.width(out) > width && text.length() > 1; out = BookText.literal(text + ".")) {
         text = text.substring(0, text.length() - 1);
      }

      return out;
   }

   private static DragonType type(String species) {
      try {
         return DragonType.valueOf(species);
      } catch (IllegalArgumentException var2) {
         return null;
      }
   }

   public static List<PinnedPlacesMessage.Place> samples() {
      List<PinnedPlacesMessage.Place> out = new ArrayList<>();
      DragonType[] shown = new DragonType[]{DragonType.NIGHTFURY, DragonType.DEADLY_NADDER, DragonType.GRONCKLE};

      for (int i = 0; i < shown.length; i++) {
         out.add(new PinnedPlacesMessage.Place(new UUID(0L, i), shown[i].name(), "", i == 1 ? 11546150 : -1, false, false, 0.0, 0.0, 0.0, ""));
      }

      return out;
   }
}
