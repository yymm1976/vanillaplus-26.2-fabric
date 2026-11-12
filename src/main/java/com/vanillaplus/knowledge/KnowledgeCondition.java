package com.vanillaplus.knowledge;

import java.util.List;

/**
 * One testable requirement of a knowledge node or of a directly granted
 * permission.
 *
 * <p>Vanilla advancement requirements can only talk about criteria of the same
 * advancement, so a node that needs "either of two other nodes" or "the same
 * recorded trial event as another branch" cannot be written as JSON at all
 * (design section 2.1: "必要时扩展显示和关系数据，使多前置与跨分支关系真实成
 * 立"). The graph therefore owns its own condition language and the engine
 * decides completion; the advancement only mirrors the result so the vanilla
 * screen, toast and chat announcement keep working.
 */
public sealed interface KnowledgeCondition {
	/** A fact the server observed for this player. */
	record Event(String eventId) implements KnowledgeCondition {
	}

	/** At least {@code count} events whose id starts with {@code prefix}. */
	record EventCount(String prefix, int count) implements KnowledgeCondition {
	}

	/** Another knowledge node is complete. */
	record NodeDone(String nodeId) implements KnowledgeCondition {
	}

	/** At least {@code count} of the listed nodes are complete (任选条件). */
	record AnyNodesDone(List<String> nodeIds, int count) implements KnowledgeCondition {
	}

	/** A vanilla advancement is complete — used where the design keeps 原版进度. */
	record VanillaAdvancement(String path) implements KnowledgeCondition {
	}

	static KnowledgeCondition event(String eventId) {
		return new Event(eventId);
	}

	static KnowledgeCondition node(String nodeId) {
		return new NodeDone(nodeId);
	}

	static KnowledgeCondition anyOf(List<String> nodeIds, int count) {
		return new AnyNodesDone(List.copyOf(nodeIds), count);
	}

	static KnowledgeCondition vanilla(String advancementPath) {
		return new VanillaAdvancement(advancementPath);
	}
}
