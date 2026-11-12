package com.vanillaplus.world;

import net.minecraft.world.entity.Entity;

/** Identifies the vehicle whose loot is currently being generated on this thread. */
public final class VehicleLootContext {
	private VehicleLootContext() {}
	public static final ThreadLocal<Entity> CURRENT = new ThreadLocal<>();
}
