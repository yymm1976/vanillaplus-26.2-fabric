package com.vanillaplus.datagen;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.knowledge.KnowledgeGraph;
import com.vanillaplus.knowledge.KnowledgeCriteria;
import com.vanillaplus.knowledge.KnowledgeManager;
import com.vanillaplus.knowledge.KnowledgeNode;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricAdvancementProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.advancements.triggers.Criterion;
import net.minecraft.advancements.triggers.ImpossibleTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Emits the v0.12 advancement tree (design sections 2 and 3).
 *
 * <p>Every node is built from {@link KnowledgeGraph}, so the JSON the game
 * loads and the rules the engine applies can never disagree. Criteria are the
 * vanilla impossible trigger on purpose: completion is decided server-side by
 * {@link KnowledgeManager} and mirrored onto the advancement when it happens,
 * which is what carries the original toast, chat announcement and persistence
 * while still allowing multi-parent and 任选 requirements vanilla JSON cannot
 * express.
 *
 * <p>The six hidden pre-v0.12 markers are deliberately kept. They gate nothing
 * any more, but migration still has to read them to know which abilities an old
 * save really had (design section 7).
 */
public class VanillaPlusAdvancementProvider extends FabricAdvancementProvider {
	private static final Identifier TAB_BACKGROUND =
			Identifier.withDefaultNamespace("textures/gui/advancements/backgrounds/adventure.png");

	public VanillaPlusAdvancementProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
		super(output, registriesFuture);
	}

	@Override
	public void generateAdvancement(HolderLookup.Provider registries, Consumer<AdvancementHolder> consumer) {
		emitLegacyMarkers(consumer);

		Map<String, AdvancementHolder> built = new LinkedHashMap<>();
		for (KnowledgeNode node : KnowledgeGraph.all()) {
			Advancement.Builder builder = Advancement.Builder.advancement();
			if (node.parent() != null) {
				AdvancementHolder parent = built.get(node.parent());
				if (parent == null) {
					throw new IllegalStateException("knowledge node " + node.id()
							+ " is declared before its display parent " + node.parent());
				}
				builder.parent(parent);
			}
			boolean announce = node.showToast() && node.type() != AdvancementType.TASK;
			builder.display(node.icon(),
					Component.translatable(KnowledgeGraph.titleKey(node)),
					Component.translatable(KnowledgeGraph.descriptionKey(node)),
					node.isRoot() ? TAB_BACKGROUND : null,
					node.type(), node.showToast(), announce, false);
			builder.addCriterion(KnowledgeManager.CRITERION,
					new Criterion<>(CriteriaTriggers.IMPOSSIBLE, new ImpossibleTrigger.TriggerInstance()));
			List<List<String>> requirements = new ArrayList<>();
			for (KnowledgeCriteria.Step step : KnowledgeCriteria.steps(node)) {
				builder.addCriterion(step.name(),
						new Criterion<>(CriteriaTriggers.IMPOSSIBLE, new ImpossibleTrigger.TriggerInstance()));
				// Preserve the full-completion marker written by previous versions.
				requirements.add(List.of(KnowledgeManager.CRITERION, step.name()));
			}
			if (!requirements.isEmpty()) builder.requirements(new AdvancementRequirements(requirements));
			AdvancementHolder holder = builder.build(VanillaPlusMod.id(node.id()));
			built.put(node.id(), holder);
			consumer.accept(holder);
		}
	}

	/**
	 * Pre-v0.12 hidden unlock markers, kept as readable records only: nothing
	 * reads them as a gate any more, and migration uses them to decide which
	 * abilities an existing save already had.
	 */
	private static void emitLegacyMarkers(Consumer<AdvancementHolder> consumer) {
		consumer.accept(simple(VanillaPlusMod.id("unlock/elemental")));
		consumer.accept(simple(VanillaPlusMod.id("unlock/tactical")));
		consumer.accept(simple(VanillaPlusMod.id("unlock/ranged")));
		consumer.accept(simple(VanillaPlusMod.id("unlock/forbidden")));
		consumer.accept(simple(VanillaPlusMod.id("unlock/cauldron_archeology")));
		consumer.accept(simple(VanillaPlusMod.id("unlock/grindstone_archeology")));
		// The old reason-less conversion record: never read as a witness, only
		// kept so an old save is not silently rewritten.
		consumer.accept(simple(VanillaPlusMod.id("conversion/observed")));
	}

	private static AdvancementHolder simple(Identifier id) {
		return Advancement.Builder.advancement()
				.addCriterion("has_item", new Criterion<>(CriteriaTriggers.IMPOSSIBLE, new ImpossibleTrigger.TriggerInstance()))
				.build(id);
	}
}
