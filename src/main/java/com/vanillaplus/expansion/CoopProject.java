package com.vanillaplus.expansion;

import com.mojang.serialization.Codec;
import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.knowledge.KnowledgeManager;
import com.vanillaplus.util.InventoryDelivery;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.*;

/** Voluntary projects hold actual inputs and route only the actual first batch. */
public class CoopProject extends SavedData {
	public static final Codec<CoopProject> CODEC = CompoundTag.CODEC.xmap(CoopProject::new, CoopProject::toTag);
	public static final SavedDataType<CoopProject> TYPE = new SavedDataType<>(VanillaPlusMod.id("coop_project"), CoopProject::new, CODEC, DataFixTypes.LEVEL);
	public static final String CATALYST = "catalyst", CAULDRON = "cauldron", BOTTLE = "bottle";
	private static final Map<String, Item> INPUTS = Map.of(CATALYST, Items.SCULK_CATALYST, CAULDRON, Items.CAULDRON, BOTTLE, Items.GLASS_BOTTLE);
	private final Map<UUID, Project> projects = new LinkedHashMap<>();
	private static final class Project {
		final Set<UUID> members = new LinkedHashSet<>();
		final Set<String> inputs = new LinkedHashSet<>();
		UUID collector;
		boolean materialsHanded, completed;
		String dimension = "";
		long pot;
		String catalystDimension = "", cauldronDimension = "";
		long catalystPos, cauldronPos;
		int pendingBottles;
	}
	public CoopProject() {}
	public CoopProject(CompoundTag tag) {
		CompoundTag saved = tag.getCompoundOrEmpty("projects");
		for (String id : saved.keySet()) {
			UUID owner = uuid(id); if (owner == null) continue;
			CompoundTag entry = saved.getCompoundOrEmpty(id);
			Project p = new Project();
			readMembers(entry.getStringOr("members", ""), p.members);
			p.members.add(owner);
			p.collector = uuid(entry.getStringOr("collector", id));
			if (p.collector == null || !p.members.contains(p.collector)) p.collector = owner;
			for (String input : entry.getStringOr("inputs", "").split("\n")) if (INPUTS.containsKey(input)) p.inputs.add(input);
			p.materialsHanded = entry.getBooleanOr("materials_handed", false);
			p.completed = entry.getBooleanOr("completed", false);
			p.dimension = entry.getStringOr("dimension", ""); p.pot = entry.getLongOr("pot", 0);
			p.catalystDimension = entry.getStringOr("catalyst_dimension", "");
			p.cauldronDimension = entry.getStringOr("cauldron_dimension", "");
			p.catalystPos = entry.getLongOr("catalyst_pos", 0);
			p.cauldronPos = entry.getLongOr("cauldron_pos", 0);
			p.pendingBottles = Math.max(0, entry.getIntOr("pending_bottles", 0));
			projects.put(owner, p);
		}
		// Preserve old completed memorials and outstanding bottles, never mint old inputs.
		if (saved.isEmpty() && tag.getBooleanOr("completed", false)) {
			UUID owner = uuid(tag.getStringOr("collector", ""));
			if (owner != null) {
				Project p = new Project(); p.collector = owner; p.completed = true; p.materialsHanded = true;
				readMembers(tag.getStringOr("members", ""), p.members); p.members.add(owner);
				if (Arrays.asList(tag.getStringOr("pending", "").split("\n")).contains(owner.toString())) p.pendingBottles = 1;
				projects.put(owner, p);
			}
		}
	}
	public static CoopProject get(MinecraftServer server) { return server.overworld().getDataStorage().computeIfAbsent(TYPE); }
	private Project projectOf(UUID player) {
		for (Project p : projects.values()) if (p.members.contains(player)) return p;
		return null;
	}
	public boolean create(UUID player) {
		if (projectOf(player) != null) return false;
		Project p = new Project(); p.members.add(player); p.collector = player;
		projects.put(player, p); setDirty(); return true;
	}
	public boolean join(UUID player, UUID owner) {
		Project p = projects.get(owner);
		if (projectOf(player) != null || p == null || p.materialsHanded || p.completed) return false;
		p.members.add(player); setDirty(); return true;
	}
	public boolean contribute(ServerPlayer player, String kind) {
		Project p = projectOf(player.getUUID()); Item item = INPUTS.get(kind);
		if (p == null || item == null || p.completed || p.materialsHanded || p.inputs.contains(kind)) return false;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (!stack.is(item)) continue;
			stack.shrink(1); player.getInventory().setChanged(); p.inputs.add(kind); setDirty(); return true;
		}
		return false;
	}
	public boolean designate(UUID owner, UUID collector) {
		Project p = projects.get(owner);
		if (p == null || p.materialsHanded || p.completed || !p.members.contains(collector)) return false;
		p.collector = collector; setDirty(); return true;
	}
	public boolean claimMaterials(ServerPlayer player) {
		Project p = projectOf(player.getUUID());
		if (p == null || p.materialsHanded || !player.getUUID().equals(p.collector) || p.inputs.size() != INPUTS.size()) return false;
		List<ItemStack> stacks = List.of(new ItemStack(Items.SCULK_CATALYST), new ItemStack(Items.CAULDRON), new ItemStack(Items.GLASS_BOTTLE));
		if (!InventoryDelivery.canHold(player, stacks)) return false;
		for (ItemStack stack : stacks) player.getInventory().add(stack);
		p.materialsHanded = true; setDirty(); return true;
	}
	/** Only an actual collector placement associates the project with this device. */
	public void placed(ServerPlayer player, ServerLevel level, BlockPos pos) {
		Project p = projectOf(player.getUUID());
		if (p == null || !p.materialsHanded || p.completed || !player.getUUID().equals(p.collector)) return;
		if (!p.dimension.isEmpty()) return;
		String dimension = level.dimension().identifier().toString();
		if (level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.CAULDRON)) {
			p.cauldronDimension = dimension; p.cauldronPos = pos.asLong();
		} else if (level.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.SCULK_CATALYST)) {
			p.catalystDimension = dimension; p.catalystPos = pos.asLong();
		} else return;
		if (dimension.equals(p.cauldronDimension) && dimension.equals(p.catalystDimension)
				&& BlockPos.of(p.catalystPos).above().asLong() == p.cauldronPos) {
			p.dimension = dimension; p.pot = p.cauldronPos;
		}
		setDirty();
	}
	public void removed(ServerLevel level, BlockPos pos) {
		String dimension = level.dimension().identifier().toString();
		for (Project p : projects.values()) {
			if (p.completed) continue;
			if (p.dimension.equals(dimension) && (p.pot == pos.asLong() || p.pot == pos.above().asLong())) {
				p.dimension = ""; setDirty();
			}
			if (p.cauldronPos == pos.asLong() && p.cauldronDimension.equals(dimension)) {
				p.cauldronDimension = ""; setDirty();
			}
			if (p.catalystPos == pos.asLong() && p.catalystDimension.equals(dimension)) {
				p.catalystDimension = ""; setDirty();
			}
		}
	}
	/** Takes ownership of the original batch; the caller must not hand it out again. */
	public boolean completeBottling(ServerLevel level, BlockPos pos, int count) {
		if (count <= 0 || !level.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.SCULK_CATALYST)
				|| !SoulFission.isEnabled(level, pos)) return false;
		for (Project p : projects.values()) {
			if (p.completed || !p.materialsHanded || p.pot != pos.asLong()
					|| !p.dimension.equals(level.dimension().identifier().toString())) continue;
			p.completed = true; p.pendingBottles = count; setDirty();
			deliverPending(level.getServer()); return true;
		}
		return false;
	}
	public void deliverPending(MinecraftServer server) {
		for (Project p : projects.values()) {
			if (!p.completed) continue;
			for (UUID member : p.members) {
				ServerPlayer player = server.getPlayerList().getPlayer(member);
				if (player != null) KnowledgeManager.recordCoopMemorial(player);
			}
			ServerPlayer collector = server.getPlayerList().getPlayer(p.collector);
			if (collector == null || p.pendingBottles <= 0) continue;
			ItemStack bottles = new ItemStack(Items.EXPERIENCE_BOTTLE, p.pendingBottles);
			if (!InventoryDelivery.canHold(collector, List.of(bottles))) continue;
			collector.getInventory().add(bottles); p.pendingBottles = 0; setDirty();
		}
	}
	/** Server-owned menu intents, regenerated after each operation. */
	public List<String> options(ServerPlayer player) {
		List<String> result = new ArrayList<>(); Project p = projectOf(player.getUUID());
		if (p == null) {
			result.add("create");
			for (var entry : projects.entrySet()) {
				if (entry.getValue().completed || entry.getValue().materialsHanded) continue;
				ServerPlayer owner = player.level().getServer().getPlayerList().getPlayer(entry.getKey());
				if (owner != null) result.add("join|" + entry.getKey() + "|" + owner.getGameProfile().name());
			}
		} else if (p.completed) result.add("completed");
		else if (p.materialsHanded) result.add("build");
		else {
			for (String kind : List.of(CATALYST, CAULDRON, BOTTLE)) result.add((p.inputs.contains(kind) ? "submitted|" : "contribute|") + kind);
			if (projects.get(player.getUUID()) == p) {
				for (UUID member : p.members) {
					ServerPlayer online = player.level().getServer().getPlayerList().getPlayer(member);
					if (online != null) result.add("collector|" + member + "|" + online.getGameProfile().name());
				}
			}
			ServerPlayer collector = player.level().getServer().getPlayerList().getPlayer(p.collector);
			result.add("designated|" + (collector == null ? p.collector.toString() : collector.getGameProfile().name()));
			if (player.getUUID().equals(p.collector) && p.inputs.size() == INPUTS.size()) result.add("materials");
		}
		return List.copyOf(result);
	}
	public boolean act(ServerPlayer player, String option) {
		if (!options(player).contains(option)) return false;
		String[] parts = option.split("\\|", 3);
		return switch (parts[0]) {
			case "create" -> create(player.getUUID());
			case "join" -> join(player.getUUID(), UUID.fromString(parts[1]));
			case "contribute" -> contribute(player, parts[1]);
			case "collector" -> designate(player.getUUID(), UUID.fromString(parts[1]));
			case "materials" -> claimMaterials(player);
			default -> false;
		};
	}
	public CompoundTag toTag() {
		CompoundTag result = new CompoundTag(), saved = new CompoundTag();
		for (var entry : projects.entrySet()) {
			Project p = entry.getValue(); CompoundTag tag = new CompoundTag();
			tag.putString("members", String.join("\n", p.members.stream().map(UUID::toString).toList()));
			tag.putString("inputs", String.join("\n", p.inputs)); tag.putString("collector", p.collector.toString());
			tag.putBoolean("materials_handed", p.materialsHanded); tag.putBoolean("completed", p.completed);
			tag.putString("dimension", p.dimension); tag.putLong("pot", p.pot); tag.putInt("pending_bottles", p.pendingBottles);
			tag.putString("catalyst_dimension", p.catalystDimension); tag.putLong("catalyst_pos", p.catalystPos);
			tag.putString("cauldron_dimension", p.cauldronDimension); tag.putLong("cauldron_pos", p.cauldronPos);
			saved.put(entry.getKey().toString(), tag);
		}
		result.put("projects", saved); return result;
	}
	private static UUID uuid(String value) { try { return UUID.fromString(value); } catch (IllegalArgumentException ignored) { return null; } }
	private static void readMembers(String value, Set<UUID> target) {
		for (String id : value.split("\n")) { UUID member = uuid(id); if (member != null) target.add(member); }
	}
}
