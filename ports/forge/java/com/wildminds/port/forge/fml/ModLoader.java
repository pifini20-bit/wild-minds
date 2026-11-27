package com.wildminds.port.forge.fml;

import com.wildminds.port.forge.api.distmarker.Dist;
import com.wildminds.port.forge.common.MinecraftForge;
import com.wildminds.port.forge.eventbus.api.Event;
import com.wildminds.port.forge.fml.common.Mod;
import com.wildminds.port.forge.fml.loading.FMLEnvironment;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Loads a ported Forge mod on Fabric: constructs its {@code @Mod} class with its container current (so
 * {@code FMLJavaModLoadingContext.get().getModEventBus()} is its bus), registers its {@code @EventBusSubscriber} classes
 * (found by reading class files under its package with ASM, as Forge does, without loading the others), and lets the
 * caller post lifecycle events to every ported mod's bus.
 */
public final class ModLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger("ForgePort");
    private static final Map<String, ModContainer> CONTAINERS = new LinkedHashMap<>();
    private static final ThreadLocal<ModContainer> ACTIVE = new ThreadLocal<>();
    private static final ModLoader INSTANCE = new ModLoader();

    public static ModLoader get() {
        return INSTANCE;
    }

    static Map<String, ModContainer> containers() {
        return Collections.unmodifiableMap(CONTAINERS);
    }

    static ModContainer active() {
        ModContainer c = ACTIVE.get();
        if (c == null) throw new IllegalStateException("No ported mod is being loaded");
        return c;
    }

    /** Constructs a ported mod; {@code packagePrefix} like {@code "slimeknights/tconstruct/"}. */
    public static ModContainer load(String modId, Class<?> modClass, String packagePrefix) {
        ModContainer container = new ModContainer(modId);
        CONTAINERS.put(modId, container);
        ACTIVE.set(container);
        try {
            registerSubscribers(modId, packagePrefix, container);
            modClass.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Could not construct " + modClass.getName(), e.getCause() != null ? e.getCause() : e);
        } finally {
            ACTIVE.remove();
        }
        return container;
    }

    /** Posts a lifecycle event to every ported mod's bus, each with its container current. */
    public static void postModEvent(java.util.function.Function<ModContainer, ? extends Event> factory) {
        for (ModContainer c : CONTAINERS.values()) {
            ACTIVE.set(c);
            try {
                c.getEventBus().post(factory.apply(c));
            } finally {
                ACTIVE.remove();
            }
        }
    }

    public static void postModEvent(Event event) {
        postModEvent(c -> event);
    }

    public boolean hasCompletedState(String state) {
        return true;
    }

    private static final String SUBSCRIBER = Type.getDescriptor(Mod.EventBusSubscriber.class);

    private static void registerSubscribers(String modId, String packagePrefix, ModContainer container) {
        List<String> classes = new ArrayList<>();
        for (Path root : FabricLoader.getInstance().getModContainer("wildminds").orElseThrow().getRootPaths()) {
            Path dir = root.resolve(packagePrefix);
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> files = Files.walk(dir)) {
                files.filter(p -> p.toString().endsWith(".class")).forEach(p -> {
                    try (InputStream in = Files.newInputStream(p)) {
                        String name = subscriberName(in.readAllBytes(), modId);
                        if (name != null) classes.add(name);
                    } catch (IOException e) {
                        LOGGER.warn("Could not read {}", p, e);
                    }
                });
            } catch (IOException e) {
                LOGGER.error("Could not scan {} for event subscribers", dir, e);
            }
        }
        Dist dist = FMLEnvironment.dist;
        for (String name : classes) {
            try {
                Class<?> c = Class.forName(name, true, ModLoader.class.getClassLoader());
                Mod.EventBusSubscriber sub = c.getAnnotation(Mod.EventBusSubscriber.class);
                if (sub == null || !List.of(sub.value()).contains(dist)) continue;
                (sub.bus() == Mod.EventBusSubscriber.Bus.MOD ? container.getEventBus() : MinecraftForge.EVENT_BUS).register(c);
            } catch (ClassNotFoundException | LinkageError e) {
                LOGGER.error("Could not register event subscriber {}", name, e);
            }
        }
    }

    /** The class's name if it is an {@code @EventBusSubscriber} of this mod (or of no mod in particular). */
    private static String subscriberName(byte[] bytes, String modId) {
        String[] found = new String[1];
        boolean[] matches = {false};
        ClassReader reader = new ClassReader(bytes);
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                if (!SUBSCRIBER.equals(descriptor)) return null;
                found[0] = reader.getClassName().replace('/', '.');
                matches[0] = true;
                return new AnnotationVisitor(Opcodes.ASM9) {
                    @Override
                    public void visit(String name, Object value) {
                        if ("modid".equals(name) && !modId.equals(value) && !"".equals(value)) matches[0] = false;
                    }
                };
            }
        }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        return matches[0] ? found[0] : null;
    }

    private ModLoader() {}
}
