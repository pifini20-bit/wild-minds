package com.wildminds.port.neoforged.neoforge.common.extensions;

import net.minecraft.resources.Identifier;

/** NeoForge's Identifier#compareNamespaced (injected into Identifier): namespace first, then path. */
public interface IdentifierExtension {
    default int compareNamespaced(Identifier o) {
        Identifier self = (Identifier) this;
        int ret = self.getNamespace().compareTo(o.getNamespace());
        return ret != 0 ? ret : self.getPath().compareTo(o.getPath());
    }
}
