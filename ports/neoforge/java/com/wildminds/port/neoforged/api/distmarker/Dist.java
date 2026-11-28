package com.wildminds.port.neoforged.api.distmarker;

public enum Dist {
    CLIENT,
    DEDICATED_SERVER;

    public boolean isDedicatedServer() {
        return this == DEDICATED_SERVER;
    }

    public boolean isClient() {
        return this == CLIENT;
    }
}
