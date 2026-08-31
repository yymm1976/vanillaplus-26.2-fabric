package com.vanillaplus.unlock;

/**
 * A named hidden unlock category.
 *
 * <p>The global hidden unlock system is intentionally coarse: a small set of
 * hidden advancements unlocks categories of enchanted books / forbidden
 * recipes, instead of one advancement per individual item.
 */
public record UnlockKey(String id) {
	public static final UnlockKey ELEMENTAL = new UnlockKey("elemental");
	public static final UnlockKey TACTICAL = new UnlockKey("tactical");
	public static final UnlockKey RANGED = new UnlockKey("ranged");
	public static final UnlockKey FORBIDDEN = new UnlockKey("forbidden");
	public static final UnlockKey CAULDRON_ARCHEOLOGY = new UnlockKey("cauldron_archeology");
	public static final UnlockKey GRINDSTONE_ARCHEOLOGY = new UnlockKey("grindstone_archeology");
}
