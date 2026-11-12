package com.vanillaplus.knowledge;

/**
 * Stable identifiers for the v0.12 world-knowledge line (design section 3).
 *
 * <p>Two namespaces live here and both are <em>stable strings that never follow
 * a display title</em> (design section 7: "稳定 ID 不绑定显示标题，中文文案变化
 * 不能造成知识或奖励失联"):
 *
 * <ul>
 *   <li>{@code PERM_*} — the abilities the rest of the mod asks for. A gate
 *       never inspects an advancement or an event directly; it asks
 *       {@link KnowledgeManager#hasPermission} for one of these ids, so the
 *       permission table of design section 6.2 lives in exactly one place.</li>
 *   <li>{@code EVENT_*} — facts the server really observed (design section 6.3:
 *       "拿到铁锭不等于本人冶炼"). Events are recorded once and kept forever;
 *       nodes are derived from events, never the other way round.</li>
 * </ul>
 */
public final class KnowledgeIds {
	private KnowledgeIds() {
	}

	// ------------------------------------------------------------------
	// Permissions (design section 6.2, the ability table)
	// ------------------------------------------------------------------

	/** 基础直读 */
	public static final String PERM_CAST_BASIC = "casting/basic";
	/** 元素直读 */
	public static final String PERM_CAST_ELEMENTAL = "casting/elemental";
	/** 位移直读 */
	public static final String PERM_CAST_MOTION = "casting/motion";
	/** 灵魂直读 */
	public static final String PERM_CAST_SOUL = "casting/soul";
	/** 无限直读免耗 */
	public static final String PERM_CAST_INFINITY = "casting/infinity";

	/** 退火与熔毁 */
	public static final String PERM_ANNEAL_MELT = "craft/anneal_melt";
	/** 砂轮精准剥离 */
	public static final String PERM_GRINDSTONE_STRIP = "craft/grindstone_strip";
	/** 诅咒洗涤 */
	public static final String PERM_CAULDRON_WASH = "craft/cauldron_wash";

	/** 不祥炼金 */
	public static final String PERM_OMINOUS_ALCHEMY = "omen/ominous_alchemy";
	/** 附魔金苹果 */
	public static final String PERM_ENCHANTED_GOLDEN_APPLE = "omen/enchanted_golden_apple";
	/** 超载结构重置 */
	public static final String PERM_OVERLOAD_RESET = "omen/overload_reset";

	/** 常规结构重置（羊角） */
	public static final String PERM_REGULAR_RESET = "acoustics/regular_reset";
	/** 四种特殊箭制作 */
	public static final String PERM_SPECIAL_ARROWS = "acoustics/special_arrows";
	/** 重盾锻造 */
	public static final String PERM_BULWARK = "acoustics/bulwark";

	/** 随身潮涌 */
	public static final String PERM_PERSONAL_CONDUIT = "abyss/personal_conduit";
	/** 神殿声学仪式 */
	public static final String PERM_TEMPLE_RITUAL = "abyss/temple_ritual";
	/** 灵魂收集装置启用 */
	public static final String PERM_SOUL_DEVICE = "abyss/soul_device";

	/** 地脉地图交易与传送 */
	public static final String PERM_LEY_LINE_MAP = "settlement/ley_line_map";
	/** 失传炼金笔记交易 */
	public static final String PERM_PRIEST_NOTES = "settlement/priest_notes";

	/** 某职业的大师委托：与相应职业大师完成一笔普通交易。 */
	public static String masterContact(String professionPath) {
		return "settlement/master/" + professionPath;
	}

	// ------------------------------------------------------------------
	// Recorded events (design section 6.3, real behaviour only)
	// ------------------------------------------------------------------

	public static final String EVENT_BOOK_OBTAINED = "book_obtained";
	public static final String EVENT_ENCHANT_AT_TABLE = "enchant_at_table";
	public static final String EVENT_INFINITY_BOOK = "infinity_book";

	public static final String EVENT_CONVERSION_COLD = "conversion/cold";
	public static final String EVENT_CONVERSION_DROWN = "conversion/drown";
	public static final String EVENT_CONVERSION_LIGHTNING = "conversion/lightning";

	public static final String EVENT_TRIAL_COMPLETED = "trial/completed";
	public static final String EVENT_RAID_WON = "raid/won";
	public static final String EVENT_DRAGON_KILLED = "boss/dragon";
	public static final String EVENT_HORN_OBTAINED = "horn/obtained";
	public static final String EVENT_HEAVY_CORE_OBTAINED = "bulwark/heavy_core";

	public static final String EVENT_STRIP_FIRST = "craft/strip_first";
	public static final String EVENT_ANNEAL_DONE = "craft/anneal_done";
	public static final String EVENT_MELT_DONE = "craft/melt_done";
	public static final String EVENT_WASH_DONE = "craft/wash_done";
	public static final String EVENT_RESEARCH_SHERDS_STRIP = "craft/research_sherds_strip";
	public static final String EVENT_RESEARCH_SHERDS_WASH = "craft/research_sherds_wash";

	public static final String EVENT_SMELT_IRON_TAKEN = "craft/smelt_iron_taken";
	public static final String EVENT_CAULDRON_FILLED = "craft/cauldron_filled";
	public static final String EVENT_WAX_BATCH = "craft/wax_batch";
	public static final String EVENT_ARROW_ASSEMBLY = "acoustics/arrow_assembly";

	public static final String EVENT_VILLAGER_TRADE = "settlement/trade";
	public static final String EVENT_VILLAGE_BELL = "settlement/bell";
	public static final String EVENT_ARTISAN_REPAIR = "settlement/artisan_repair";
	public static final String EVENT_MASTER_DELIVERY = "settlement/master_delivery";

	/** 与某职业大师成交过一次普通交易。 */
	public static String eventMasterTrade(String professionPath) {
		return "settlement/master_trade/" + professionPath;
	}

	/** 亲自进入过某个真实结构。重复进入同类只记一次。 */
	public static String eventStructureVisit(String structureKind) {
		return "settlement/structure/" + structureKind;
	}

	public static final String EVENT_STRUCTURE_PREFIX = "settlement/structure/";

	public static final String EVENT_OMINOUS_BREWED = "omen/brewed";

	public static final String EVENT_CONDUIT_ACTIVATED = "abyss/conduit_activated";
	public static final String EVENT_MONUMENT_GUARDIAN_KILL = "abyss/monument_guardian";
	public static final String EVENT_ANCIENT_CITY = "abyss/ancient_city";
	public static final String EVENT_CATALYST_OBTAINED = "abyss/catalyst_obtained";
	public static final String EVENT_CATALYST_ABSORB_SEEN = "abyss/catalyst_absorb_seen";
	public static final String EVENT_BOTTLING_FIRST = "abyss/bottling_first";

	// ------------------------------------------------------------------
	// One-time practice grants that are not visible nodes (design 6.1)
	// ------------------------------------------------------------------

	public static final String PRACTICE_WAX_BATCH = "practice/wax_batch";
	public static final String PRACTICE_ARROW_ASSEMBLY = "practice/arrow_assembly";

	// ------------------------------------------------------------------
	// Co-operative project (design 6.1, one-time shared practice)
	// ------------------------------------------------------------------

	public static final String COOP_SOUL_DEVICE = "coop/soul_device";
}
