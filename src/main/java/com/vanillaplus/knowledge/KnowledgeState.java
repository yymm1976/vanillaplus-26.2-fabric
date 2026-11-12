package com.vanillaplus.knowledge;

import net.minecraft.nbt.CompoundTag;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One player's persistent slice of the v0.12 knowledge line.
 *
 * <p>Only <em>facts</em> are stored: recorded events, shared preview rights,
 * abilities inherited from the pre-v0.12 save, already-handed-out materials and
 * the one-time co-operative project marks. Node completion and the permission
 * set are derived, so a change to the graph never strands a save and a rename
 * of a display title can never detach an ability (design section 7).
 *
 * <p>Sets are serialised as newline-joined strings; no identifier in
 * {@link KnowledgeIds} contains a newline, so the encoding is unambiguous and
 * does not depend on list-tag accessors.
 */
public final class KnowledgeState {
	private final Set<String> events = new LinkedHashSet<>();
	private final Set<String> previews = new LinkedHashSet<>();
	private final Set<String> legacyPermissions = new LinkedHashSet<>();
	private final Set<String> legacySpells = new LinkedHashSet<>();
	private final Set<String> granted = new LinkedHashSet<>();
	private final Map<String, Integer> pending = new LinkedHashMap<>();
	private boolean coopMember;
	private boolean coopCollected;
	private boolean migrated;

	/** Derived, never persisted: invalidated by new facts and refreshed periodically. */
	private final Set<String> completedNodes = new LinkedHashSet<>();
	private final Set<String> permissions = new LinkedHashSet<>();
	private long evaluatedAt = Long.MIN_VALUE;
	private boolean evaluated;

	public Set<String> events() {
		return events;
	}

	public Set<String> previews() {
		return previews;
	}

	public Set<String> legacyPermissions() {
		return legacyPermissions;
	}

	/** Enchantment ids a pre-v0.12 save could already cast (design section 7). */
	public Set<String> legacySpells() {
		return legacySpells;
	}

	public Set<String> granted() {
		return granted;
	}

	public Map<String, Integer> pending() {
		return pending;
	}

	public boolean coopMember() {
		return coopMember;
	}

	public void setCoopMember(boolean value) {
		coopMember = value;
	}

	public boolean coopCollected() {
		return coopCollected;
	}

	public void setCoopCollected(boolean value) {
		coopCollected = value;
	}

	public boolean migrated() {
		return migrated;
	}

	public void setMigrated(boolean value) {
		migrated = value;
	}

	public Set<String> completedNodes() {
		return completedNodes;
	}

	public Set<String> permissions() {
		return permissions;
	}

	public boolean isEvaluatedFor(long tick) {
		return evaluated && evaluatedAt == tick;
	}
	public boolean isEvaluated() {
		return evaluated;
	}

	public void markEvaluated(long tick) {
		evaluated = true;
		evaluatedAt = tick;
	}

	public void invalidate() {
		evaluated = false;
	}

	/** Marks a one-time handout as owed; delivery happens when there is room. */
	public boolean queueGrant(String key) {
		if (granted.contains(key)) {
			return false;
		}
		return pending.putIfAbsent(key, 1) == null;
	}

	// ------------------------------------------------------------------
	// Serialisation
	// ------------------------------------------------------------------

	public CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.putString("events", join(events));
		tag.putString("previews", join(previews));
		tag.putString("legacy_permissions", join(legacyPermissions));
		tag.putString("legacy_spells", join(legacySpells));
		tag.putString("granted", join(granted));
		StringBuilder pendingText = new StringBuilder();
		for (Map.Entry<String, Integer> entry : pending.entrySet()) {
			if (entry.getValue() <= 0) {
				continue;
			}
			if (!pendingText.isEmpty()) {
				pendingText.append('\n');
			}
			pendingText.append(entry.getKey()).append('=').append(entry.getValue());
		}
		tag.putString("pending", pendingText.toString());
		tag.putBoolean("coop_member", coopMember);
		tag.putBoolean("coop_collected", coopCollected);
		tag.putBoolean("migrated", migrated);
		return tag;
	}

	public static KnowledgeState load(CompoundTag tag) {
		KnowledgeState state = new KnowledgeState();
		state.events.addAll(split(tag.getStringOr("events", "")));
		state.previews.addAll(split(tag.getStringOr("previews", "")));
		state.legacyPermissions.addAll(split(tag.getStringOr("legacy_permissions", "")));
		state.legacySpells.addAll(split(tag.getStringOr("legacy_spells", "")));
		state.granted.addAll(split(tag.getStringOr("granted", "")));
		for (String line : split(tag.getStringOr("pending", ""))) {
			int separator = line.lastIndexOf('=');
			if (separator <= 0) {
				continue;
			}
			try {
				int count = Integer.parseInt(line.substring(separator + 1));
				if (count > 0) {
					state.pending.merge(line.substring(0, separator), count, Integer::sum);
				}
			} catch (NumberFormatException ignored) {
				// A corrupt entry is dropped rather than breaking the whole save.
			}
		}
		state.coopMember = tag.getBooleanOr("coop_member", false);
		state.coopCollected = tag.getBooleanOr("coop_collected", false);
		state.migrated = tag.getBooleanOr("migrated", false);
		return state;
	}

	private static String join(Set<String> values) {
		return String.join("\n", values);
	}

	private static List<String> split(String value) {
		if (value.isEmpty()) {
			return List.of();
		}
		List<String> result = new ArrayList<>(Arrays.asList(value.split("\n", -1)));
		result.removeIf(String::isBlank);
		return result;
	}
}
