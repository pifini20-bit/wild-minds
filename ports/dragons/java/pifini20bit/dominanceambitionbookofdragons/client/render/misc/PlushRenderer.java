package pifini20bit.dominanceambitionbookofdragons.client.render.misc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import com.wildminds.liveengine.anim.rig.RigSpec;
import com.wildminds.liveengine.platform.Logs;
import com.wildminds.liveengine.render.RenderContext;
import com.wildminds.liveengine.render.RiggedRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.toy.PlushEntity;
import pifini20bit.dominanceambitionbookofdragons.entity.custom.toy.PlushKind;

public class PlushRenderer extends RiggedRenderer<PlushEntity> {
   private static final Logger LOGGER = Logs.get();
   private final PlushKind kind;

   public PlushRenderer(Context context, PlushKind kind) {
      super(context);
      this.kind = kind;
      this.shadowRadius = kind.width() * 0.45F;
      kind.rig(readRig(context.getResourceManager(), kind.rigFile()));
      PlushTints.clear();
   }

   protected String modelKey(PlushEntity plush) {
      return this.kind.modelKey();
   }

   public Identifier getTextureLocation(PlushEntity plush) {
      return PlushTints.texture(this.kind, plush.color());
   }

   protected RenderType baseRenderType(PlushEntity plush) {
      return net.minecraft.client.renderer.rendertype.RenderTypes.entityCutout(this.getTextureLocation(plush));
   }

   protected void preRenderEntry(RenderContext<PlushEntity> context) {
      turn(context);
   }

   public boolean shouldShowName(PlushEntity plush) {
      return plush.hasCustomName() && plush == this.entityRenderDispatcher.crosshairPickEntity;
   }

   private static void turn(RenderContext<PlushEntity> context) {
      PlushEntity plush = (PlushEntity)context.animatable();
      PoseStack stack = context.poseStack();
      float middle = plush.getBbHeight() / 2.0F;
      stack.translate(0.0F, middle, 0.0F);
      stack.mulPose(plush.orientation(context.partialTick()));
      stack.translate(0.0F, -middle, 0.0F);
      float tall = plush.squish(context.partialTick());
      float wide = 1.0F / (float)Math.sqrt(tall);
      stack.scale(wide, tall, wide);
   }

   private static RigSpec readRig(ResourceManager resources, Identifier file) {
      Optional<Resource> found = resources.getResource(file);
      if (found.isEmpty()) {
         return RigSpec.EMPTY;
      } else {
         try {
            RigSpec var14;
            try (Reader reader = found.get().openAsReader()) {
               JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
               Map<String, List<String>> chains = new LinkedHashMap<>();
               if (json.has("chains")) {
                  for (Entry<String, JsonElement> chain : json.getAsJsonObject("chains").entrySet()) {
                     List<String> bones = new ArrayList<>();

                     for (JsonElement bone : chain.getValue().getAsJsonArray()) {
                        bones.add(bone.getAsString());
                     }

                     chains.put(chain.getKey(), bones);
                  }
               }

               var14 = RigSpec.parse(json).withBody(List.of(""), chains);
            }

            return var14;
         } catch (Exception var13) {
            LOGGER.warn("{} is not a rig block: {}", file, var13.toString());
            return RigSpec.EMPTY;
         }
      }
   }
}
