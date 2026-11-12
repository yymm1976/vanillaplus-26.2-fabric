package com.vanillaplus.world;

import com.vanillaplus.knowledge.KnowledgeIds;
import com.vanillaplus.knowledge.KnowledgeObservers;
import com.vanillaplus.util.EntityDataHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;

/**
 * The three conversion witnesses of design 3.2.
 *
 * <p>Only a conversion that really happened is recorded, and it is classified
 * by its actual cause: the mod's lightning-transformed goat, a vanilla
 * lightning conversion, a zombie turning into a drowned, or a skeleton
 * freezing into a stray. Simply being frozen, struck or soaked does not count,
 * which is exactly what design 6.3 requires. Each qualified player is credited
 * independently; nobody needs to land the last hit or hold a spyglass.
 */
public final class ConversionHandler {
	private ConversionHandler() {
	}

	/** Set by the thunder-hit hook, read here to prove the bolt was the cause. */
	public static final String THUNDER_TICK = "vp_thunder_tick";

	public static void onConversion(ServerLevel level, Mob converted, Mob source) {
		String reason = classify(level, converted, source);
		if (reason != null) {
			KnowledgeObservers.conversion(level, converted, reason);
		}
	}

	private static String classify(ServerLevel level, Mob converted, Mob source) {
		EntityType<?> type = converted.getType();

		EntityType<?> from = source.getType();
		if ((from == EntityTypes.PIG && type == EntityTypes.ZOMBIFIED_PIGLIN)
				|| (from == EntityTypes.VILLAGER && type == EntityTypes.WITCH)) {
			return KnowledgeIds.EVENT_CONVERSION_LIGHTNING;
		}

		// Water: the zombie-to-drowned path runs while the body is submerged.
		if ((from == EntityTypes.ZOMBIE && type == EntityTypes.DROWNED)
				|| (from == EntityTypes.HUSK && type == EntityTypes.ZOMBIE && source.isUnderWater())) {
			return KnowledgeIds.EVENT_CONVERSION_DROWN;
		}

		// Cold: a skeleton that stayed in the snow long enough freezes into a stray.
		if (from == EntityTypes.SKELETON && type == EntityTypes.STRAY) {
			return KnowledgeIds.EVENT_CONVERSION_COLD;
		}
		return null;
	}
}
