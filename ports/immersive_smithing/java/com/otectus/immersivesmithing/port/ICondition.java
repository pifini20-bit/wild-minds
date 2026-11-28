package com.otectus.immersivesmithing.port;

/** Forge's ICondition, for the data loaders' contexts (Immersive Smithing port); conditions are read by {@link CraftingHelper}. */
public interface ICondition {
    interface IContext {
        IContext EMPTY = new IContext() {};
    }
}
