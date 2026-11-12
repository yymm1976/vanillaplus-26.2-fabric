package com.vanillaplus.knowledge;

import java.util.ArrayList;
import java.util.List;

/** Shared mapping from knowledge conditions to vanilla's visible progress. */
public final class KnowledgeCriteria {
	private KnowledgeCriteria() {}

	public record Step(String name, List<KnowledgeCondition> alternatives) {}

	public static List<Step> steps(KnowledgeNode node) {
		List<Step> result = new ArrayList<>();
		for (int index = 0; index < node.requirements().size(); index++) {
			List<KnowledgeCondition> group = node.requirements().get(index);
			if (group.isEmpty()) continue;
			String name = "condition_" + (index + 1);
			// A counter contributes one step per required occurrence.
			if (group.size() == 1 && group.getFirst() instanceof KnowledgeCondition.EventCount count) {
				for (int amount = 1; amount <= count.count(); amount++) {
					result.add(new Step(name + "_" + amount,
							List.of(new KnowledgeCondition.EventCount(count.prefix(), amount))));
				}
			} else if (group.size() == 1 && group.getFirst() instanceof KnowledgeCondition.AnyNodesDone any) {
				for (int amount = 1; amount <= any.count(); amount++) {
					result.add(new Step(name + "_" + amount,
							List.of(new KnowledgeCondition.AnyNodesDone(any.nodeIds(), amount))));
				}
			} else {
				result.add(new Step(name, List.copyOf(group)));
			}
		}
		return List.copyOf(result);
	}
}
