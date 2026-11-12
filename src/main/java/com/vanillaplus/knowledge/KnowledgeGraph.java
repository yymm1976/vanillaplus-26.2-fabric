package com.vanillaplus.knowledge;

import com.vanillaplus.item.ModItems;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.vanillaplus.knowledge.KnowledgeCondition.anyOf;
import static com.vanillaplus.knowledge.KnowledgeCondition.event;
import static com.vanillaplus.knowledge.KnowledgeCondition.node;
import static com.vanillaplus.knowledge.KnowledgeNode.grant;

/**
 * The v0.12 development line as data (design section 3).
 *
 * <p>Everything the game needs to know about a node — its prerequisites, the
 * recorded events behind it, the abilities it opens and the one-time materials
 * it hands out — lives in this one table, so the advancement JSON, the hover
 * text, the visibility rule and the server-side gates cannot drift apart.
 *
 * <p>{@code parent} is the cosmetic tree edge only. Real prerequisites are
 * {@code previewParents} (what reveals the node) plus {@code requirements}
 * (what completes it); a node may therefore sit in one branch while really
 * depending on another one, which is what design 3.1 asks for when it says the
 * four casting groups must not be chained together.
 */
public final class KnowledgeGraph {
	private KnowledgeGraph() {
	}

	/** The single advancement tab root. */
	public static final String ROOT = "root";

	public static final String BRANCH_ENCHANT = "enchant/root";
	public static final String BRANCH_CRAFT = "craft/root";
	public static final String BRANCH_SETTLEMENT = "settlement/root";
	public static final String BRANCH_OMEN = "omen/root";
	public static final String BRANCH_ACOUSTICS = "acoustics/root";
	public static final String BRANCH_ABYSS = "abyss/root";
	public static final List<String> BRANCH_FINALES = List.of("enchant/finale", "craft/finale",
			"settlement/village", "omen/finale", "acoustics/finale", "abyss/finale");

	/** 三类转化见证（design 3.2）。 */
	public static final List<String> WITNESS_NODES = List.of(
			"conversion/cold", "conversion/drown", "conversion/lightning");

	/** 三组高级直读，"任意两组" 的候选（design 3.1 箭无虚耗）。 */
	public static final List<String> ADVANCED_CAST_NODES = List.of(
			"enchant/element", "enchant/motion", "enchant/soul");

	/** 原版村庄英雄：击退劫掠的可靠原版记录（design 3.5）。 */
	public static final String VANILLA_RAID_WIN = "adventure/hero_of_the_village";
	/** 原版【结束了。】：末影龙的可靠原版记录（design 3.5）。 */
	public static final String VANILLA_DRAGON_KILL = "end/kill_dragon";
	/** 原版【附魔师】：亲自在附魔台完成一次附魔的可靠原版记录。 */
	public static final String VANILLA_ENCHANT_ITEM = "story/enchant_item";

	/** Vanilla professions whose master contact opens that profession's commissions. */
	public static final List<String> MASTER_PROFESSIONS = List.of(
			"armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman", "fletcher",
			"leatherworker", "librarian", "mason", "shepherd", "toolsmith", "weaponsmith");

	private static final List<KnowledgeNode> NODES = buildNodes();
	private static final Map<String, KnowledgeNode> BY_ID = index(NODES);
	private static final Map<String, List<KnowledgeNode>> CHILDREN = indexChildren(NODES);

