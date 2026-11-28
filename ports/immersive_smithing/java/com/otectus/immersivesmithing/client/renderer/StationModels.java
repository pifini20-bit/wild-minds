package com.otectus.immersivesmithing.client.renderer;

import com.otectus.immersivesmithing.port.client.LegacyItems;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;

import com.mojang.blaze3d.vertex.PoseStack;
import com.otectus.immersivesmithing.ImmersiveSmithing;
import net.minecraft.client.Minecraft;
import com.otectus.immersivesmithing.port.client.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

import java.util.List;

/** Tiny baked meshes shared by all stations. Resolve through ModelManager so resource reloads are immediate. */
public final class StationModels {
    public static final Identifier BILLET = ImmersiveSmithing.id("block/metal_billet");
    public static final Identifier COAL = ImmersiveSmithing.id("block/fuel_chunk");
    public static final Identifier HOT_BILLET = ImmersiveSmithing.id("block/hot_billet");
    public static final Identifier HOT_PLATE = ImmersiveSmithing.id("block/hot_plate");
    public static final Identifier HOT_BLADE = ImmersiveSmithing.id("block/hot_blade");
    /** The bellows' moving board and handle, drawn by the forge renderer as it is pumped. */
    public static final Identifier BELLOWS_BOARD = ImmersiveSmithing.id("block/forge_bellows_board");
    /** The grinding wheel, turned by the grindstone renderer while an edge is held to it. */
    public static final Identifier GRINDSTONE_WHEEL = ImmersiveSmithing.id("block/grindstone_wheel");
    public static final List<Identifier> ALL = List.of(BILLET, COAL, HOT_BILLET, HOT_PLATE, HOT_BLADE, BELLOWS_BOARD, GRINDSTONE_WHEEL);

    /** Fabric 26.2 port: each mesh is an extra model, loaded by the plugin {@link #register} adds. */
    private static final java.util.Map<Identifier, ExtraModelKey<BlockStateModel>> KEYS = new java.util.HashMap<>();

    public static void register() {
        for (Identifier id : ALL) KEYS.put(id, ExtraModelKey.create(id::toString));
        ModelLoadingPlugin.register(context -> KEYS.forEach((id, key) -> context.addModel(key, SimpleUnbakedExtraModel.blockStateModel(id))));
    }

    public static void render(Identifier id, PoseStack pose, MultiBufferSource buffers, int light, int color) {
        Minecraft mc = Minecraft.getInstance();
        ExtraModelKey<BlockStateModel> key = KEYS.get(id);
        if (key == null) return;
        BlockStateModel model = mc.getModelManager().getModel(key);
        LegacyItems.renderModel(pose.last(), buffers.getBuffer(RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS)), model,
                ((color >> 16) & 255) / 255F, ((color >> 8) & 255) / 255F, (color & 255) / 255F, light, OverlayTexture.NO_OVERLAY);
    }

    private StationModels() {}
}
