package com.otectus.immersivesmithing.material;

import net.minecraft.resources.Identifier;

/** The full metal content of a piece of equipment, before recycling efficiency is applied. */
public record RecyclingValue(Identifier family, int units, String rule) {}
