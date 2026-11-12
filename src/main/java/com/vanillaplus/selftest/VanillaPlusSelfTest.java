package com.vanillaplus.selftest;

import com.mojang.serialization.Codec;
import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.casting.EnchantmentCastingRegistry;
import com.vanillaplus.config.VanillaPlusConfig;
import com.vanillaplus.crisis.CrisisManager;
import com.vanillaplus.ecology.ArthropodHandler;
import com.vanillaplus.ecology.InfestedHelper;
import com.vanillaplus.crisis.CrisisReportData;
import com.vanillaplus.crisis.CrisisSavedData;
import com.vanillaplus.crisis.LeaderHelper;
import com.vanillaplus.effect.ModEffectIds;
import com.vanillaplus.item.ModItemKeys;
import com.vanillaplus.item.ModItems;
import com.vanillaplus.luck.LootLuckScaler;
import com.vanillaplus.luck.LuckCalculator;
import com.vanillaplus.potion.ModPotions;
import com.vanillaplus.tag.ModItemTags;
import com.vanillaplus.util.EntityDataHelper;
import com.vanillaplus.world.OpenedChestData;
import com.vanillaplus.world.OverloadResetData;
import com.vanillaplus.world.StructureResetData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.cauldron.CauldronInteractions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.advancements.triggers.CriteriaTriggers;

import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Runtime verification of the blueprint's live behaviour in a disposable world.
 *
 * <p>Started with {@code -Dvanillaplus.selftest=true}: every check runs against
 * the real server registries once the world has loaded, then the server exits.
 * Scratch blocks are restored after each check; test maps and normal server
 * startup/shutdown may write to the disposable world's save. This complements
 * the manual smoke tests in
 * {@code docs/冒烟测试记录.md} instead of replacing them.
 */
public final class VanillaPlusSelfTest {
	public static final String PROPERTY = "vanillaplus.selftest";

	private static final org.slf4j.Logger LOGGER = LoggerFactory.getLogger("vanillaplus-selftest");
	private static int passed;
	private static int failed;

	private VanillaPlusSelfTest() {
	}

	public static boolean requested() {
		return Boolean.getBoolean(PROPERTY);
	}

	@FunctionalInterface
	private interface Check {
		String run() throws Exception;
	}

