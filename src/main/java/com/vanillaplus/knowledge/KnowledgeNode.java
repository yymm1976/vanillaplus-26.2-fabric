package com.vanillaplus.knowledge;

import net.minecraft.advancements.AdvancementType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * One node of the v0.12 development line (design section 3).
 *
 * <p>The record deliberately separates three things vanilla folds into one:
 *
 * <ul>
 *   <li>{@code parent} — the single edge the vanilla advancement tree can draw.
 *       It is presentation only and is never used as a requirement.</li>
 *   <li>{@code previewParents} — "相邻下一层": finishing <em>any</em> of these
 *       reveals this node's icon, title and clue (design 2.1.2).</li>
 *   <li>{@code requirements} — the real completion rules, an AND of OR groups,
 *       which may reference nodes of other branches, recorded events, vanilla
 *       advancements or already-held permissions.</li>
 * </ul>
 *
 * @param id             stable path, also the advancement path
 * @param parent         display-tree parent, {@code null} for the root
 * @param previewParents node ids that reveal this one when completed
 * @param icon           display icon
 * @param type           vanilla frame type (task / goal / challenge)
 * @param showToast      {@code false} where the design forbids a second notice
 *                       for the same event (design 3.1 环境留下的变化)
 * @param x              advancement screen x
 * @param y              advancement screen y
 * @param permissions    ability ids unlocked by completing this node
 * @param grants         one-time materials handed out on completion
 * @param requirements   AND of OR groups
 * @param doneHint       完成后悬停展示的操作、配方、消耗与限制
 */
public record KnowledgeNode(
		String id,
		String parent,
		List<String> previewParents,
		Item icon,
		AdvancementType type,
		boolean showToast,
		float x,
		float y,
		List<String> permissions,
		List<Grant> grants,
		List<List<KnowledgeCondition>> requirements) {

	/** A one-time material handout of design section 6.1. */
	public record Grant(Item item, int count) {
		public ItemStack create() {
			return new ItemStack(item, count);
		}
	}

	public boolean isRoot() {
		return parent == null;
	}

	/** Preview is granted as soon as any adjacent prerequisite is complete. */
	public boolean previewAfter(String completedNodeId) {
		return previewParents.contains(completedNodeId);
	}

	public static Grant grant(Item item, int count) {
		return new Grant(item, count);
	}
}
