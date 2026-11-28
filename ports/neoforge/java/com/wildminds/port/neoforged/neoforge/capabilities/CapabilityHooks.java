package com.wildminds.port.neoforged.neoforge.capabilities;

/** The part of NeoForge's CapabilityHooks the capability classes read: whether registration is over. */
public final class CapabilityHooks {
    /** Set by the port's bootstrap once RegisterCapabilitiesEvent has been posted. */
    public static boolean initFinished = false;

    private CapabilityHooks() {}
}