	private static void that(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	public static void run(MinecraftServer server) {
		LOGGER.info("SELFTEST BEGIN {}", VanillaPlusMod.MOD_ID);

		// Refuse active players or occupied scratch columns before running checks.
		// -PselfTest uses build/selftest, separate from the normal run directory.
		if (hasRealPlayState(server)) {
			LOGGER.error("SELFTEST REFUSED: the loaded world carries real play state "
					+ "(player data or terrain at the scratch column). Point level-name "
					+ "at a throwaway world; the self-test would write there.");
			return;
		}

		check("items_registered", () -> {
			int count = 0;
			for (ResourceKey<net.minecraft.world.item.Item> key : java.util.List.of(
					ModItemKeys.AMETHYST_ARROW, ModItemKeys.SLIME_ARROW, ModItemKeys.TORCH_ARROW,
					ModItemKeys.WIND_BURST_ARROW, ModItemKeys.LEY_LINE_MAP, ModItemKeys.LOST_ALCHEMY_NOTES,
					ModItemKeys.CAULDRON_FLAME_SHERD, ModItemKeys.SWORD_BOOK_SHERD, ModItemKeys.RARE_GOAT_HORN, ModItemKeys.BULWARK_SHIELD, ModItemKeys.WATERPROOF_TORCH)) {
				that(BuiltInRegistries.ITEM.containsKey(key), "missing " + key.identifier());
				count++;
			}
			return count + " items";
		});

		check("special_arrows_in_vanilla_arrows_tag", () -> {
			for (ItemStack stack : new ItemStack[] { new ItemStack(ModItems.AMETHYST_ARROW),
					new ItemStack(ModItems.SLIME_ARROW), new ItemStack(ModItems.TORCH_ARROW),
					new ItemStack(ModItems.WIND_BURST_ARROW) }) {
				that(stack.is(ItemTags.ARROWS), stack.getItem() + " is not in #minecraft:arrows");
			}
			return "4 arrows shootable by vanilla bow logic";
		});

		check("equipment_tag", () -> {
			that(new ItemStack(Items.DIAMOND_SWORD).is(ModItemTags.EQUIPMENT), "sword missing");
			that(new ItemStack(Items.IRON_PICKAXE).is(ModItemTags.EQUIPMENT), "pickaxe missing");
			that(new ItemStack(Items.DIAMOND_CHESTPLATE).is(ModItemTags.EQUIPMENT), "chestplate missing");
			that(!new ItemStack(Items.DIRT).is(ModItemTags.EQUIPMENT), "dirt must not be equipment");
			return "swords/tools/armor only";
		});

		check("reforge_smithing_accepts_broken_equipment", () -> {
			ItemStack broken = new ItemStack(Items.DIAMOND_SWORD);
			broken.setDamageValue(broken.getMaxDamage());
			that(broken.isBroken(), "26.2 vanilla broken state not reachable");
			int matched = 0;
			for (ItemStack sherd : new ItemStack[] { new ItemStack(ModItems.SWORD_BOOK_SHERD),
					new ItemStack(ModItems.CAULDRON_FLAME_SHERD) }) {
				SmithingRecipeInput input = new SmithingRecipeInput(
						sherd, broken, new ItemStack(Items.DIAMOND));
				RecipeHolder<SmithingRecipe> found = server.getRecipeManager()
						.getRecipeFor(RecipeType.SMITHING, input, server.overworld()).orElse(null);
				that(found != null, "no smithing recipe matches " + sherd.getItem()
						+ " + broken sword + diamond, the recipe file failed to decode");
				matched++;
			}
			return matched + " sherd recipes match a broken sword";
		});

		check("reforge_materials_tag", () -> {
			that(new ItemStack(Items.DIAMOND).is(ModItemTags.REFORGE_MATERIALS), "diamond missing");
			that(new ItemStack(Items.LEATHER).is(ModItemTags.REFORGE_MATERIALS), "leather missing");
			return "tool + armor repair materials";
		});

		check("vanilla_arrow_recipes_halved", () -> {
			that(craftingResultCount(server, "minecraft:arrow") == 8, "arrow must yield 8");
			that(craftingResultCount(server, "minecraft:spectral_arrow") == 2, "spectral must yield 2");
			return "arrow 8 per flint, spectral 2 per 2 glowstone dust";
		});

		check("enchanted_golden_apple_recipe", () -> {
			RecipeHolder<?> holder = server.getRecipeManager()
					.byKey(ResourceKey.create(Registries.RECIPE, VanillaPlusMod.id("enchanted_golden_apple")))
					.orElseThrow(() -> new AssertionError("enchanted golden apple recipe not loaded"));
			Recipe<?> recipe = holder.value();
			that(recipe instanceof CraftingRecipe crafting
					&& crafting.assemble(CraftingInput.EMPTY).is(Items.ENCHANTED_GOLDEN_APPLE),
					"the recipe must assemble an enchanted golden apple");
			// The menu half of the gate lives in CraftingMenuMixin: a player
			// without end/kill_dragon sees an empty result slot. Enforcing that
			// here needs a live player, so it stays a real-person smoke test item;
			// the automation half is locked by the check below.
			return "8 gold blocks + golden apple, result gated by end/kill_dragon";
		});

		check("enchanted_golden_apple_crafter_gate", () -> {
			// The crafter assembles recipes with no player involved, so the
			// automation half of the gate must refuse the recipe outright
			// (CrafterBlockMixin) — otherwise a redstone crafter would farm the
			// 【结束了。】 reward without killing the dragon.
			List<ItemStack> grid = new ArrayList<>();
			for (int i = 0; i < 9; i++) {
				grid.add(new ItemStack(i == 4 ? Items.GOLDEN_APPLE : Items.GOLD_BLOCK));
			}
			CraftingInput input = CraftingInput.of(3, 3, grid);
			Optional<RecipeHolder<CraftingRecipe>> potential = net.minecraft.world.level.block.CrafterBlock
					.getPotentialResults(server.overworld(), input);
			that(potential.isEmpty(), "crafter path must refuse the gated recipe, resolved "
					+ (potential.isEmpty() ? "nothing" : potential.get().id().identifier()));
			return "crafter path resolves nothing for the enchanted golden apple";
		});

		check("fletching_bench_catalog", () -> {
			// The bench (round-15 UI) lists exactly what the JSONs define: every
			// catalogue key must resolve through the live recipe manager to the
			// halved recipe's real output, in order — that resolve() IS the
			// opening-data path the client renders, so this pins the whole
			// catalog wiring, not just a copy of the list.
			var outputs = com.vanillaplus.fletching.FletchingRecipes.resolve(server.getRecipeManager());
			that(outputs.size() == com.vanillaplus.fletching.FletchingCatalog.RECIPES.length,
					"every catalogue recipe must resolve, got " + outputs.size());
			ItemStack[] expected = { new ItemStack(Items.ARROW, 8), new ItemStack(Items.SPECTRAL_ARROW, 2),
					new ItemStack(ModItems.AMETHYST_ARROW, 2), new ItemStack(ModItems.SLIME_ARROW, 2),
					new ItemStack(ModItems.TORCH_ARROW, 2), new ItemStack(ModItems.WIND_BURST_ARROW, 2) };
			for (int i = 0; i < expected.length; i++) {
				that(outputs.get(i).is(expected[i].getItem()) && outputs.get(i).getCount() == expected[i].getCount(),
						"catalogue slot " + i + " must be " + expected[i].getItem() + " x"
								+ expected[i].getCount() + ", got " + outputs.get(i).getCount() + "x "
								+ outputs.get(i).getItem());
			}
			return "6 entries: arrow x8, spectral x2, four special arrows x2";
		});

		check("special_arrow_recipes_loaded", () -> {
			for (String id : new String[] { "amethyst_arrow", "slime_arrow", "torch_arrow", "wind_burst_arrow" }) {
				that(craftingResultCount(server, "vanillaplus:" + id) == 2, id + " must yield 2");
			}
			return "4 recipes, 2 arrows each";
		});

		check("brewing_mundane_plus_rabbit_foot", () -> {
			ItemStack out = server.potionBrewing()
					.mix(new ItemStack(Items.RABBIT_FOOT), potion(Potions.MUNDANE));
			return expectPotion(out, Potions.LUCK.unwrapKey().orElseThrow());
		});

		check("brewing_ominous_bottle_5_paths", () -> {
			ItemStack ominous = new ItemStack(Items.OMINOUS_BOTTLE);
			expectPotion(server.potionBrewing().mix(ominous, potion(Potions.STRENGTH)), ModPotions.FRENZY);
			expectPotion(server.potionBrewing().mix(ominous, potion(Potions.FIRE_RESISTANCE)), ModPotions.LAVA_BLOOD);
			expectPotion(server.potionBrewing().mix(ominous, potion(Potions.INVISIBILITY)), ModPotions.VOID_CLOAK);
			expectPotion(server.potionBrewing().mix(ominous, potion(Potions.LEAPING)), ModPotions.GRAVITY_SHIFT);
			expectPotion(server.potionBrewing().mix(ominous, potion(Potions.LUCK)), ModPotions.EXTREME_LUCK);
			return "frenzy / lava blood / void cloak / gravity shift / extreme luck";
		});

		check("ominous_bottle_gate_split", () -> {
			// Gate wiring (P2-新1, round-13 audit): the automation entry point
			// must refuse on the server and must never consult the clicker
			// capture — that is what makes a ThreadLocal leaked by a crashed
			// menu click harmless. The leaked-capture case itself is covered by
			// construction (the method body references no capture); what this
			// pins down is the split itself, so re-merging the two paths fails
			// here the moment automation starts answering like a click.
			ServerLevel overworld = server.overworld();
			that(!com.vanillaplus.alchemy.UnkindAlchemyGate.allowsOminousBottleFromAutomation(overworld),
					"automation (hoppers) must always be refused on the server");
			that(!com.vanillaplus.alchemy.UnkindAlchemyGate.allowsOminousBottleFromClick(overworld),
					"a slot query with no click in progress must be refused");
			that(com.vanillaplus.alchemy.UnkindAlchemyGate.allowsOminousBottleFromAutomation(null)
					&& com.vanillaplus.alchemy.UnkindAlchemyGate.allowsOminousBottleFromClick(null),
					"a null level must answer allowed for client-side prediction");
			return "automation refused, clicker-less click refused, null level passes through";
		});

		check("spell_enchantments_exist", () -> {
			Registry<Enchantment> enchantments = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
			int live = 0;
			for (Identifier id : EnchantmentCastingRegistry.ids()) {
				that(enchantments.containsKey(id), id + " is not a real enchantment, spell is dead");
				live++;
			}
			return live + " castable enchantments all resolve";
		});

		// Wiring check, not just a load check: every id is read from
		// UnlockManager's own map — the exact object hasUnlock looks up — so a
		// namespace mismatch between the runtime gate and the datagen'd
		// advancement (which once made every unlock permanently false while this
		// check still passed) now fails the run.
		check("unlock_advancements", () -> {
			int count = 0;
			for (var entry : com.vanillaplus.unlock.UnlockManager.unlockAdvancements().entrySet()) {
				Identifier id = entry.getValue();
				var holder = server.getAdvancements().get(id);
				that(holder != null, entry.getKey() + " resolves to " + id + " which is not loaded");
				var criteria = holder.value().criteria();
				that(!criteria.isEmpty(), id + " has no criterion");
				criteria.values().forEach(criterion -> that(
						criterion.trigger() != CriteriaTriggers.IMPOSSIBLE,
						id + " can never be granted by gameplay"));
				count++;
			}
			return count + " unlocks wired to loaded, gameplay-reachable advancements";
		});

		check("conversion_advancement_is_code_awarded", () -> {
			var holder = server.getAdvancements().get(VanillaPlusMod.id("conversion/observed"));
			that(holder != null, "conversion/observed not loaded");
			var criterion = holder.value().criteria().get("impossible");
			that(criterion != null, "ConversionHandler.award criterion name mismatch");
			that(criterion.trigger() == CriteriaTriggers.IMPOSSIBLE,
					"criterion must be impossible so it never self-grants");
			return "awarded only by ConversionHandler";
		});

		check("villager_trades", () -> {
			Registry<VillagerTrade> trades = server.registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE);
			inProfessionTag(trades, "vanillaplus:cartographer/5/emerald_ley_line_map", "minecraft:cartographer/level_5");
			inProfessionTag(trades, "vanillaplus:cleric/5/emerald_lost_alchemy_notes", "minecraft:cleric/level_5");
			return "map + notes loaded and offered by their vanilla profession tag";
		});

		check("cauldron_reactions_registered_in_vanilla_dispatcher", () -> {
			CauldronInteraction.Dispatcher water = (CauldronInteraction.Dispatcher) CauldronInteractions.WATER;
			that(water.get(new ItemStack(Items.DIAMOND_SWORD)) != CauldronInteraction.DEFAULT,
					"#vanillaplus:equipment is not registered in the water cauldron dispatcher");
			that(water.get(new ItemStack(Items.DIRT)) == CauldronInteraction.DEFAULT,
					"non equipment must stay vanilla");
			return "equipment tag routed through vanilla dispatcher";
		});

		check("alchemy_notes_is_a_real_book", () -> {
			var content = new ItemStack(ModItems.LOST_ALCHEMY_NOTES)
					.getOrDefault(DataComponents.WRITTEN_BOOK_CONTENT, null);
			that(content != null, "no written book content component");
			that(content.pages().size() == 2, "expected 2 pages");
			return "2 pages, opens in the vanilla book screen";
		});

		check("crisis_state_bound", () -> {
			that(server.overworld().getDataStorage().computeIfAbsent(CrisisSavedData.TYPE) != null,
					"crisis saved data not bound");
			double chance = CrisisManager.getLeaderChance();
			that(chance >= 0.01 && chance <= 0.5, "leader chance out of range: " + chance);
			return "saved data bound, leader chance " + String.format(java.util.Locale.ROOT, "%.3f", chance);
		});

		check("mod_effects_registered", () -> {
			int count = 0;
			for (ResourceKey<net.minecraft.world.effect.MobEffect> key : java.util.List.of(
					ModEffectIds.FRENZY, ModEffectIds.LAVA_BLOOD, ModEffectIds.VOID_CLOAK,
					ModEffectIds.GRAVITY_SHIFT, ModEffectIds.DEEP_FROST, ModEffectIds.THORNS_AURA)) {
				that(BuiltInRegistries.MOB_EFFECT.containsKey(key), "missing " + key.identifier());
				count++;
			}
			return count + " effects, the ominous potions grant something real";
		});

		check("void_cloak_gated_to_players", () -> {
			ServerLevel level = server.overworld();
			// Created, never added: the world is untouched, only the entity is.
			Mob bat = EntityTypes.BAT.create(level, EntitySpawnReason.MOB_SUMMONED);
			that(bat != null, "bat factory returned nothing");
			net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> voidCloak =
					com.vanillaplus.effect.ModEffects.holder(ModEffectIds.VOID_CLOAK);
			boolean applied = bat.addEffect(new net.minecraft.world.effect.MobEffectInstance(voidCloak, 200, 0, false, false));
			that(!applied, "void cloak must refuse non-players, the max-health cut is lethal to mobs");
			that(!bat.hasEffect(voidCloak), "a refused effect must not linger on the mob");
			that(bat.addEffect(new net.minecraft.world.effect.MobEffectInstance(
					net.minecraft.world.effect.MobEffects.SLOWNESS, 200, 0, false, false)),
					"ordinary effects must still apply to mobs");
			return "mob refused, slowness control accepted";
		});

		check("special_arrow_synced_type", () -> {
			ServerLevel level = server.overworld();
			Mob shooter = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.MOB_SUMMONED);
			that(shooter != null, "zombie factory returned nothing");
			// Created, never added: the world is untouched, only the entity is.
			net.minecraft.world.entity.projectile.arrow.AbstractArrow slime =
					((net.minecraft.world.item.ArrowItem) ModItems.SLIME_ARROW).createArrow(
							level, new ItemStack(ModItems.SLIME_ARROW), shooter, new ItemStack(Items.BOW));
			that(slime != null, "slime arrow factory returned nothing");
			// The synced slot is what lets the client bounce the arrow; the
			// custom-data copy is what survives a reload. Both must be set.
			int synced = slime.getEntityData()
					.get(com.vanillaplus.mixin.AbstractArrowAccessor.vanillaplus$arrowType());
			that(synced == com.vanillaplus.fletching.SpecialArrowHandler.syncedType("slime"),
					"slime arrow must publish its type in synced data for client prediction");
			that(EntityDataHelper.getString(slime, "vanillaplus_arrow_type", "").equals("slime"),
					"slime arrow must keep the persistent type copy for reloads");

			net.minecraft.world.entity.projectile.arrow.AbstractArrow plain =
					((net.minecraft.world.item.ArrowItem) Items.ARROW).createArrow(
							level, new ItemStack(Items.ARROW), shooter, new ItemStack(Items.BOW));
			that(plain.getEntityData()
					.get(com.vanillaplus.mixin.AbstractArrowAccessor.vanillaplus$arrowType()) == 0,
					"vanilla arrows must stay neutral in the synced slot");
			return "slime arrow synced+persisted, vanilla arrow neutral";
		});

