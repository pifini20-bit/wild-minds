package com.otectus.immersivesmithing.event;

import com.otectus.immersivesmithing.ImmersiveSmithing;
import com.otectus.immersivesmithing.block.SmithsAnvilBlock;
import com.otectus.immersivesmithing.block.SmithsForgeBlock;
import com.otectus.immersivesmithing.block.SmithsGrindstoneBlock;
import com.otectus.immersivesmithing.block.SmithsTroughBlock;
import com.otectus.immersivesmithing.blockentity.SmithsAnvilBlockEntity;
import com.otectus.immersivesmithing.blockentity.SmithsForgeBlockEntity;
import com.otectus.immersivesmithing.command.SmithingCommands;
import com.otectus.immersivesmithing.config.ServerConfig;
import com.otectus.immersivesmithing.config.ServerConfigSource;
import com.otectus.immersivesmithing.material.MaterialDefinitionLoader;
import com.otectus.immersivesmithing.material.RecyclingOverrideLoader;
import com.otectus.immersivesmithing.quality.QualityInheritance;
import com.otectus.immersivesmithing.quality.GrindstonePreview;
import com.otectus.immersivesmithing.network.ModNetwork;
import com.otectus.immersivesmithing.network.packet.ConfigSyncPacket;
import com.otectus.immersivesmithing.network.packet.GrindstonePreviewPacket;
import com.otectus.immersivesmithing.minigame.PatternLoader;
import com.otectus.immersivesmithing.minigame.SessionManager;
import com.otectus.immersivesmithing.recipe.SmithingData;
import com.otectus.immersivesmithing.registry.ModItems;
import com.otectus.immersivesmithing.util.Feedback;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import com.otectus.immersivesmithing.port.PacketDistributor;
import net.minecraft.world.phys.BlockHitResult;
import com.otectus.immersivesmithing.port.ICondition;
import com.otectus.immersivesmithing.port.PacketDistributor;
import com.otectus.immersivesmithing.port.Port;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Gameplay events (Forge bus on 1.20.1; Fabric's events here, see {@link #register()}). */
public final class CommonEvents {
    private static final String GUIDE_GRANTED = "immersive_smithing_guide_granted";

    /** Fabric 26.2 port: the Forge bus subscriptions below, registered with Fabric's events. */
    public static void register() {
        ICondition.IContext context = ICondition.IContext.EMPTY;
        ResourceLoader loader = ResourceLoader.get(PackType.SERVER_DATA);
        loader.registerReloadListener(ImmersiveSmithing.id("materials"), new MaterialDefinitionLoader(context));
        loader.registerReloadListener(ImmersiveSmithing.id("recycling_overrides"), new RecyclingOverrideLoader(context));
        loader.registerReloadListener(ImmersiveSmithing.id("coverage"), new com.otectus.immersivesmithing.compat.CoveragePolicies(context));
        loader.registerReloadListener(ImmersiveSmithing.id("source_recipe_policies"), new com.otectus.immersivesmithing.recipe.SourceRecipePolicies(context));
        loader.registerReloadListener(ImmersiveSmithing.id("forge_patterns"), new PatternLoader(PatternLoader.Kind.FORGE));
        loader.registerReloadListener(ImmersiveSmithing.id("anvil_patterns"), new PatternLoader(PatternLoader.Kind.ANVIL));
        loader.registerReloadListener(ImmersiveSmithing.id("process_profiles"), new com.otectus.immersivesmithing.work.ProcessProfiles.Loader(context));
        loader.registerReloadListener(ImmersiveSmithing.id("smithing_recipes"), new com.otectus.immersivesmithing.recipe.SmithingRecipeLoader());

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            Port.registries = server.registryAccess();
            Port.server = server;
            ServerConfigSource.onServerAboutToStart(server);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(SmithingData::rebuild);
        // After /reload the new tags are bound: rebuild, then every player gets the effective config again
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) SmithingData.rebuild(server);
        });
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) -> onDatapackSync(player));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> onLogin(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> onLogout(handler.getPlayer()));
        ServerLifecycleEvents.SERVER_STOPPING.register(CommonEvents::onServerStopping);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            SmithingData.reset();
            ServerConfigSource.reset();
            Port.registries = null;
            Port.server = null;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            SessionManager.tick(server);
            com.otectus.immersivesmithing.work.WorkLeases.tick(server);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) onPlayerTick(player);
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer player) onDeath(player);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> SmithingCommands.register(dispatcher, buildContext));
        UseBlockCallback.EVENT.register(CommonEvents::onRightClickBlock);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> onBreak(level, player, pos));
    }


    /**
     * After /reload the new tags are bound and this fires before the recipe packet is sent, so rebuilding here
     * means clients receive the updated (filtered and generated) recipe list. Remote clients get the effective server
     * config with it (all of them after a reload, the joining one on login), ahead of the tag and recipe packets.
     */
    private static void onDatapackSync(ServerPlayer player) {
        if (SmithingData.isDirty()) SmithingData.rebuild(player.level().getServer());
        byte[] toml = ServerConfigSource.effectiveToml();
        if (toml == null) return;
        if (isRemote(player)) ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ConfigSyncPacket(toml));
    }

    /** A connection that does not share this server's JVM (a dedicated server's players, LAN guests). */
    private static boolean isRemote(ServerPlayer player) {
        return player.connection != null && !player.connection.connection.isMemoryConnection();
    }

    /** A shared config that could not be read: the host of an integrated server is told, in red, which file and why. */
    private static void onLogin(ServerPlayer player) {
        if (ServerConfigSource.mode() != ServerConfigSource.Mode.SHARED_INVALID) return;
        MinecraftServer server = player.level().getServer();
        if (server == null || !server.isSingleplayerOwner(player.nameAndId())) return;
        ServerConfigSource.Status status = ServerConfigSource.status();
        player.sendSystemMessage(Component.translatable("message.immersive_smithing.config_shared_invalid",
                String.valueOf(status.lastError()), String.valueOf(status.activePath())).withStyle(ChatFormatting.RED));
    }

    private static void onServerStopping(MinecraftServer server) {
        SessionManager.onServerStopping(server);
        com.otectus.immersivesmithing.work.WorkLeases.onServerStopping();
    }

    /** Jade 11 cannot request data for a block without a block entity. Send the looked-at grindstone's quote ourselves. */
    private static void onPlayerTick(ServerPlayer player) {
        if (player.tickCount % 10 != 0) return;
        grantGuide(player);
        if (player.pick(ServerConfig.get(ServerConfig.MAX_STATION_DISTANCE), 1F, false) instanceof BlockHitResult hit) {
            GrindstonePreview.forPlayer(player, hit.getBlockPos()).ifPresent(preview ->
                    ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new GrindstonePreviewPacket(preview)));
        }
    }

    private static void onLogout(ServerPlayer player) {
        SessionManager.onLogout(player);
        com.otectus.immersivesmithing.work.WorkLeases.onLogout(player);
        com.otectus.immersivesmithing.work.ForgeActions.onLogout(player.getUUID());
    }

    private static void onDeath(ServerPlayer player) {
        SessionManager.onDeath(player);
        com.otectus.immersivesmithing.work.WorkLeases.onDeath(player);
    }

    /**
     * Vanilla skips a block's use() when the player sneaks with an item in hand. Station interactions such as
     * "sneak with tongs to melt a workpiece back" or "sneak with ingots to insert the stack" need it, so allow
     * it for non-block items. Sneaking with a block item still places blocks as usual.
     */
    private static InteractionResult onRightClickBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (!player.isSecondaryUseActive() || player.isSpectator()) return InteractionResult.PASS;
        BlockState state = level.getBlockState(hit.getBlockPos());
        Block block = state.getBlock();
        if (!(block instanceof SmithsForgeBlock || block instanceof SmithsAnvilBlock || block instanceof SmithsTroughBlock
                || block instanceof SmithsGrindstoneBlock)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty() || held.getItem() instanceof BlockItem) return InteractionResult.PASS;
        // Fabric 26.2: vanilla skips use() while sneaking with an item, so run it here as Forge's ALLOW did
        InteractionResult result = state.useItemOn(held, level, player, hand, hit);
        if (result instanceof InteractionResult.TryEmptyHandInteraction && hand == InteractionHand.MAIN_HAND) {
            result = state.useWithoutItem(level, player, hit);
        }
        return result == InteractionResult.PASS || result instanceof InteractionResult.TryEmptyHandInteraction ? InteractionResult.PASS : result;
    }

    /**
     * A forge holding molten metal or a committed job cannot be broken in survival; a station another smith is working at is
     * protected while their lease lasts.
     */
    private static boolean onBreak(Level level, Player player, BlockPos pos) {
        if (player == null || player.getAbilities().instabuild) return true;
        var be = level.getBlockEntity(pos);
        if (be instanceof SmithsForgeBlockEntity forge && (forge.moltenUnits() > 0 || forge.isLocked() || forge.job() != null)) {
            Feedback.fail(player, "empty_forge_before_breaking");
            return false;
        } else if (be != null && com.otectus.immersivesmithing.work.WorkLeases.heldByOther(player.level(), pos, player.getUUID())) {
            Feedback.fail(player, "station_in_use");
            return false;
        }
        return true;
    }

    /**
     * The first smithing advancement hands out the Smithing Guide, once per player (Fabric 26.2 port: checked on the
     * player tick, the flag kept in a persistent attachment). Quality inheritance of crafted results is the
     * CraftingMenuMixin's alone here: Fabric has no crafted-item event.
     */
    private static void grantGuide(ServerPlayer player) {
        if (!ServerConfig.get(ServerConfig.GRANT_GUIDE_BOOK_AUTOMATICALLY)) return;
        CompoundTag persisted = Port.persistentData(player);
        if (persisted.getBooleanOr(GUIDE_GRANTED, false)) return;
        var advancement = player.level().getServer().getAdvancements().get(ImmersiveSmithing.id("the_trade"));
        if (advancement == null || !player.getAdvancements().getOrStartProgress(advancement).isDone()) return;
        persisted.putBoolean(GUIDE_GRANTED, true);
        ItemStack guide = new ItemStack(ModItems.SMITHING_GUIDE.get());
        if (!player.getInventory().add(guide)) player.drop(guide, false);
        Feedback.info(player, "guide_granted");
    }

    private CommonEvents() {}
}
