package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import com.wildminds.liveengine.platform.Logs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;

public final class BookDepth {
   public static final int LAYERS = 7;
   private static final int W = 384;
   private static final int H = 256;
   private static final Logger LOGGER = Logs.get("BookDepth");
   private static final ResourceLocation BOOK = ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/book.png");
   private static final ResourceLocation DEPTH = ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "textures/gui/book/book_depth.png");
   public static final int SPINE = 192;
   private static final Map<Integer, ResourceLocation> FRONT = new HashMap<>();
   private static final ResourceLocation[] SHEETS = new ResourceLocation[2];
   private static boolean built;

   private BookDepth() {
   }

   public static void reset() {
      Minecraft mc = Minecraft.getInstance();

      for (ResourceLocation tex : FRONT.values()) {
         mc.getTextureManager().release(tex);
      }

      FRONT.clear();

      for (int i = 0; i < SHEETS.length; i++) {
         if (SHEETS[i] != null) {
            mc.getTextureManager().release(SHEETS[i]);
         }

         SHEETS[i] = null;
      }

      built = false;
   }

   @Nullable
   public static ResourceLocation sheet(boolean right) {
      if (!built) {
         build();
      }

      return SHEETS[right ? 1 : 0];
   }

   public static boolean drawSheet(GuiGraphics graphics, boolean right, int leftX, int topY) {
      if (!built) {
         build();
      }

      ResourceLocation tex = SHEETS[right ? 1 : 0];
      if (tex == null) {
         return false;
      } else {
         graphics.blit(tex, leftX, topY, 0.0F, 0.0F, 384, 256, 384, 256);
         return true;
      }
   }

   public static void drawOver(GuiGraphics graphics, int depth, int leftX, int topY) {
      if (depth > 0) {
         if (!built) {
            build();
         }

         ResourceLocation tex = FRONT.get(Math.min(depth, 7));
         if (tex != null) {
            graphics.blit(tex, leftX, topY, 0.0F, 0.0F, 384, 256, 384, 256);
         }
      }
   }

   private static void build() {
      built = true;

      try {
         NativeImage book = read(BOOK);

         label165: {
            try {
               NativeImage depth = read(DEPTH);

               label167: {
                  try {
                     if (book == null || depth == null || book.getWidth() != depth.getWidth() || book.getHeight() != depth.getHeight()) {
                        LOGGER.warn("[BookDepth] book_depth.png missing or not the size of book.png; ribbons lie over the book");
                        break label167;
                     }

                     Minecraft mc = Minecraft.getInstance();

                     for (int d = 1; d <= 7; d++) {
                        NativeImage front = new NativeImage(book.getWidth(), book.getHeight(), true);

                        for (int y = 0; y < book.getHeight(); y++) {
                           for (int x = 0; x < book.getWidth(); x++) {
                              int layer = layer(depth.getPixelRGBA(x, y));
                              front.setPixelRGBA(x, y, layer >= 1 && layer <= d ? book.getPixelRGBA(x, y) : 0);
                           }
                        }

                        ResourceLocation tex = ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "book_front_" + d);
                        mc.getTextureManager().register(tex, new DynamicTexture(front));
                        FRONT.put(d, tex);
                     }

                     for (int side = 0; side < 2; side++) {
                        NativeImage sheet = new NativeImage(book.getWidth(), book.getHeight(), true);

                        for (int y = 0; y < book.getHeight(); y++) {
                           for (int x = 0; x < book.getWidth(); x++) {
                              boolean onSide = side == 0 ? x < 192 : x >= 192;
                              sheet.setPixelRGBA(x, y, onSide && layer(depth.getPixelRGBA(x, y)) == 1 ? book.getPixelRGBA(x, y) : 0);
                           }
                        }

                        ResourceLocation tex = ResourceLocation.fromNamespaceAndPath("dominanceambitionbookofdragons", "book_sheet_" + side);
                        mc.getTextureManager().register(tex, new DynamicTexture(sheet));
                        SHEETS[side] = tex;
                     }
                  } catch (Throwable var10) {
                     if (depth != null) {
                        try {
                           depth.close();
                        } catch (Throwable var9) {
                           var10.addSuppressed(var9);
                        }
                     }

                     throw var10;
                  }

                  if (depth != null) {
                     depth.close();
                  }
                  break label165;
               }

               if (depth != null) {
                  depth.close();
               }
            } catch (Throwable var11) {
               if (book != null) {
                  try {
                     book.close();
                  } catch (Throwable var8) {
                     var11.addSuppressed(var8);
                  }
               }

               throw var11;
            }

            if (book != null) {
               book.close();
            }

            return;
         }

         if (book != null) {
            book.close();
         }
      } catch (Exception var12) {
         LOGGER.warn("[BookDepth] cannot build the book's layers: {}", var12.toString());
      }
   }

   private static int layer(int abgr) {
      return abgr >>> 24 < 128 ? 0 : Math.round((abgr & 0xFF) / 32.0F);
   }

   private static NativeImage read(ResourceLocation location) throws Exception {
      Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(location);
      if (resource.isEmpty()) {
         return null;
      } else {
         NativeImage var3;
         try (InputStream in = resource.get().open()) {
            var3 = NativeImage.read(Format.RGBA, in);
         }

         return var3;
      }
   }
}