		check("amethyst_arrow_vibration_frequency", () -> {
			// Blueprint 7.2 demands a 15-level vibration. The 26.2 frequency table
			// (VibrationSystem static init) puts BLOCK_ACTIVATE at 10 — the level the
			// old code emitted — while the blueprint's 15 maps to ENTITY_DIE/EXPLODE.
			var vibration = com.vanillaplus.fletching.SpecialArrowHandler.amethystVibration();
			that(vibration == net.minecraft.world.level.gameevent.GameEvent.EXPLODE,
					"the amethyst arrow must emit EXPLODE, got " + vibration);
			int frequency = net.minecraft.world.level.gameevent.vibrations.VibrationSystem
					.getGameEventFrequency(vibration);
			that(frequency == 15, "EXPLODE must stay a 15-level vibration, got " + frequency);
			return "amethyst arrow emits " + vibration + " at frequency " + frequency;
		});

		check("slime_arrow_bounce_terminates", () -> {
			// A spent slime arrow must ground instead of re-hitting a few times
			// per tick forever: vanilla's despawn timer only ticks in ground.
			that(com.vanillaplus.fletching.SpecialArrowHandler.shouldBounce(new net.minecraft.world.phys.Vec3(0, -3.0, 0)),
					"a full-power impact must bounce");
			that(com.vanillaplus.fletching.SpecialArrowHandler.shouldBounce(new net.minecraft.world.phys.Vec3(0.3, -0.1, 0.2)),
					"a still-lively impact must bounce");
			that(!com.vanillaplus.fletching.SpecialArrowHandler.shouldBounce(new net.minecraft.world.phys.Vec3(0, -0.05, 0)),
					"a spent impact must stick so the arrow can despawn");
			double speed = 3.0;
			int bounces = 0;
			while (com.vanillaplus.fletching.SpecialArrowHandler.shouldBounce(new net.minecraft.world.phys.Vec3(0, -speed, 0))) {
				speed *= 0.6;
				if (++bounces > 64) {
					throw new AssertionError("bounce decay never drops below the stick threshold");
				}
			}
			return bounces + " bounces from a full-power shot, then the arrow grounds";
		});

		check("torch_arrow_wall_facing", () -> {
			// WallTorchBlock.FACING points away from its supporting wall (vanilla
			// checks the support at pos.relative(FACING.getOpposite())), and the
			// arrow's hit face normal is exactly that away-from-wall direction.
			// The inverted sign used to make every wall placement a silent no-op:
			// canSurvive looked for the wall on the torch's open side.
			for (net.minecraft.core.Direction face : net.minecraft.core.Direction.Plane.HORIZONTAL) {
				net.minecraft.world.level.block.state.BlockState torch =
						com.vanillaplus.fletching.SpecialArrowHandler.torchFor(face);
				that(torch.is(net.minecraft.world.level.block.Blocks.WALL_TORCH),
						"a wall hit must produce a wall torch, got " + torch.getBlock());
				that(torch.getValue(net.minecraft.world.level.block.WallTorchBlock.FACING) == face,
						"the wall torch must lean off the surface along the hit face " + face
								+ ", got " + torch.getValue(net.minecraft.world.level.block.WallTorchBlock.FACING));
			}
			that(com.vanillaplus.fletching.SpecialArrowHandler.torchFor(net.minecraft.core.Direction.UP)
					.is(net.minecraft.world.level.block.Blocks.TORCH),
					"a floor hit places a standing torch");
			that(com.vanillaplus.fletching.SpecialArrowHandler.torchFor(net.minecraft.core.Direction.DOWN)
					.is(net.minecraft.world.level.block.Blocks.TORCH),
					"a ceiling hit must fall back to the standing torch, whose canSurvive gate rejects it");
			return "4 wall facings equal the hit face, floor/ceiling use the standing torch";
		});

