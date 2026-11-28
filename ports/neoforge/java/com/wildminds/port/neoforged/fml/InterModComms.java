package com.wildminds.port.neoforged.fml;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;

public final class InterModComms {
    public record IMCMessage(String senderModId, String modId, String method, Supplier<?> messageSupplier) {
        @SuppressWarnings("unchecked")
        public <T> Supplier<T> getMessageSupplier() {
            return (Supplier<T>) messageSupplier;
        }
    }

    private static final Map<String, List<IMCMessage>> MESSAGES = new ConcurrentHashMap<>();

    public static boolean sendTo(String modId, String method, Supplier<?> thing) {
        String sender = ModLoadingContext.get().getActiveNamespace();
        MESSAGES.computeIfAbsent(modId, k -> new ArrayList<>()).add(new IMCMessage(sender, modId, method, thing));
        return true;
    }

    public static Stream<IMCMessage> getMessages(String modId) {
        return getMessages(modId, m -> true);
    }

    public static Stream<IMCMessage> getMessages(String modId, Predicate<String> methodMatcher) {
        List<IMCMessage> list = MESSAGES.getOrDefault(modId, List.of());
        return list.stream().filter(m -> methodMatcher.test(m.method()));
    }

    private InterModComms() {}
}