	private static List<KnowledgeNode> buildNodes() {
		List<KnowledgeNode> nodes = new ArrayList<>();

		// 根与六个分支入口（design 2.1.1 分支入口可见）
		nodes.add(new KnowledgeNode(ROOT, null, List.of(), Items.KNOWLEDGE_BOOK,
				AdvancementType.TASK, false, 0, 0, List.of(), List.of(), List.of()));
		nodes.add(branch(BRANCH_ENCHANT, 2, Items.ENCHANTING_TABLE));
		nodes.add(branch(BRANCH_CRAFT, 5, Items.ANVIL));
		nodes.add(branch(BRANCH_SETTLEMENT, 8, Items.BELL));
		nodes.add(branch(BRANCH_OMEN, 11, Items.OMINOUS_BOTTLE));
		nodes.add(branch(BRANCH_ACOUSTICS, 14, Items.GOAT_HORN));
		nodes.add(branch(BRANCH_ABYSS, 17, Items.CONDUIT));

		// 3.2 专门的转化见证成就（可见、原版完成提示）
		nodes.add(new KnowledgeNode("conversion/cold", BRANCH_ENCHANT, List.of(BRANCH_ENCHANT),
				Items.POWDER_SNOW_BUCKET, AdvancementType.TASK, true, 2, -2,
				List.of(), List.of(), List.of(List.of(event(KnowledgeIds.EVENT_CONVERSION_COLD)))));
		nodes.add(new KnowledgeNode("conversion/drown", BRANCH_ENCHANT, List.of(BRANCH_ENCHANT),
				Items.TRIDENT, AdvancementType.TASK, true, 3, -2,
				List.of(), List.of(), List.of(List.of(event(KnowledgeIds.EVENT_CONVERSION_DROWN)))));
		nodes.add(new KnowledgeNode("conversion/lightning", BRANCH_ENCHANT, List.of(BRANCH_ENCHANT),
				Items.LIGHTNING_ROD.asList().getFirst(), AdvancementType.TASK, true, 4, -2,
				List.of(), List.of(), List.of(List.of(event(KnowledgeIds.EVENT_CONVERSION_LIGHTNING)))));

		// 3.1 附魔
		nodes.add(new KnowledgeNode("enchant/book", BRANCH_ENCHANT, List.of(BRANCH_ENCHANT),
				Items.ENCHANTED_BOOK, AdvancementType.TASK, true, 2, 2,
				List.of(), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_BOOK_OBTAINED)))));
		nodes.add(new KnowledgeNode("enchant/read", "enchant/book", List.of("enchant/book"),
				Items.ENCHANTING_TABLE, AdvancementType.GOAL, true, 2, 4,
				List.of(KnowledgeIds.PERM_CAST_BASIC), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_BOOK_OBTAINED)),
						List.of(event(KnowledgeIds.EVENT_ENCHANT_AT_TABLE)))));
		nodes.add(new KnowledgeNode("enchant/motion", BRANCH_ENCHANT, List.of(BRANCH_ENCHANT),
				Items.WIND_CHARGE, AdvancementType.TASK, false, 3, 4,
				List.of(KnowledgeIds.PERM_CAST_MOTION), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_TRIAL_COMPLETED)))));
		nodes.add(new KnowledgeNode("enchant/soul", BRANCH_ENCHANT, List.of(BRANCH_ENCHANT),
				Items.BOOK, AdvancementType.GOAL, true, 3, 6,
				List.of(KnowledgeIds.PERM_CAST_SOUL), List.of(grant(Items.BOOK, 1)),
				List.of(List.of(event(KnowledgeIds.EVENT_STRIP_FIRST)))));
		nodes.add(new KnowledgeNode("enchant/element", "conversion/cold", WITNESS_NODES,
				Items.SPLASH_POTION, AdvancementType.GOAL, false, 2, 6,
				List.of(KnowledgeIds.PERM_CAST_ELEMENTAL), List.of(),
				List.of(List.of(anyOf(WITNESS_NODES, 1)))));
		nodes.add(new KnowledgeNode("enchant/infinity", "enchant/motion", ADVANCED_CAST_NODES,
				Items.BOW, AdvancementType.CHALLENGE, true, 2, 8,
				List.of(KnowledgeIds.PERM_CAST_INFINITY), List.of(),
				List.of(List.of(anyOf(ADVANCED_CAST_NODES, 2)),
						List.of(event(KnowledgeIds.EVENT_INFINITY_BOOK)))));
		nodes.add(new KnowledgeNode("enchant/finale", BRANCH_ENCHANT,
				List.of("enchant/read", "enchant/element", "enchant/motion", "enchant/soul", "enchant/infinity"),
				Items.KNOWLEDGE_BOOK, AdvancementType.GOAL, true, 2, 10,
				List.of(), List.of(), List.of(List.of(node("enchant/read")), List.of(node("enchant/element")),
						List.of(node("enchant/motion")), List.of(node("enchant/soul")), List.of(node("enchant/infinity")))));

		// 3.3 工艺
		nodes.add(new KnowledgeNode("craft/forge_water", BRANCH_CRAFT, List.of(BRANCH_CRAFT),
				Items.WATER_BUCKET, AdvancementType.GOAL, true, 5, 2,
				List.of(KnowledgeIds.PERM_ANNEAL_MELT), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_SMELT_IRON_TAKEN)),
						List.of(event(KnowledgeIds.EVENT_CAULDRON_FILLED)))));
		nodes.add(new KnowledgeNode("craft/anneal", "craft/forge_water", List.of("craft/forge_water"),
				Items.CAMPFIRE, AdvancementType.TASK, true, 5, 4,
				List.of(), List.of(grant(Items.IRON_INGOT, 1)),
				List.of(List.of(node("craft/forge_water")),
						List.of(event(KnowledgeIds.EVENT_ANNEAL_DONE)))));
		nodes.add(new KnowledgeNode("craft/melt", "craft/forge_water", List.of("craft/forge_water"),
				Items.FIRE_CHARGE, AdvancementType.TASK, true, 5, 6,
				List.of(), List.of(),
				List.of(List.of(node("craft/forge_water")),
						List.of(event(KnowledgeIds.EVENT_MELT_DONE)))));
		nodes.add(new KnowledgeNode("craft/strip", BRANCH_CRAFT, List.of(BRANCH_CRAFT),
				ModItems.SWORD_BOOK_SHERD, AdvancementType.GOAL, true, 4, 4,
				List.of(KnowledgeIds.PERM_GRINDSTONE_STRIP), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_RESEARCH_SHERDS_STRIP)))));
		nodes.add(new KnowledgeNode("craft/wash", BRANCH_CRAFT, List.of(BRANCH_CRAFT),
				ModItems.CAULDRON_FLAME_SHERD, AdvancementType.GOAL, true, 4, 6,
				List.of(KnowledgeIds.PERM_CAULDRON_WASH), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_RESEARCH_SHERDS_WASH)))));
		nodes.add(new KnowledgeNode("craft/wash_done", "craft/wash", List.of("craft/wash"),
				Items.BREWING_STAND, AdvancementType.TASK, true, 4, 8,
				List.of(), List.of(),
				List.of(List.of(node("craft/wash")),
						List.of(event(KnowledgeIds.EVENT_WASH_DONE)))));
		nodes.add(new KnowledgeNode("craft/finale", BRANCH_CRAFT,
				List.of("craft/anneal", "craft/melt", "enchant/soul", "craft/wash_done"),
				Items.SMITHING_TABLE, AdvancementType.GOAL, true, 5, 8,
				List.of(), List.of(),
				List.of(List.of(node("craft/anneal")), List.of(node("craft/melt")),
						List.of(event(KnowledgeIds.EVENT_STRIP_FIRST)), List.of(node("craft/wash_done")))));

		// 3.4 聚落
		nodes.add(new KnowledgeNode("settlement/trade", BRANCH_SETTLEMENT, List.of(BRANCH_SETTLEMENT),
				Items.EMERALD, AdvancementType.TASK, true, 8, 2,
				List.of(), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_VILLAGER_TRADE)))));
		nodes.add(new KnowledgeNode("settlement/master", "settlement/trade", List.of("settlement/trade"),
				Items.VILLAGER_SPAWN_EGG, AdvancementType.GOAL, true, 8, 4,
				List.of(), List.of(),
				List.of(List.of(new KnowledgeCondition.EventCount("settlement/master_trade/", 1)))));
		nodes.add(new KnowledgeNode("settlement/map", "settlement/trade", List.of("settlement/master"),
				ModItems.LEY_LINE_MAP, AdvancementType.CHALLENGE, true, 7, 4,
				List.of(KnowledgeIds.PERM_LEY_LINE_MAP), List.of(),
				List.of(List.of(event(KnowledgeIds.eventMasterTrade("cartographer"))),
						List.of(new KnowledgeCondition.EventCount(KnowledgeIds.EVENT_STRUCTURE_PREFIX, 3)))));
		nodes.add(new KnowledgeNode("settlement/priest", "settlement/trade", List.of("settlement/master"),
				ModItems.LOST_ALCHEMY_NOTES, AdvancementType.GOAL, true, 7, 6,
				List.of(KnowledgeIds.PERM_PRIEST_NOTES), List.of(),
				List.of(List.of(event(KnowledgeIds.eventMasterTrade("cleric"))))));
		nodes.add(new KnowledgeNode("settlement/village", BRANCH_SETTLEMENT, List.of("settlement/trade"),
				Items.BELL, AdvancementType.GOAL, true, 8, 6,
				List.of(), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_VILLAGE_BELL)),
						List.of(event(KnowledgeIds.EVENT_ARTISAN_REPAIR)),
						List.of(event(KnowledgeIds.EVENT_MASTER_DELIVERY)))));

		// 3.5 不祥
		nodes.add(new KnowledgeNode("omen/raid", BRANCH_OMEN, List.of(BRANCH_OMEN),
				Items.OMINOUS_BOTTLE, AdvancementType.GOAL, true, 11, 2,
				List.of(KnowledgeIds.PERM_OMINOUS_ALCHEMY), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_RAID_WON)))));
		nodes.add(new KnowledgeNode("omen/brew", "omen/raid", List.of("omen/raid"),
				Items.BREWING_STAND, AdvancementType.TASK, true, 11, 4,
				List.of(), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_RAID_WON)),
						List.of(event(KnowledgeIds.EVENT_OMINOUS_BREWED)))));
		nodes.add(new KnowledgeNode("omen/dragon", BRANCH_OMEN, List.of(BRANCH_OMEN),
				Items.DRAGON_EGG, AdvancementType.CHALLENGE, true, 11, 6,
				List.of(KnowledgeIds.PERM_ENCHANTED_GOLDEN_APPLE, KnowledgeIds.PERM_OVERLOAD_RESET),
				List.of(), List.of(List.of(event(KnowledgeIds.EVENT_DRAGON_KILLED)))));
		nodes.add(new KnowledgeNode("omen/finale", BRANCH_OMEN, List.of("omen/raid", "omen/brew", "omen/dragon"),
				Items.OMINOUS_TRIAL_KEY, AdvancementType.GOAL, true, 11, 8,
				List.of(), List.of(),
				List.of(List.of(node("omen/raid")), List.of(node("omen/brew")),
						List.of(node("omen/dragon")))));

		// 3.5 声学
		nodes.add(new KnowledgeNode("acoustics/trial", BRANCH_ACOUSTICS, List.of(BRANCH_ACOUSTICS),
				Items.TRIAL_KEY, AdvancementType.GOAL, true, 14, 2,
				List.of(KnowledgeIds.PERM_SPECIAL_ARROWS, KnowledgeIds.PERM_CAST_MOTION), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_TRIAL_COMPLETED)))));
		nodes.add(new KnowledgeNode("acoustics/horn", "acoustics/trial", List.of("acoustics/trial"),
				Items.GOAT_HORN, AdvancementType.GOAL, true, 14, 4,
				List.of(KnowledgeIds.PERM_REGULAR_RESET), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_TRIAL_COMPLETED)),
						List.of(event(KnowledgeIds.EVENT_HORN_OBTAINED)))));
		nodes.add(new KnowledgeNode("acoustics/bulwark", BRANCH_ACOUSTICS, List.of(BRANCH_ACOUSTICS),
				Items.HEAVY_CORE, AdvancementType.GOAL, true, 14, 6,
				List.of(KnowledgeIds.PERM_BULWARK), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_HEAVY_CORE_OBTAINED)))));
		nodes.add(new KnowledgeNode("acoustics/finale", BRANCH_ACOUSTICS,
				List.of("acoustics/trial", "acoustics/horn", "acoustics/bulwark"),
				Items.JUKEBOX, AdvancementType.GOAL, true, 14, 8,
				List.of(), List.of(),
				List.of(List.of(node("acoustics/trial")), List.of(node("acoustics/horn")),
						List.of(node("acoustics/bulwark")))));

		// 3.5 深渊
		nodes.add(new KnowledgeNode("abyss/conduit", BRANCH_ABYSS, List.of(BRANCH_ABYSS),
				Items.CONDUIT, AdvancementType.GOAL, true, 17, 2,
				List.of(KnowledgeIds.PERM_PERSONAL_CONDUIT), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_CONDUIT_ACTIVATED)))));
		nodes.add(new KnowledgeNode("abyss/temple", "abyss/conduit", List.of("abyss/conduit"),
				Items.SPONGE, AdvancementType.CHALLENGE, true, 17, 4,
				List.of(KnowledgeIds.PERM_TEMPLE_RITUAL), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_CONDUIT_ACTIVATED)),
						List.of(event(KnowledgeIds.EVENT_MONUMENT_GUARDIAN_KILL)))));
		nodes.add(new KnowledgeNode("abyss/soul", BRANCH_ABYSS, List.of(BRANCH_ABYSS),
				Items.SCULK_CATALYST, AdvancementType.GOAL, true, 17, 6,
				List.of(KnowledgeIds.PERM_SOUL_DEVICE), List.of(),
				List.of(List.of(event(KnowledgeIds.EVENT_ANCIENT_CITY)),
						List.of(event(KnowledgeIds.EVENT_CATALYST_OBTAINED)),
						List.of(event(KnowledgeIds.EVENT_CATALYST_ABSORB_SEEN)))));
		nodes.add(new KnowledgeNode("abyss/bottling", "abyss/soul", List.of("abyss/soul"),
				Items.EXPERIENCE_BOTTLE, AdvancementType.TASK, true, 17, 8,
				List.of(), List.of(grant(Items.GLASS_BOTTLE, 1)),
				List.of(List.of(event(KnowledgeIds.EVENT_BOTTLING_FIRST)))));
		nodes.add(new KnowledgeNode("abyss/finale", BRANCH_ABYSS,
				List.of("abyss/conduit", "abyss/temple", "abyss/soul", "abyss/bottling"),
				Items.ECHO_SHARD, AdvancementType.GOAL, true, 17, 10,
				List.of(), List.of(),
				List.of(List.of(node("abyss/conduit")), List.of(node("abyss/temple")),
						List.of(node("abyss/soul")), List.of(node("abyss/bottling")))));

		// Branch memorials alone do not cover every settlement route. Require all
		// main-line nodes, but do not force all three alternative conversion witnesses.
		List<List<KnowledgeCondition>> finaleRequirements = nodes.stream()
				.filter(entry -> !entry.requirements().isEmpty() && !WITNESS_NODES.contains(entry.id()))
				.map(entry -> List.<KnowledgeCondition>of(node(entry.id()))).toList();
		nodes.add(new KnowledgeNode("finale", ROOT, BRANCH_FINALES, Items.DRAGON_BREATH,
				AdvancementType.CHALLENGE, true, 10, 12, List.of(), List.of(),
				finaleRequirements));
		return List.copyOf(nodes);
	}

	private static KnowledgeNode branch(String id, float x, Item icon) {
		return new KnowledgeNode(id, ROOT, List.of(ROOT), icon, AdvancementType.GOAL, false, x, 0,
				List.of(), List.of(), List.of());
	}

	private static Map<String, KnowledgeNode> index(List<KnowledgeNode> nodes) {
		Map<String, KnowledgeNode> map = new LinkedHashMap<>();
		for (KnowledgeNode node : nodes) {
			if (map.put(node.id(), node) != null) {
				throw new IllegalStateException("duplicate knowledge node " + node.id());
			}
		}
		return Map.copyOf(map);
	}

	private static Map<String, List<KnowledgeNode>> indexChildren(List<KnowledgeNode> nodes) {
		Map<String, List<KnowledgeNode>> map = new LinkedHashMap<>();
		for (KnowledgeNode node : nodes) {
			if (node.parent() != null) {
				map.computeIfAbsent(node.parent(), key -> new ArrayList<>()).add(node);
			}
		}
		map.replaceAll((key, value) -> List.copyOf(value));
		return Map.copyOf(map);
	}

	public static List<KnowledgeNode> all() {
		return NODES;
	}

	public static KnowledgeNode get(String id) {
		return BY_ID.get(id);
	}

	public static KnowledgeNode require(String id) {
		KnowledgeNode node = BY_ID.get(id);
		if (node == null) {
			throw new IllegalArgumentException("unknown knowledge node " + id);
		}
		return node;
	}

	public static List<KnowledgeNode> childrenOf(String id) {
		return CHILDREN.getOrDefault(id, List.of());
	}

	/**
	 * Abilities that are not tied to a visible node but still follow from real
	 * behaviour: the per-profession master contacts of design 3.4.
	 */
	public static Map<String, KnowledgeCondition> directPermissionRules() {
		Map<String, KnowledgeCondition> rules = new LinkedHashMap<>();
		for (String profession : MASTER_PROFESSIONS) {
			rules.put(KnowledgeIds.masterContact(profession),
					event(KnowledgeIds.eventMasterTrade(profession)));
		}
		return Map.copyOf(rules);
	}

	/**
	 * One-time materials of design 6.1 that belong to an 入门实践 rather than to a
	 * node: 批量蜜脾加工 and 首次特殊箭装配 have no visible node in the design's
	 * tables but are listed in the one-time handout table.
	 */
	public static Map<String, PracticeGrant> practiceGrants() {
		Map<String, PracticeGrant> grants = new LinkedHashMap<>();
		grants.put(KnowledgeIds.PRACTICE_WAX_BATCH,
				new PracticeGrant(KnowledgeIds.EVENT_WAX_BATCH, grant(Items.HONEYCOMB, 1)));
		grants.put(KnowledgeIds.PRACTICE_ARROW_ASSEMBLY,
				new PracticeGrant(KnowledgeIds.EVENT_ARROW_ASSEMBLY, grant(Items.ARROW, 4)));
		return Map.copyOf(grants);
	}

	/**
	 * Translation keys of one node. They live here, next to the graph, because
	 * both the data generator and the client tooltip need them: the JSON carries
	 * the clue, and the client swaps in the done text once the node is complete
	 * (design 2.1.3).
	 */
	public static String titleKey(KnowledgeNode node) {
		return "advancements.vanillaplus." + keyPath(node.id()) + ".title";
	}

	public static String descriptionKey(KnowledgeNode node) {
		return "advancements.vanillaplus." + keyPath(node.id()) + ".description";
	}

	public static String doneKey(KnowledgeNode node) {
		return "advancements.vanillaplus." + keyPath(node.id()) + ".done";
	}

	private static String keyPath(String nodeId) {
		return nodeId.replace('/', '.');
	}

	/** An 入门实践 handout and the recorded event that triggers it. */
	public record PracticeGrant(String triggerEvent, KnowledgeNode.Grant grant) {
	}
}
