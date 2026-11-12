package com.vanillaplus.knowledge;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.mixin.PlayerAdvancementsInvoker;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The server-side owner of the v0.12 knowledge line.
 *
 * <p>Design section 4 of the task book puts every decision about knowledge,
 * rewards and gating on the server. This class is that server decision point:
 * the rest of the mod <em>records facts</em> ({@link #record}) and <em>asks for
 * abilities</em> ({@link #hasPermission}); it never inspects advancements or
 * invents completion itself.
 *
 * <p>Completion is derived, not stored: the graph's requirements are re-tested
 * against the recorded events plus the reliable vanilla advancements, so a node
 * the player really earned before the graph was rewritten still holds, and a
 * renamed display title can never detach an ability.
 */
public final class KnowledgeManager {
	private KnowledgeManager() {
	}

	/** Stable full-completion criterion retained alongside individual condition criteria. */
	public static final String CRITERION = "knowledge";

	/** Free slot count of the player's main inventory (armour and offhand excluded). */
	private static final int MAIN_SLOTS = 36;

	/**
	 * The player whose advancement tree is being filtered. The visibility
	 * evaluator is a static call deep inside {@code PlayerAdvancements}, so the
	 * player is carried across it in a thread-local set by the mixin that wraps
	 * {@code flushDirty}. It is always cleared again in a finally block.
	 */
	private static final ThreadLocal<ServerPlayer> VISIBILITY_PLAYER = new ThreadLocal<>();

	public static void setVisibilityPlayer(ServerPlayer player) {
		VISIBILITY_PLAYER.set(player);
	}

	public static void clearVisibilityPlayer() {
		VISIBILITY_PLAYER.remove();
	}

	public static ServerPlayer visibilityPlayer() {
		return VISIBILITY_PLAYER.get();
	}

	// ------------------------------------------------------------------
	// Storage
	// ------------------------------------------------------------------

	private static KnowledgeData data(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		return server == null ? null : KnowledgeData.get(server);
	}

	public static KnowledgeState state(ServerPlayer player) {
		KnowledgeData data = data(player);
		return data == null ? new KnowledgeState() : data.state(player.getUUID());
	}

	private static void persist(ServerPlayer player, KnowledgeState state) {
		KnowledgeData data = data(player);
		if (data != null) {
			data.flush(player.getUUID(), state);
		}
	}

	/** Writes the player's state back to the world save. */
	public static void save(ServerPlayer player) {
		KnowledgeState state = state(player);
		persist(player, state);
	}

	// ------------------------------------------------------------------
	// Recording real events (design section 6.3)
	// ------------------------------------------------------------------

	/**
	 * Records a fact the server actually observed and re-derives knowledge.
	 *
	 * @return {@code true} when this is the first time the player is credited
	 */
	public static boolean record(ServerPlayer player, String eventId) {
		if (player == null || eventId == null) {
			return false;
		}
		KnowledgeState state = state(player);
		if (!state.events().add(eventId)) {
			return false;
		}
		for (var entry : KnowledgeGraph.practiceGrants().entrySet()) {
			if (entry.getValue().triggerEvent().equals(eventId)) {
				state.queueGrant(entry.getKey());
			}
		}
		state.invalidate();
		persist(player, state);
		evaluate(player);
		return true;
	}

	/** Records delivery for its offline owner without crediting nearby bystanders. */
	public static void record(net.minecraft.server.MinecraftServer server, java.util.UUID owner, String eventId) {
		ServerPlayer online = server.getPlayerList().getPlayer(owner);
		if (online != null) { record(online, eventId); return; }
		KnowledgeData data = KnowledgeData.get(server);
		KnowledgeState state = data.state(owner);
		if (state.events().add(eventId)) {
			for (var entry : KnowledgeGraph.practiceGrants().entrySet()) {
				if (entry.getValue().triggerEvent().equals(eventId)) state.queueGrant(entry.getKey());
			}
			state.invalidate(); data.flush(owner, state);
		}
	}

	/** Credits the event to every listed player, each with its own record. */
	public static void recordEach(Iterable<ServerPlayer> players, String eventId) {
		for (ServerPlayer player : players) {
			record(player, eventId);
		}
	}

	public static boolean hasEvent(ServerPlayer player, String eventId) {
		return state(player).events().contains(eventId);
	}

	public static int countEvents(ServerPlayer player, String prefix) {
		int count = 0;
		for (String event : state(player).events()) {
			if (event.startsWith(prefix)) {
				count++;
			}
		}
		return count;
	}

	// ------------------------------------------------------------------
	// Derivation
	// ------------------------------------------------------------------

	/** Re-tests every node and refreshes the derived permission cache. */
	public static void evaluate(ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		if (server == null) {
			return;
		}
		KnowledgeState state = state(player);
		boolean changed = syncVanillaFacts(player, state);

		Set<String> completed = new LinkedHashSet<>();
		// A handful of bounded passes is enough: the graph is nearly acyclic and
		// a node can only add to the set, never invalidate an earlier answer.
		for (int pass = 0; pass < KnowledgeGraph.all().size(); pass++) {
			boolean progress = false;
			for (KnowledgeNode node : KnowledgeGraph.all()) {
				if (completed.contains(node.id())) {
					continue;
				}
				if (isNodeDone(player, node.id()) || requirementsHold(player, state, completed, node.requirements())) {
					completed.add(node.id());
					progress = true;
				}
			}
			if (!progress) {
				break;
			}
		}

		Set<String> permissions = new LinkedHashSet<>(state.legacyPermissions());
		for (KnowledgeNode node : KnowledgeGraph.all()) {
			if (completed.contains(node.id())) {
				permissions.addAll(node.permissions());
			}
		}
		for (var entry : KnowledgeGraph.directPermissionRules().entrySet()) {
			if (test(player, state, completed, entry.getValue())) {
				permissions.add(entry.getKey());
			}
		}

		boolean permissionsChanged = !permissions.equals(state.permissions());
		if (!completed.equals(state.completedNodes()) || permissionsChanged) {
			changed = true;
		}
		state.completedNodes().clear();
		state.completedNodes().addAll(completed);
		state.permissions().clear();
		state.permissions().addAll(permissions);
		state.markEvaluated(player.tickCount);
		if (changed) {
			persist(player, state);
		}

		for (KnowledgeNode node : KnowledgeGraph.all()) {
			syncProgress(player, node, state, completed);
			if (completed.contains(node.id())) {
				award(player, node, state);
			}
		}
		if (permissionsChanged && player.connection != null) {
			com.vanillaplus.mixin.RecipeSyncInvoker.vanillaplus$sendRecipes(player, false);
		}
	}

	/**
	 * Reliable vanilla progress backfills the matching record (design 3.5: "沿用
	 * 原版击退劫掠条件", "沿用末影龙完成进度", and section 7's "可从可靠原版记录
	 * 恢复的经历补记").
	 */
	private static boolean syncVanillaFacts(ServerPlayer player, KnowledgeState state) {
		boolean changed = false;
		changed |= backfill(player, state, KnowledgeGraph.VANILLA_RAID_WIN, KnowledgeIds.EVENT_RAID_WON);
		changed |= backfill(player, state, KnowledgeGraph.VANILLA_DRAGON_KILL, KnowledgeIds.EVENT_DRAGON_KILLED);
		changed |= backfill(player, state, KnowledgeGraph.VANILLA_ENCHANT_ITEM, KnowledgeIds.EVENT_ENCHANT_AT_TABLE);
		return changed;
	}

	private static boolean backfill(ServerPlayer player, KnowledgeState state, String advancementPath, String eventId) {
		if (state.events().contains(eventId) || !hasVanilla(player, advancementPath)) {
			return false;
		}
		return state.events().add(eventId);
	}

	private static boolean requirementsHold(ServerPlayer player, KnowledgeState state, Set<String> completed,
			List<List<KnowledgeCondition>> requirements) {
		for (List<KnowledgeCondition> group : requirements) {
			if (group.isEmpty()) {
				continue;
			}
			boolean any = false;
			for (KnowledgeCondition condition : group) {
				if (test(player, state, completed, condition)) {
					any = true;
					break;
				}
			}
			if (!any) {
				return false;
			}
		}
		return true;
	}

	private static boolean test(ServerPlayer player, KnowledgeState state, Set<String> completed,
			KnowledgeCondition condition) {
		return switch (condition) {
			case KnowledgeCondition.Event event -> state.events().contains(event.eventId());
			case KnowledgeCondition.EventCount count -> countWithPrefix(state, count.prefix()) >= count.count();
			case KnowledgeCondition.NodeDone done -> done(player, completed, done.nodeId());
			case KnowledgeCondition.AnyNodesDone any -> {
				int hits = 0;
				for (String id : any.nodeIds()) {
					if (done(player, completed, id)) {
						hits++;
					}
				}
				yield hits >= any.count();
			}
			case KnowledgeCondition.VanillaAdvancement vanilla -> hasVanilla(player, vanilla.path());
		};
	}

	private static boolean done(ServerPlayer player, Set<String> completed, String nodeId) {
		// The persisted vanilla mirror is trusted as well, so a node the player
		// really finished keeps counting even if a later graph revision cannot
		// re-derive it from the recorded events alone.
		return completed.contains(nodeId) || isNodeDone(player, nodeId);
	}

	private static int countWithPrefix(KnowledgeState state, String prefix) {
		int count = 0;
		for (String event : state.events()) {
			if (event.startsWith(prefix)) {
				count++;
			}
		}
		return count;
	}

	public static boolean hasVanilla(ServerPlayer player, String path) {
		MinecraftServer server = player.level().getServer();
		if (server == null) {
			return false;
		}
		AdvancementHolder holder = server.getAdvancements().get(Identifier.withDefaultNamespace(path));
		return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	/** Mirrors satisfied conditions onto vanilla progress before full completion. */
	private static void syncProgress(ServerPlayer player, KnowledgeNode node, KnowledgeState state, Set<String> completed) {
		AdvancementHolder holder = player.level().getServer().getAdvancements().get(VanillaPlusMod.id(node.id()));
		if (holder == null) return;
		AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
		if (progress.isDone()) return;
		for (KnowledgeCriteria.Step step : KnowledgeCriteria.steps(node)) {
			var criterion = progress.getCriterion(step.name());
			if (criterion == null) continue;
			boolean satisfied = step.alternatives().stream().anyMatch(condition -> test(player, state, completed, condition));
			if (satisfied == criterion.isDone()) continue;
			if (satisfied) player.getAdvancements().award(holder, step.name());
			else player.getAdvancements().revoke(holder, step.name());
		}
	}

	private static void award(ServerPlayer player, KnowledgeNode node, KnowledgeState state) {
		MinecraftServer server = player.level().getServer();
		if (server == null) {
			return;
		}
		AdvancementHolder holder = server.getAdvancements().get(VanillaPlusMod.id(node.id()));
		if (holder != null) {
			AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
			if (progress.getCriterion(CRITERION) != null && !progress.getCriterion(CRITERION).isDone()) {
				player.getAdvancements().award(holder, CRITERION);
			}
		}
		if (!state.granted().contains(node.id()) && !node.grants().isEmpty()
				&& state.queueGrant(node.id())) {
			persist(player, state);
		}
	}

	public static boolean isNodeDone(ServerPlayer player, String nodeId) {
		MinecraftServer server = player.level().getServer();
		if (server == null) {
			return false;
		}
		AdvancementHolder holder = server.getAdvancements().get(VanillaPlusMod.id(nodeId));
		return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
	}

	// ------------------------------------------------------------------
	// Abilities
	// ------------------------------------------------------------------

	public static boolean hasPermission(ServerPlayer player, String permission) {
		if (player == null || permission == null) {
			return false;
		}
		KnowledgeState state = state(player);
		if (!state.isEvaluated()) {
			evaluate(player);
		}
		return state.permissions().contains(permission);
	}

	/** Convenience for gates that only have a {@link Player} in hand. */
	public static boolean hasPermission(Player player, String permission) {
		return player instanceof ServerPlayer serverPlayer && hasPermission(serverPlayer, permission);
	}

	/** Enchantment ids a pre-v0.12 save could already cast (design section 7). */
	public static boolean hasLegacySpell(ServerPlayer player, Identifier enchantmentId) {
		Set<String> spells = state(player).legacySpells();
		return spells.contains(enchantmentId.toString()) || (enchantmentId.getNamespace().equals("minecraft")
				&& spells.contains(enchantmentId.getPath()));
	}

	public static void grantLegacyPermission(ServerPlayer player, String permission) {
		KnowledgeState state = state(player);
		if (state.legacyPermissions().add(permission)) {
			state.invalidate();
			persist(player, state);
		}
	}

	/**
	 * Marks a player as a member of the one-time co-operative practice (design
	 * 6.1). The memorial is a record only: it grants no knowledge, so a member
	 * who has not learned 留住余息 still cannot switch a device on.
	 */
	public static void recordCoopMemorial(ServerPlayer player) {
		KnowledgeState state = state(player);
		if (!state.coopMember()) {
			state.setCoopMember(true);
			persist(player, state);
		}
	}

	public static void grantLegacySpell(ServerPlayer player, String enchantmentId) {
		KnowledgeState state = state(player);
		if (state.legacySpells().add(enchantmentId)) {
			persist(player, state);
		}
	}

	// ------------------------------------------------------------------
	// Preview (design 2.1.2 and 6.8)
	// ------------------------------------------------------------------

	/** True when the node itself should already be drawn for this player. */
	public static boolean isRevealed(ServerPlayer player, KnowledgeNode node) {
		if (node.isRoot()) {
			return true;
		}
		if (isNodeDone(player, node.id())) {
			return true;
		}
		if (state(player).previews().contains(node.id())) {
			return true;
		}
		for (String parent : node.previewParents()) {
			if (isNodeDone(player, parent)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Records a shared preview right. The node is only revealed, never
	 * completed: "接收者获得预览，不获得完成、奖励、实际到访或施法权限"
	 * (design 6.8).
	 *
	 * @return {@code true} when the right is new
	 */
	public static boolean grantPreview(ServerPlayer player, String nodeId) {
		KnowledgeNode node = KnowledgeGraph.get(nodeId);
		if (node == null || node.isRoot()) {
			return false;
		}
		KnowledgeState state = state(player);
		if (!state.previews().add(nodeId)) {
			return false;
		}
		persist(player, state);
		refreshTree(player, nodeId);
		return true;
	}

	/** Forces the vanilla tree to re-evaluate visibility for one node's root. */
	public static void refreshTree(ServerPlayer player, String nodeId) {
		MinecraftServer server = player.level().getServer();
		if (server == null) {
			return;
		}
		AdvancementHolder holder = server.getAdvancements().get(VanillaPlusMod.id(nodeId));
		if (holder != null) {
			((PlayerAdvancementsInvoker) player.getAdvancements()).vanillaplus$markForVisibilityUpdate(holder);
		}
	}

	/**
	 * Nodes the player knows about but has not finished — the only ones a book
	 * may hand on (design 8: "选择一条已知且可分享的下一节点").
	 */
	public static List<KnowledgeNode> shareableNodes(ServerPlayer player) {
		List<KnowledgeNode> result = new ArrayList<>();
		for (KnowledgeNode node : KnowledgeGraph.all()) {
			if (node.isRoot() || isNodeDone(player, node.id())) {
				continue;
			}
			if (isRevealed(player, node)) {
				result.add(node);
			}
		}
		return result;
	}

	/** Server-side confirmation that this player may pass this node on. */
	public static boolean mayShare(ServerPlayer player, String nodeId) {
		KnowledgeNode node = KnowledgeGraph.get(nodeId);
		return node != null && !node.isRoot() && !isNodeDone(player, node.id()) && isRevealed(player, node);
	}

	// ------------------------------------------------------------------
	// One-time materials (design 6.1)
	// ------------------------------------------------------------------

	private static List<ItemStack> grantStacks(String key) {
		KnowledgeNode node = KnowledgeGraph.get(key);
		if (node != null) {
			List<ItemStack> stacks = new ArrayList<>(node.grants().size());
			for (KnowledgeNode.Grant grant : node.grants()) {
				stacks.add(grant.create());
			}
			return stacks;
		}
		KnowledgeGraph.PracticeGrant practice = KnowledgeGraph.practiceGrants().get(key);
		if (practice != null) {
			return List.of(practice.grant().create());
		}
		return List.of();
	}

	/**
	 * Hands out owed materials, but only when the inventory can take the whole
	 * stack: "背包不足保留待领取，不丢弃奖励" (design 6.1). Nothing is ever
	 * dropped, so a full inventory simply waits.
	 */
	public static void deliverGrants(ServerPlayer player, KnowledgeState state) {
		if (state.pending().isEmpty()) {
			return;
		}
		boolean changed = false;
		for (String key : new ArrayList<>(state.pending().keySet())) {
			List<ItemStack> stacks = grantStacks(key);
			if (stacks.isEmpty()) {
				state.pending().remove(key);
				state.granted().add(key);
				changed = true;
				continue;
			}
			if (!canHold(player, stacks)) {
				continue;
			}
			for (ItemStack stack : stacks) {
				player.getInventory().add(stack);
			}
			state.pending().remove(key);
			state.granted().add(key);
			changed = true;
		}
		if (changed) {
			persist(player, state);
		}
	}

	private static boolean canHold(ServerPlayer player, List<ItemStack> stacks) {
		return com.vanillaplus.util.InventoryDelivery.canHold(player, stacks);
	}
}
