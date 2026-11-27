package com.otectus.immersivesmithing.config;

import com.otectus.immersivesmithing.ImmersiveSmithing;
import com.otectus.immersivesmithing.port.TomlIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Where the gameplay configuration comes from. Fabric 26.2 port: Fabric has no per-world SERVER configs, so it is always
 * the installation's {@code config/immersive_smithing-server.toml} (1.20.1's "shared" mode), read at server start and by
 * {@code /immersivesmithing reload}; remote clients receive its effective contents as before.
 */
public final class ServerConfigSource {
    public static final String FILE_NAME = ImmersiveSmithing.MOD_ID + "-server.toml";

    public enum Mode {
        /** Kept for the command's report; never the case on Fabric. */
        WORLD,
        /** The installation's {@code config/} file. */
        SHARED,
        /** The file could not be read at start: defaults are in use until it is fixed and reloaded. */
        SHARED_INVALID
    }

    /** What {@code /immersivesmithing config} reports. */
    public record Status(Mode mode, @Nullable Path activePath, Path sharedPath, boolean sharedFileExists, @Nullable String lastError) {}

    /** The outcome of re-reading the active source; {@code error} is null on success. */
    public record ReloadResult(@Nullable Path path, @Nullable String error) {
        public boolean ok() {
            return error == null;
        }
    }

    private static volatile Mode mode = Mode.SHARED;
    @Nullable
    private static volatile String lastError;

    public static Path sharedPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    /** Server start: reads (or writes with defaults) the config file before anything reads the configuration. */
    public static synchronized void onServerAboutToStart(MinecraftServer server) {
        Path path = sharedPath();
        try {
            if (Files.exists(path)) TomlIO.read(Files.readString(path));
            ServerConfig.SPEC.load(path);
            mode = Mode.SHARED;
            lastError = null;
        } catch (IOException | TomlIO.ParseException e) {
            ImmersiveSmithing.LOGGER.error("Immersive Smithing: {} could not be read, defaults are in use: {}", path, e.getMessage());
            mode = Mode.SHARED_INVALID;
            lastError = e.getMessage();
        }
    }

    public static synchronized ReloadResult reload() {
        Path path = sharedPath();
        try {
            if (Files.exists(path)) TomlIO.read(Files.readString(path));
        } catch (IOException | TomlIO.ParseException e) {
            lastError = e.getMessage();
            return new ReloadResult(path, e.getMessage());
        }
        if (ServerConfig.SPEC.isLoaded()) ServerConfig.SPEC.reload();
        else ServerConfig.SPEC.load(path);
        mode = Mode.SHARED;
        lastError = null;
        return new ReloadResult(path, null);
    }

    public static Mode mode() {
        return mode;
    }

    public static Status status() {
        Path path = sharedPath();
        return new Status(mode, path, path, Files.exists(path), lastError);
    }

    /** The effective configuration as TOML, for remote clients; null before a server loaded it. */
    @Nullable
    public static byte[] effectiveToml() {
        if (!ServerConfig.SPEC.isLoaded()) return null;
        return ServerConfig.SPEC.toToml().getBytes(StandardCharsets.UTF_8);
    }

    /** A server's TOML, as the values a client applies (see ClientConfigSync). */
    @Nullable
    public static Map<String, Object> decode(byte[] toml) {
        try {
            return TomlIO.read(new String(toml, StandardCharsets.UTF_8));
        } catch (TomlIO.ParseException e) {
            ImmersiveSmithing.LOGGER.error("Immersive Smithing: the server's config could not be read: {}", e.getMessage());
            return null;
        }
    }

    public static synchronized void reset() {
        mode = Mode.SHARED;
        lastError = null;
    }

    private ServerConfigSource() {}
}