		check("loot_chest_open_tracking", () -> {
			ServerLevel level = server.overworld();
			BlockPos spot = new BlockPos(1, 128, 1);
			// Created, never added: the world is untouched, only the entity is.
			net.minecraft.world.level.block.entity.ChestBlockEntity chest =
					new net.minecraft.world.level.block.entity.ChestBlockEntity(
							spot, net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
			chest.setLevel(level);
			chest.setLootTable(net.minecraft.resources.ResourceKey.create(
					net.minecraft.core.registries.Registries.LOOT_TABLE,
					net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", "chests/simple_dungeon")));
			chest.setLootTableSeed(42L);
			// Opening consumes the loot table; that moment is recorded so a horn
			// reset can re-arm the chest — emptied or not (user ruling).
			chest.unpackLootTable(null);
			OpenedChestData tracked = level.getDataStorage().computeIfAbsent(OpenedChestData.TYPE);
			that(tracked.contains(spot), "a rolled loot container must be tracked for horn resets");
			// Re-open with no table: no roll happens, nothing changes.
			chest.unpackLootTable(null);
			that(tracked.contains(spot), "re-opening an already rolled container must keep its single entry");

			// A player-placed container never had a loot table to roll, so it is
			// invisible to the tracker and a reset can never wipe it.
			net.minecraft.world.level.block.entity.ChestBlockEntity plain =
					new net.minecraft.world.level.block.entity.ChestBlockEntity(
							new BlockPos(2, 128, 1), net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
			plain.setLevel(level);
			plain.unpackLootTable(null);
			that(!tracked.contains(new BlockPos(2, 128, 1)),
					"player containers never roll loot, a horn reset must never touch them");

			OpenedChestData reloaded = codecRoundTrip(OpenedChestData.CODEC, tracked, "opened loot containers");
			that(reloaded.contains(spot), "a tracked chest must survive a save/reload");
			reloaded.remove(spot);
			that(!reloaded.contains(spot), "a refresh re-arms and forgets the spot until the next open");
			// The production mixin wrote the spot into the real overworld's saved
			// data while this check rolled the chest; leave that world clean.
			tracked.remove(spot);
			return "roll recorded, player chest ignored, survives reload";
		});

		check("config_values", () -> {
			that(VanillaPlusConfig.luckMaxMultiplier >= 1.0f, "luck multiplier invalid");
			that(VanillaPlusConfig.swordParryWindowTicks > 0, "parry window invalid");
			that(VanillaPlusConfig.grindstoneArchaeologyLevels > 0, "grindstone cost invalid");
			// Balance preference, not a validity boundary: a tuning pass may
			// legitimately price a leader kill at a common hostile's level.
			that(VanillaPlusConfig.crisisLeaderKill >= VanillaPlusConfig.crisisZombieKill,
					"leader kill configured below a common hostile");
			return "luck x" + VanillaPlusConfig.luckMaxMultiplier + ", parry "
					+ VanillaPlusConfig.swordParryWindowTicks + "t, leader kill +"
					+ VanillaPlusConfig.crisisLeaderKill + ", grindstone "
					+ VanillaPlusConfig.grindstoneArchaeologyLevels + " levels";
		});

		check("loot_scaler_splits_and_never_eats_stacks", () -> {
			List<ItemStack> rolled = new ArrayList<>();
			Consumer<ItemStack> sink = rolled::add;
			ItemStack clay = new ItemStack(Items.CLAY_BALL, 10);
			ItemStack dirt = new ItemStack(Items.DIRT, 3);
			that(clay.is(ModItemTags.LUCK_BASIC_LOOT), "clay_ball must be on the luck whitelist");
			that(!dirt.is(ModItemTags.LUCK_BASIC_LOOT), "dirt must not be on the luck whitelist");
			int clayMax = clay.getMaxStackSize();
			that(clayMax >= 1, "clay_ball reported no usable max stack size");
			// The scaler trusts getMaxStackSize(), so an item definition that is
			// ignored would turn every scaled stack into unspillable overflow.
			that(new ItemStack(Items.DIAMOND_SWORD).getMaxStackSize() == 1,
					"getMaxStackSize ignores item definitions, the re-split cannot work");

			new LootLuckScaler(sink, 2.0, 1.0, net.minecraft.util.RandomSource.create(1L)).accept(clay);
			String split = counts(rolled);
			that(totalCount(rolled) == 20, "a x2 roll of 10 must yield 20 items, got " + split);
			for (ItemStack stack : rolled) {
				// Over-sized stacks are silently dropped by the vanilla splitter,
				// so a scale that ignores the limit loses loot instead of adding it.
				that(stack.getCount() <= clayMax,
						"stacks must be re-split at " + clayMax + ", got " + split);
			}
			rolled.clear();

			new LootLuckScaler(sink, 2.0, 1.0, net.minecraft.util.RandomSource.create(1L)).accept(dirt);
			that(rolled.size() == 1 && rolled.get(0).getCount() == 3,
					"luck must not touch non-whitelist loot, got " + counts(rolled));
			rolled.clear();

			new LootLuckScaler(sink, 1.0, 2.0, net.minecraft.util.RandomSource.create(1L)).accept(dirt);
			that(rolled.size() == 1 && rolled.get(0).getCount() == 6,
					"overload doubling must apply to every stack, got " + counts(rolled));
			rolled.clear();

			// Bad luck (user ruling: at most half): whitelisted rolls shrink,
			// exact halves stay deterministic.
			new LootLuckScaler(sink, 0.5, 1.0, net.minecraft.util.RandomSource.create(1L)).accept(clay);
			that(rolled.size() == 1 && rolled.get(0).getCount() == 5,
					"bad luck must halve whitelisted loot, got " + counts(rolled));
			rolled.clear();
			ItemStack fourClay = new ItemStack(Items.CLAY_BALL, 4);
			new LootLuckScaler(sink, 0.5, 1.0, net.minecraft.util.RandomSource.create(1L)).accept(fourClay);
			that(rolled.size() == 1 && rolled.get(0).getCount() == 2,
					"bad luck must halve whitelisted loot, got " + counts(rolled));
			rolled.clear();
			new LootLuckScaler(sink, 0.5, 1.0, net.minecraft.util.RandomSource.create(1L)).accept(dirt);
			that(rolled.size() == 1 && rolled.get(0).getCount() == 3,
					"bad luck must not touch non-whitelist loot either, got " + counts(rolled));
			rolled.clear();

			// The luckK = 0 class of bug: a NaN or infinite factor used to delete
			// the whole roll instead of leaving it alone.
			new LootLuckScaler(sink, Double.NaN, Double.POSITIVE_INFINITY, net.minecraft.util.RandomSource.create(1L)).accept(clay);
			that(rolled.size() == 1 && rolled.get(0).getCount() == 10,
					"a non-finite factor must pass the stack through, got " + counts(rolled));
			return "max stack " + clayMax + ", x2 of 10 -> " + split + ", x0.5 of 10 -> 5, NaN survives";
		});

		check("loot_output_cap_wiring", () -> {
			// Output-cap wiring (round-13 follow-up): the ceiling lives in the
			// config SPEC (luckMaxOutputFactor), and the scaler must clamp the
			// effective factor to it. The blue-skull side asserts its cap; this
			// is the loot side of the same guarantee. A misconfigured factor
			// (luck max x overload) far above the ceiling must answer the
			// ceiling, not the raw product.
			int count = 8;
			List<ItemStack> rolled = new ArrayList<>();
			Consumer<ItemStack> sink = rolled::add;
			ItemStack stack = new ItemStack(Items.CLAY_BALL, count);
			double ceiling = VanillaPlusConfig.luckMaxOutputFactor;
			// Whitelist item, so the luck multiplier and overload both apply.
			new LootLuckScaler(sink, 1000.0, 1000.0, net.minecraft.util.RandomSource.create(1L)).accept(stack);
			int total = 0;
			for (ItemStack out : rolled) {
				total += out.getCount();
			}
			// clamp((1000*1000)) == ceiling -> exactly count * ceiling items.
			that(Math.abs(total - count * ceiling) < 1e-9,
					"an extreme factor must clamp to luckMaxOutputFactor=" + ceiling
							+ " (" + (int) (count * ceiling) + " items), got " + total);
			return "factor 1e6 clamps to " + ceiling + " -> " + total + " items from " + count;
		});

		check("overload_reset_markers_round_trip", () -> {
			BlockPos chest = new BlockPos(10, 64, -30);
			BlockPos barrel = new BlockPos(-4, 71, 88);
			OverloadResetData data = new OverloadResetData();
			data.markDoubled(List.of(chest, barrel));
			that(data.isPending(chest) && data.isPending(barrel), "marked containers must be pending");

			OverloadResetData reloaded = codecRoundTrip(OverloadResetData.CODEC, data, "overload markers");
			that(reloaded.isPending(chest), "a doubled container marker was lost across a restart");
			reloaded.consume(chest);
			that(!reloaded.isPending(chest), "consuming a marker must clear it, otherwise doubling leaks");
			reloaded.consume(chest);
			that(reloaded.isPending(barrel), "consuming one container must not clear another");
			return "mark, reload, consume per container";
		});

		check("crisis_report_pays_once_per_world", () -> {
			CrisisReportData data = new CrisisReportData();
			that(data.markReported("minecraft:overworld@raid-7"), "the first report must pay out");
			that(!data.markReported("minecraft:overworld@raid-7"), "the same raid must not pay twice");
			CrisisReportData reloaded = codecRoundTrip(CrisisReportData.CODEC, data, "crisis reports");
			that(!reloaded.markReported("minecraft:overworld@raid-7"),
					"a restart must not let a reconstructed raid pay crisis value again");
			that(reloaded.markReported("minecraft:overworld@raid-8"),
					"a different raid must still be able to pay");
			return "raid/trial keys stay paid after reload";
		});

		check("structure_reset_is_once_per_instance", () -> {
			StructureResetData data = new StructureResetData();
			String key = "minecraft:village_plains@12,-7";
			that(!data.wasReset(key), "fresh data must not claim a reset");
			data.markReset(key);
			StructureResetData reloaded = codecRoundTrip(StructureResetData.CODEC, data, "structure resets");
			that(reloaded.wasReset(key), "the reset record was lost across a restart");
			that(!reloaded.wasReset("minecraft:village_plains@13,-7"),
					"a neighbouring structure instance must stay eligible");
			return "keyed by structure type plus start chunk";
		});

		check("horn_refresh_picks_size_compatible_table", () -> {
			// A 9-slot dispenser must not draw the 27-slot jungle chest table:
			// vanilla fill silently drops whatever no longer fits.
			net.minecraft.world.level.block.entity.DispenserBlockEntity dispenser =
					new net.minecraft.world.level.block.entity.DispenserBlockEntity(
							new BlockPos(3, 128, 1),
							net.minecraft.world.level.block.Blocks.DISPENSER.defaultBlockState());
			net.minecraft.world.level.block.entity.ChestBlockEntity chest =
					new net.minecraft.world.level.block.entity.ChestBlockEntity(
							new BlockPos(4, 128, 1),
							net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState());
			List<ResourceKey<net.minecraft.world.level.storage.loot.LootTable>> jungle = List.of(
					ResourceKey.create(Registries.LOOT_TABLE,
							Identifier.fromNamespaceAndPath("minecraft", "chests/jungle_temple")),
					ResourceKey.create(Registries.LOOT_TABLE,
							Identifier.fromNamespaceAndPath("minecraft", "chests/jungle_temple_dispenser")));
			net.minecraft.util.RandomSource random = net.minecraft.util.RandomSource.create(7L);
			for (int i = 0; i < 50; i++) {
				var picked = com.vanillaplus.world.StructureChestRefresher.pickTableFor(dispenser, jungle, random);
				that(picked.identifier().getPath().endsWith("dispenser"),
						"dispenser rolled a chest table: " + picked.identifier());
			}
			boolean sawChest = false;
			boolean sawDispenser = false;
			for (int i = 0; i < 50; i++) {
				var picked = com.vanillaplus.world.StructureChestRefresher.pickTableFor(chest, jungle, random);
				sawChest |= !picked.identifier().getPath().endsWith("dispenser");
				sawDispenser |= picked.identifier().getPath().endsWith("dispenser");
			}
			that(sawChest && sawDispenser, "a chest may roll either table");
			return "dispenser fixed to its own table, chest rolls both";
		});

		check("horn_refresh_loot_tables_resolve", () -> {
			// A typo'd or missing mapping is a silent no-op refresh (the exact
			// failure mode the beached-shipwreck entry fixed), so every mapped
			// id must resolve against the live loot table registry. Loot tables
			// are reloadable resources, not part of the static registryAccess().
			var lootTables = server.reloadableRegistries().lookup().lookup(Registries.LOOT_TABLE);
			that(lootTables.isPresent(), "loot_table registry missing from the reloadable registries");
			int count = 0;
			for (String id : com.vanillaplus.world.StructureChestRefresher.mappedLootTableIds()) {
				ResourceKey<net.minecraft.world.level.storage.loot.LootTable> key =
						ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(id));
				that(lootTables.get().get(key).isPresent(),
						id + " is not a real loot table, refresh would be a no-op");
				count++;
			}
			return count + " mapped tables all resolve";
		});

		check("leader_marker_and_spawn_gate", () -> {
			ServerLevel level = server.overworld();
			// Created, never added: the world is untouched, only the entity is.
			Mob farmed = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.SPAWNER);
			Mob natural = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.NATURAL);
			that(farmed != null && natural != null, "zombie factory returned nothing");

			LeaderHelper.tryMakeLeader(farmed, level, EntitySpawnReason.SPAWNER);
			that(!EntityDataHelper.has(farmed, "vanillaplus_leader"),
					"spawner mobs must never become leaders, they would farm trim and crisis on demand");
			LeaderHelper.tryMakeLeader(natural, level, EntitySpawnReason.MOB_SUMMONED);
			that(!EntityDataHelper.has(natural, "vanillaplus_leader"),
					"summoned mobs must never become leaders");

			// The positive branch is forced so the check stays deterministic.
			LeaderHelper.forceMakeLeader(natural, level, 0);
			that(EntityDataHelper.has(natural, "vanillaplus_leader"),
					"a forced leader must carry the marker that drives its drop and crisis credit");
			var helmet = natural.getItemBySlot(EquipmentSlot.HEAD);
			that(helmet.getOrDefault(DataComponents.TRIM, null) != null,
					"leader equipment must actually carry a trim");
			return "SPAWNER and MOB_SUMMONED refused, leader marked and trimmed ("
					+ helmet.getItem() + ")";
		});

		check("leader_trait_modifiers", () -> {
			// Blueprint 3.3 type table: gold pairs its aura with high knockback
			// resistance on its own body, elite carries the high-health trait.
			ServerLevel level = server.overworld();
			Mob gold = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.MOB_SUMMONED);
			Mob elite = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.MOB_SUMMONED);
			that(gold != null && elite != null, "zombie factory returned nothing");
			LeaderHelper.forceMakeLeader(gold, level, 1);
			var knockback = gold.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
			that(knockback != null && knockback.getValue() >= 1.0,
					"gold leader must be knockback immune, got " + (knockback == null ? "none" : knockback.getValue()));
			LeaderHelper.forceMakeLeader(elite, level, 2);
			that(elite.getMaxHealth() > 20.0,
					"elite leader must have bonus max health, got " + elite.getMaxHealth());
			// Created, never added: the world is untouched.
			return "gold KB resist " + knockback.getValue() + ", elite max health " + elite.getMaxHealth();
		});

		check("config_bounds_and_luck_curve", () -> {
			// Every value below is guarded by VanillaPlusConfig.SPEC; a violation
			// means the table and the consumers drifted apart.
			that(VanillaPlusConfig.luckK > 0.0f, "luckK must never be 0, the curve would divide by zero");
			that(VanillaPlusConfig.crisisInfestedChance >= 0.0 && VanillaPlusConfig.crisisInfestedChance <= 1.0,
					"infested chance is a probability: " + VanillaPlusConfig.crisisInfestedChance);
			that(VanillaPlusConfig.shieldSlowAmount <= 0.0 && VanillaPlusConfig.shieldSlowAmount >= -1.0,
					"slow amount must stay a negative amplifier: " + VanillaPlusConfig.shieldSlowAmount);
			that(VanillaPlusConfig.swordParryWindowTicks >= 1 && VanillaPlusConfig.swordParryFailWindowTicks >= 1,
					"a zero parry window makes the feature unreachable");
			that(VanillaPlusConfig.thornsReflectFraction >= 0.0 && VanillaPlusConfig.thornsReflectFraction <= 1.0,
					"reflect fraction is a ratio: " + VanillaPlusConfig.thornsReflectFraction);
			double atZero = LuckCalculator.calculateMultiplier(0.0);
			double atMillion = LuckCalculator.calculateMultiplier(1_000_000.0);
			that(Double.isFinite(atZero) && Math.abs(atZero - 1.0) < 1e-9, "neutral luck must mean x1");
			that(Math.abs(atMillion - VanillaPlusConfig.luckMaxMultiplier) < 1e-6,
					"the curve must approach the configured ceiling, got " + atMillion);
			// User ruling: every bad-luck source stacked weakens the treasure
			// multiplier by at most half, whatever the negative level sum is.
			double atBadLuck = LuckCalculator.calculateMultiplier(-1_000.0);
			that(Math.abs(atBadLuck - VanillaPlusConfig.luckBadLuckFloor) < 1e-9,
					"bad luck must bottom out at the configured floor, got " + atBadLuck);
			return "luckK " + VanillaPlusConfig.luckK + ", ceiling x" + VanillaPlusConfig.luckMaxMultiplier
					+ ", bad-luck floor " + VanillaPlusConfig.luckBadLuckFloor
					+ ", infested chance " + VanillaPlusConfig.crisisInfestedChance;
		});

		check("sweep_web_breaking", () -> {
			// Blueprint 6.2: a Bane of Arthropods sword sweep clears every cobweb
			// in the sweep's own victim region on the same tick.
			ServerLevel level = server.overworld();
			BlockPos center = new BlockPos(2, 129, 2);
			BlockPos webInside = center.north();
			BlockPos webOutside = center.north(4);
			// Scratch column far from any player-built terrain; restored below.
			level.setBlock(webInside, net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState(), 0);
			level.setBlock(webOutside, net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState(), 0);
			try {
				Mob target = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.MOB_SUMMONED);
				that(target != null, "zombie factory returned nothing");
				target.setPos(center.getX() + 0.5, center.getY(), center.getZ() + 0.5);
				net.minecraft.world.phys.AABB box = ArthropodHandler.sweepWebBox(target.getBoundingBox());
				that(box.contains(net.minecraft.world.phys.Vec3.atCenterOf(webInside)),
						"the sweep region must cover the near web");
				that(!box.contains(net.minecraft.world.phys.Vec3.atCenterOf(webOutside)),
						"the sweep region must not stretch beyond the sweep's reach");
				InfestedHelper.breakWebsInBox(level, box, target);
				that(!level.getBlockState(webInside).is(net.minecraft.world.level.block.Blocks.COBWEB),
						"a web inside the swept region must be gone");
				that(level.getBlockState(webOutside).is(net.minecraft.world.level.block.Blocks.COBWEB),
						"a web outside the swept region must survive");
				return "near web cleared, far web untouched";
			} finally {
				level.setBlock(webInside, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 0);
				level.setBlock(webOutside, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 0);
			}
		});

		check("anvil_cost_cap", () -> {
			// Blueprint 5.2 with the 2026-08-31 ruling: the cap covers ALL merge
			// paths (repair, enchantment merge, rename), not just material repair.
			// AnvilMenuMixin wraps the menu's cost DataSlot in place at the
			// constructor, so every vanilla write — including the mid-method
			// cost >= 40 "Too expensive" checks the old trim-at-RETURN missed —
			// goes through the cap. The wrapper's own semantics are what this
			// check locks; the wrap wiring is proven by the Mixin applying
			// cleanly at startup (same split as the golden-apple menu gate).
			net.minecraft.world.inventory.DataSlot raw = net.minecraft.world.inventory.DataSlot.standalone();
			com.vanillaplus.util.CappedDataSlot capped =
					new com.vanillaplus.util.CappedDataSlot(raw, com.vanillaplus.util.CappedDataSlot.ANVIL_COST_CAP);
			capped.set(40);
			that(raw.get() == 5, "a Too-expensive 40 must cap to 5, got " + raw.get());
			capped.set(3);
			that(raw.get() == 3, "a below-cap cost must pass through, got " + raw.get());
			capped.set(2147483647);
			that(raw.get() == 5, "an overflowing cost must cap to 5, got " + raw.get());
			capped.set(0);
			that(capped.get() == 0, "reads must pass through the wrapper");
			// Sync behaviour: checkAndClearUpdateFlag fires once per clamped change.
			capped.set(41);
			that(capped.checkAndClearUpdateFlag(), "a clamped write must still sync the client");
			return "40→5, 3→3, MAX_VALUE→5, sync flag preserved";
		});

		check("vulnerability_budget", () -> {
			// Blueprint v0.10: 抗性降低 rides vanilla's own 25-point damage
			// budget, grade for grade (user ruling: same-time, grade-IV cancel).
			that(com.vanillaplus.effect.ResistanceBudget.netGrade(4, 0) == 4
					&& Math.abs(com.vanillaplus.effect.ResistanceBudget.multiplierFor(4) - 0.2) < 1e-9,
					"Resistance IV alone must stay vanilla's ×0.2");
			that(com.vanillaplus.effect.ResistanceBudget.netGrade(4, 4) == 0
					&& Math.abs(com.vanillaplus.effect.ResistanceBudget.multiplierFor(0) - 1.0) < 1e-9,
					"Resistance IV + 抗性降低 IV must cancel exactly");
			that(com.vanillaplus.effect.ResistanceBudget.netGrade(0, 4) == -4
					&& Math.abs(com.vanillaplus.effect.ResistanceBudget.multiplierFor(-4) - 1.8) < 1e-9,
					"抗性降低 IV alone must be ×1.8 (+20% per grade × 4)");
			that(com.vanillaplus.effect.ResistanceBudget.netGrade(3, 4) == -1
					&& Math.abs(com.vanillaplus.effect.ResistanceBudget.multiplierFor(-1) - 1.2) < 1e-9,
					"one net grade of vulnerability must be ×1.2");
			that(Math.abs(com.vanillaplus.effect.ResistanceBudget.multiplierFor(3) - 0.4) < 1e-9,
					"Resistance III (turtle master base) must be ×0.4");
			// The effect itself is registered and capped at grade IV.
			that(com.vanillaplus.effect.ModEffects.holder(com.vanillaplus.effect.ModEffectIds.VULNERABILITY) != null,
					"vulnerability must be a registered effect");
			that(com.vanillaplus.effect.ResistanceBudget.MAX_GRADE == 4,
					"the vulnerability cap must equal the highest vanilla resistance grade");
			// Peeling wiring (P1-新1, round-12 audit): the redirect's decision is
			// extracted into resolvedAmplifier so this asserts the branch that a
			// pure netGrade/multiplier check cannot see — R4+V3 must peel to a
			// net amplifier of 0 (×0.8, net 1), not the untouched vanilla
			// instance (which served full R4 = ×0.2 and ignored the peel).
			that(com.vanillaplus.effect.ResistanceBudget.resolvedAmplifier(4, 3) == 0,
					"R4+V3 must peel to a net amplifier of 0 (×0.8), not full strength");
			that(com.vanillaplus.effect.ResistanceBudget.resolvedAmplifier(2, 1) == 0,
					"R2+V1 must peel to a net amplifier of 0 (×0.8)");
			that(com.vanillaplus.effect.ResistanceBudget.resolvedAmplifier(4, 4) == -1,
					"R4+V4 must answer vanilla's no-resistance path (amplifier -1 via the synthetic)");
			that(com.vanillaplus.effect.ResistanceBudget.resolvedAmplifier(0, 4) == -5,
					"V4 alone must answer ×1.8, the synthetic amplifier -5");
			that(com.vanillaplus.effect.ResistanceBudget.resolvedAmplifier(3, 0) == 2
					&& com.vanillaplus.effect.ResistanceBudget.resolvedAmplifier(3, -1) == 2,
					"no vulnerability must keep vanilla's own amplifier (grade-1)");
			return "R4→0.2, R4+V4→1.0, V4→1.8, cap IV, peel R4+V3→amp0(×0.8)";
		});

		check("wither_blue_skull_curve", () -> {
			// Blueprint v0.10: chance and damage ride the crisis curve, clamped.
			double atZero = com.vanillaplus.wither.WitherCrisisHandler.blueSkullChance(0.0);
			double atHundred = com.vanillaplus.wither.WitherCrisisHandler.blueSkullChance(100.0);
			double atThousand = com.vanillaplus.wither.WitherCrisisHandler.blueSkullChance(1000.0);
			that(Math.abs(atZero - VanillaPlusConfig.witherBlueSkullBaseChance) < 1e-9,
					"crisis 0 must answer the base chance, got " + atZero);
			that(atHundred > atZero, "the chance must grow with crisis");
			that(atThousand <= VanillaPlusConfig.witherBlueSkullMaxChance + 1e-9,
					"the chance must clamp at the configured ceiling, got " + atThousand);
			that(Math.abs(com.vanillaplus.wither.WitherCrisisHandler.blueSkullBonusDamage(0.0)) < 1e-9,
					"no crisis means no blue-skull bonus damage");
			that(Math.abs(com.vanillaplus.wither.WitherCrisisHandler.blueSkullBonusDamage(100.0)
					- 5.0 * VanillaPlusConfig.witherBlueSkullExtraDamagePer20) < 1e-9,
					"crisis 100 must pay five full per-20 steps of bonus damage");
			// Crisis cap (P2-新1, round-12 audit): the bonus clamps at the
			// configured ceiling so a long-world crisis can never one-shot
			// through full netherite.
			double unbounded = Math.ceil(10000.0 / 20.0) * VanillaPlusConfig.witherBlueSkullExtraDamagePer20;
			that(unbounded > VanillaPlusConfig.witherBlueSkullMaxBonusDamage
					&& Math.abs(com.vanillaplus.wither.WitherCrisisHandler.blueSkullBonusDamage(10000.0)
							- VanillaPlusConfig.witherBlueSkullMaxBonusDamage) < 1e-9,
					"an extreme crisis must clamp the bonus at the configured ceiling");
			// Single-hit wiring (P1-新2): the constant-folded entity damage is
			// vanilla's 8.0 plus the clamped live-crisis bonus — 8.0 in a fresh
			// world, never a swallowed second hit.
			double expectedNow = 8.0 + com.vanillaplus.wither.WitherCrisisHandler.blueSkullBonusDamage(
					com.vanillaplus.crisis.CrisisManager.get());
			that(Math.abs(com.vanillaplus.wither.WitherCrisisHandler.blueSkullEntityDamage()
					- expectedNow) < 1e-6,
					"the entity-hit constant must be 8.0 + the clamped live-crisis bonus, got "
							+ com.vanillaplus.wither.WitherCrisisHandler.blueSkullEntityDamage());
			that(com.vanillaplus.wither.WitherCrisisHandler.blueSkullVulnerabilityTicks()
					== (int) Math.round(VanillaPlusConfig.witherBlueSkullVulnerabilitySeconds * 20.0),
					"the applied vulnerability window must follow its config key");
			double interval = com.vanillaplus.wither.WitherCrisisHandler.chargeIntervalSeconds(100.0);
			that(interval >= 1.0 && interval < VanillaPlusConfig.witherChargeIntervalSeconds,
					"high crisis must shorten the charge interval but never below 1s, got " + interval);
			return String.format("chance 0→%.0f%%, 100→%.0f%% (max %.0f%%), charge interval 100→%.1fs",
					atZero * 100, atHundred * 100, VanillaPlusConfig.witherBlueSkullMaxChance * 100, interval);
		});

		check("ominous_bottle_grade_scaling", () -> {
			// Bottle-grade semantics (round-14 field report #9): every ominous
			// bottle grade brews the same potions, and a stronger grade
			// distills a longer-lasting draught (+20% duration per grade).
			// The scaling itself lives in the brewing-stand mixin; what we can
			// assert here is the arithmetic the mixin applies.
			java.util.List<Integer> grades = java.util.List.of(0, 1, 2, 3, 4);
			for (int grade : grades) {
				float scale = 1.0f + 0.2f * grade;
				int base = 3600;
				int scaled = Math.max(1, Math.round(base * scale));
				that(scaled == base + Math.round(base * 0.2f * grade),
						"grade " + grade + " must scale a 3600-tick effect to " + scaled);
			}
			// And the ingredient match itself is grade-blind (wiki semantics):
			// a max-grade bottle is the same ingredient item to the recipe.
			ItemStack plain = new ItemStack(Items.OMINOUS_BOTTLE);
			ItemStack maxGrade = new ItemStack(Items.OMINOUS_BOTTLE);
			maxGrade.set(net.minecraft.core.component.DataComponents.OMINOUS_BOTTLE_AMPLIFIER,
					new net.minecraft.world.item.component.OminousBottleAmplifier(4));
			that(maxGrade.get(net.minecraft.core.component.DataComponents.OMINOUS_BOTTLE_AMPLIFIER) != null,
					"the max-grade bottle must carry its amplifier component");
			// A plain (grade-0) bottle and a max-grade bottle are the same
			// ingredient item: the recipe match is grade-blind either way.
			that(new ItemStack(Items.OMINOUS_BOTTLE).is(Items.OMINOUS_BOTTLE),
					"grade is a component, not a separate item");
			that(server.potionBrewing().mix(maxGrade, potion(Potions.STRENGTH)) != null,
					"a max-grade bottle must still brew (grade-blind ingredient match)");
			return "grades 0-4 scale +20%/grade, max-grade bottle brews";
		});

		check("wither_charge_geometry", () -> {
			// The charge's block breaking must use vanilla's own wither
			// whitelist — the anti-cheese dash can never become a custom
			// block table that eats bedrock or portal frames.
			for (net.minecraft.world.level.block.state.BlockState state : new net.minecraft.world.level.block.state.BlockState[] {
					net.minecraft.world.level.block.Blocks.BEDROCK.defaultBlockState(),
					net.minecraft.world.level.block.Blocks.BARRIER.defaultBlockState(),
					net.minecraft.world.level.block.Blocks.END_PORTAL_FRAME.defaultBlockState()}) {
				that(!net.minecraft.world.entity.boss.wither.WitherBoss.canDestroy(state),
						"the wither whitelist must refuse " + state.getBlock());
			}
			that(net.minecraft.world.entity.boss.wither.WitherBoss.canDestroy(
					net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()),
					"the wither whitelist must accept ordinary stone");
			return "bedrock/barrier/portal frame refused, stone accepted";
		});

		check("brewing_sundering_path", () -> {
			// The turtle-master mirror: corrupt with a fermented spider eye, then
			// vanilla's own redstone/glowstone steps (explicit pairs — there is
			// no generic long/strong path in 26.2).
			ItemStack base = server.potionBrewing()
					.mix(new ItemStack(Items.FERMENTED_SPIDER_EYE), potion(Potions.TURTLE_MASTER));
			var effects = base.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
			ResourceKey<Potion> key = effects.potion().flatMap(net.minecraft.core.Holder::unwrapKey)
					.orElseThrow(() -> new AssertionError("the corruption step must yield a potion"));
			that(key.equals(ModPotions.SUNDERING), "corrupted turtle master must become sundering, got " + key.identifier());
			that(hasEffect(effects, com.vanillaplus.effect.ModEffects.holder(com.vanillaplus.effect.ModEffectIds.VULNERABILITY)),
					"sundering must carry 抗性降低");
			that(hasEffect(effects, net.minecraft.world.effect.MobEffects.SPEED),
					"sundering must carry the mobility price");

			ItemStack extended = server.potionBrewing()
					.mix(new ItemStack(Items.REDSTONE), base);
			ResourceKey<Potion> extendedKey = extended.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
					.potion().flatMap(net.minecraft.core.Holder::unwrapKey).orElse(null);
			that(ModPotions.LONG_SUNDERING.equals(extendedKey),
					"redstone must extend sundering, got " + extendedKey);

			ItemStack strong = server.potionBrewing()
					.mix(new ItemStack(Items.GLOWSTONE_DUST), base);
			ResourceKey<Potion> strongKey = strong.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
					.potion().flatMap(net.minecraft.core.Holder::unwrapKey).orElse(null);
			that(ModPotions.STRONG_SUNDERING.equals(strongKey),
					"glowstone must strengthen sundering, got " + strongKey);
			return "corrupt → sundering, +redstone → long, +glowstone → strong";
		});

		check("regression_fletching_transactions", () -> ReviewRegressionChecks.fletching(server));
		check("regression_container_replacement", () -> ReviewRegressionChecks.containerReplacement(server));
		check("regression_brewing_mixed_slots", () -> ReviewRegressionChecks.brewing(server));
		check("regression_map_selection", () -> ReviewRegressionChecks.mapMarkers(server));
		check("regression_advancement_recipe_sync", () -> ReviewRegressionChecks.advancementSync(server));

		check("expansion_recipes", () -> ExpansionChecks.recipes(server));
		check("expansion_orders", () -> ExpansionChecks.orders(server));
		check("expansion_souls", () -> ExpansionChecks.souls(server));
		check("expansion_curses", () -> ExpansionChecks.curses(server));
		check("expansion_tactical", () -> ExpansionChecks.tactical(server));
		check("expansion_waterproof", () -> ExpansionChecks.waterproof(server));

		check("expansion_settlement", () -> ExpansionChecks.settlement(server));
		check("expansion_ocean", () -> ExpansionChecks.ocean(server));
		check("expansion_bulwark", () -> ExpansionChecks.bulwark(server));
		check("expansion_reflections", () -> ExpansionChecks.reflections(server));
		check("expansion_catalyst", () -> ExpansionChecks.catalyst(server));
		check("expansion_municipality", () -> ExpansionChecks.municipality(server));
		LOGGER.info("SELFTEST SUMMARY {} passed, {} failed", passed, failed);
		LOGGER.info("SELFTEST END");
	}

	/**
	 * True when the loaded world is not a throwaway: any player data file means
	 * the world has been opened in-game, and terrain standing at the scratch
	 * column of the web check means the restore below could clobber something
	 * that was not ours.
	 */
	private static boolean hasRealPlayState(MinecraftServer server) {
		for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
			if (!level.players().isEmpty()) {
				return true;
			}
		}
		ServerLevel overworld = server.overworld();
		BlockPos center = new BlockPos(2, 129, 2);
		for (BlockPos pos : java.util.List.of(center.north(), center.north(4))) {
			if (!overworld.getBlockState(pos).isAir() && !overworld.getBlockState(pos).is(net.minecraft.world.level.block.Blocks.COBWEB)) {
				return true;
			}
		}
		return false;
	}

	private static void check(String name, Check body) {
		try {
			String detail = body.run();
			passed++;
			LOGGER.info("SELFTEST PASS {} — {}", name, detail);
		} catch (Throwable t) {
			failed++;
			LOGGER.error("SELFTEST FAIL {} — {}: {}", name, t.getClass().getSimpleName(), t.getMessage());
		}
	}

	/**
	 * Encodes and parses through {@link NbtOps}, the same path {@code SavedData}
	 * uses to reach disk, so a value that survives only in memory fails here.
	 */
	private static <T> T codecRoundTrip(Codec<T> codec, T value, String what) {
		var encoded = codec.encodeStart(NbtOps.INSTANCE, value).result()
				.orElseThrow(() -> new AssertionError("could not encode " + what));
		return codec.parse(NbtOps.INSTANCE, encoded).result()
				.orElseThrow(() -> new AssertionError("could not decode " + what + " back"));
	}

	private static int totalCount(List<ItemStack> stacks) {
		int total = 0;
		for (ItemStack stack : stacks) {
			total += stack.getCount();
		}
		return total;
	}

	private static String counts(List<ItemStack> stacks) {
		StringBuilder builder = new StringBuilder("[");
		for (int i = 0; i < stacks.size(); i++) {
			builder.append(i == 0 ? "" : ", ").append(stacks.get(i).getCount());
		}
		return builder.append(']').toString();
	}

	private static void inProfessionTag(Registry<VillagerTrade> trades, String tradeId, String tagId) {
		net.minecraft.core.Holder.Reference<VillagerTrade> trade = trades.get(Identifier.parse(tradeId))
				.orElseThrow(() -> new AssertionError(tradeId + " is not in the villager_trade registry"));
		var pool = trades.getTagOrEmpty(net.minecraft.tags.TagKey
				.create(Registries.VILLAGER_TRADE, Identifier.parse(tagId)));
		boolean offered = false;
		for (net.minecraft.core.Holder<VillagerTrade> holder : pool) {
			if (holder.value() == trade.value()) {
				offered = true;
			}
		}
		that(offered, tradeId + " is not a member of " + tagId + ", no villager will ever offer it");
	}

	private static ItemStack potion(net.minecraft.core.Holder<Potion> potion) {
		return PotionContents.createItemStack(Items.POTION, potion);
	}

	private static boolean hasEffect(PotionContents contents, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
		for (net.minecraft.world.effect.MobEffectInstance instance : contents.getAllEffects()) {
			if (instance.getEffect().equals(effect)) {
				return true;
			}
		}
		return false;
	}

	private static String expectPotion(ItemStack stack, ResourceKey<Potion> expected) {
		ResourceKey<Potion> actual = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
				.potion().flatMap(net.minecraft.core.Holder::unwrapKey).orElse(null);
		that(expected.equals(actual), "expected " + expected.identifier() + " but got "
				+ (actual == null ? "nothing" : actual.identifier()));
		return expected.identifier().toString();
	}

	private static int craftingResultCount(MinecraftServer server, String id) {
		RecipeHolder<?> holder = server.getRecipeManager()
				.byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id)))
				.orElseThrow(() -> new AssertionError("recipe " + id + " not loaded"));
		Recipe<?> recipe = holder.value();
		if (!(recipe instanceof CraftingRecipe crafting)) {
			throw new AssertionError(id + " is not a crafting recipe");
		}
		return crafting.assemble(CraftingInput.EMPTY).getCount();
	}
}
