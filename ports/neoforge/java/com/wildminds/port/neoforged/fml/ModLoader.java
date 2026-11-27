package com.wildminds.port.neoforged.fml;

import com.wildminds.port.neoforged.api.distmarker.Dist;
import com.wildminds.port.neoforged.bus.api.Event;
import com.wildminds.port.neoforged.bus.api.IEventBus;
import com.wildminds.port.neoforged.bus.api.SubscribeEvent;
import com.wildminds.port.neoforged.fml.common.EventBusSubscriber;
import com.wildminds.port.neoforged.fml.event.IModBusEvent;
import com.wildminds.port.neoforged.fml.loading.FMLEnvironment;
import com.wildminds.port.neoforged.neoforge.common.NeoForge;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Loads a ported NeoForge mod on Fabric: constructs its {@code @Mod} class with its container current (with whichever
 * of NeoForge's constructor shapes it declares), wires its {@code @EventBusSubscriber} classes (found by reading class
 * files under its package with ASM, without loading the others), and lets the bootstrap post lifecycle events to every
 * ported mod's bus.
 */
public final class ModLoader {
    private static final Logger LOGGER = LoggerFactory.getLogger("NeoForgePort");
    private static final Map<String, ModContainer> CONTAINERS = new LinkedHashMap<>();
    private static ModContainer active;

    static Map<String, ModContainer> containers() {
        return Collections.unmodifiableMap(CONTAINERS);
    }

    static ModContainer active() {
        if (active == null) throw new IllegalStateException("No ported mod is being loaded");
        return active;
    }

    @Nullable
    static ModContainer activeOrNull() {
        return active;
    }

    public static List<ModContainer> mods() {
        return List.copyOf(CONTAINERS.values());
    }

    /** Constructs a ported mod; {@code packagePrefix} like {@code "slimeknights/tconstruct/"}. */
    public static ModContainer load(String modId, String displayName, String version, Class<?> modClass, String packagePrefix) {
        ModContainer container = new ModContainer(modId, displayName, version);
        CONTAINERS.put(modId, container);
        ModContainer previous = active;
        active = container;
        try {
            construct(modClass, container);
            registerSubscribers(modId, packagePrefix, container);
        } finally {
            active = previous;
        }
        return container;
    }

    private static void construct(Class<?> modClass, ModContainer container) {
        try {
            for (Constructor<?> ctor : modClass.getDeclaredConstructors()) {
                Class<?>[] types = ctor.getParameterTypes();
                Object[] args = new Object[types.length];
                boolean ok = true;
                for (int i = 0; i < types.length; i++) {
                    if (types[i] == IEventBus.class) args[i] = container.getEventBus();
                    else if (types[i] == ModContainer.class) args[i] = container;
                    else if (types[i] == Dist.class) args[i] = FMLEnvironment.getDist();
                    else ok = false;
                }
                if (ok) {
                    ctor.setAccessible(true);
                    ctor.newInstance(args);
                    return;
                }
            }
            throw new IllegalStateException("No usable constructor in " + modClass.getName());
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Could not construct " + modClass.getName(), e.getCause() != null ? e.getCause() : e);
        }
    }

    /** Posts an event to every ported mod's bus, each with its container current. */
    public static void postModEvent(Function<ModContainer, ? extends Event> factory) {
        for (ModContainer c : CONTAINERS.values()) {
            ModContainer previous = active;
            active = c;
            try {
                c.getEventBus().post(factory.apply(c));
            } finally {
                active = previous;
            }
        }
    }

    private static final String SUBSCRIBER = Type.getDescriptor(EventBusSubscriber.class);

    private static void registerSubscribers(String modId, String packagePrefix, ModContainer container) {
        List<String> classes = new ArrayList<>();
        for (Path root : FabricLoader.getInstance().getModContainer("wildminds").orElseThrow().getRootPaths()) {
            Path dir = root.resolve(packagePrefix);
            if (!Files.isDirectory(dir)) continue;
            try (Stream<Path> files = Files.walk(dir)) {
                files.filter(p -> p.toString().endsWith(".class")).sorted().forEach(p -> {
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
        Dist dist = FMLEnvironment.getDist();
        for (String name : classes) {
            try {
                Class<?> c = Class.forName(name, true, ModLoader.class.getClassLoader());
                EventBusSubscriber sub = c.getAnnotation(EventBusSubscriber.class);
                if (sub == null || !List.of(sub.value()).contains(dist)) continue;
                registerStatic(c, container.getEventBus());
            } catch (ClassNotFoundException | LinkageError e) {
                LOGGER.error("Could not register event subscriber {}", name, e);
            }
        }
    }

    /** NeoForge's split: listeners of mod bus events go on the mod's bus, the rest on the game bus. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void registerStatic(Class<?> c, IEventBus modBus) {
        MethodHandles.Lookup lookup = MethodHandles.lookup();
        for (Method m : c.getDeclaredMethods()) {
            SubscribeEvent ann = m.getAnnotation(SubscribeEvent.class);
            if (ann == null || !Modifier.isStatic(m.getModifiers()) || m.getParameterCount() != 1) continue;
            Class<?> type = m.getParameterTypes()[0];
            if (!Event.class.isAssignableFrom(type)) continue;
            try {
                m.setAccessible(true);
                MethodHandle handle = lookup.unreflect(m);
                IEventBus bus = IModBusEvent.class.isAssignableFrom(type) ? modBus : NeoForge.EVENT_BUS;
                bus.addListener(ann.priority(), ann.receiveCanceled(), (Class) type, event -> {
                    try {
                        handle.invoke(event);
                    } catch (RuntimeException | Error e) {
                        throw e;
                    } catch (Throwable t) {
                        throw new RuntimeException(t);
                    }
                });
            } catch (IllegalAccessException e) {
                LOGGER.error("Could not register {}#{}", c.getName(), m.getName(), e);
            }
        }
    }

    /** The class's name if it is an {@code @EventBusSubscriber} of this mod (or of no mod in particular). */
    @Nullable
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
