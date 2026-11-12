package com.vanillaplus.util;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.CustomData;

/**
 * Helper for reading/writing small custom data tags on entities via the 26.2
 * data component system.
 */
public final class EntityDataHelper {
	/** Marks a mob the mod itself turned with a lightning bolt (the goat path). */
	public static final String LIGHTNING_TRANSFORMED = "vp_lightning_transformed";

	private EntityDataHelper() {
	}

	public static CompoundTag getTag(Entity entity) {
		return entity.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
	}

	public static void setTag(Entity entity, CompoundTag tag) {
		entity.setComponent(DataComponents.CUSTOM_DATA, CustomData.of(tag));
	}

	/**
	 * Returns {@code null} when the entity carries nothing, so the reads below
	 * stay allocation-free for the overwhelmingly common case.
	 */
	private static CompoundTag readTag(Entity entity) {
		CustomData data = entity.get(DataComponents.CUSTOM_DATA);
		return data == null || data.isEmpty() ? null : data.copyTag();
	}

	public static boolean has(Entity entity, String key) {
		CompoundTag tag = readTag(entity);
		return tag != null && tag.contains(key);
	}

	public static boolean getBoolean(Entity entity, String key, boolean fallback) {
		CompoundTag tag = readTag(entity);
		return tag == null ? fallback : tag.getBooleanOr(key, fallback);
	}

	public static void putBoolean(Entity entity, String key, boolean value) {
		CompoundTag tag = getTag(entity);
		tag.putBoolean(key, value);
		setTag(entity, tag);
	}

	public static int getInt(Entity entity, String key, int fallback) {
		CompoundTag tag = readTag(entity);
		return tag == null ? fallback : tag.getIntOr(key, fallback);
	}

	public static void putInt(Entity entity, String key, int value) {
		CompoundTag tag = getTag(entity);
		tag.putInt(key, value);
		setTag(entity, tag);
	}

	public static String getString(Entity entity, String key, String fallback) {
		CompoundTag tag = readTag(entity);
		return tag == null ? fallback : tag.getStringOr(key, fallback);
	}

	public static long getLong(Entity entity, String key, long fallback) {
		CompoundTag tag = readTag(entity);
		return tag == null ? fallback : tag.getLongOr(key, fallback);
	}

	public static void putLong(Entity entity, String key, long value) {
		CompoundTag tag = getTag(entity);
		tag.putLong(key, value);
		setTag(entity, tag);
	}

	public static void putString(Entity entity, String key, String value) {
		CompoundTag tag = getTag(entity);
		tag.putString(key, value);
		setTag(entity, tag);
	}
}
