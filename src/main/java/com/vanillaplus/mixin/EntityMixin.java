package com.vanillaplus.mixin;

import com.vanillaplus.item.ModItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lightning transformation for goats: a goat struck by lightning drops a rare
 * screaming goat horn (user-approved “雷击转变”).
 */
@Mixin(Entity.class)
public class EntityMixin {
	@Inject(method = "makeStuckInBlock", at = @At("HEAD"), cancellable = true)
	private void vanillaplus$breakContactWeb(net.minecraft.world.level.block.state.BlockState state,
			net.minecraft.world.phys.Vec3 multiplier, CallbackInfo ci) {
		if (state.is(net.minecraft.world.level.block.Blocks.COBWEB) && (Object) this instanceof net.minecraft.world.entity.LivingEntity living
				&& com.vanillaplus.ecology.ArthropodHandler.walksThroughWebs(living)) {
			if (!living.level().isClientSide()) com.vanillaplus.ecology.InfestedHelper.breakTouchingWebs(living);
			ci.cancel();
		}
	}
	@Inject(method = "thunderHit", at = @At("HEAD"))
	private void vanillaplus$goatLightning(ServerLevel level, LightningBolt lightning, CallbackInfo ci) {
		// v0.12 design 6.3: a conversion caused by lightning must be provable, so
		// the strike is stamped on the entity before any conversion runs. The
		// knowledge engine reads this stamp instead of guessing from the weather.
		com.vanillaplus.util.EntityDataHelper.putLong((net.minecraft.world.entity.Entity) (Object) this,
				com.vanillaplus.world.ConversionHandler.THUNDER_TICK, level.getGameTime());
		if ((Object) this instanceof Goat goat) {
			if (com.vanillaplus.util.EntityDataHelper.getBoolean(goat,
					com.vanillaplus.util.EntityDataHelper.LIGHTNING_TRANSFORMED, false)) return;
			com.vanillaplus.util.EntityDataHelper.putBoolean(goat,
					com.vanillaplus.util.EntityDataHelper.LIGHTNING_TRANSFORMED, true);
			goat.setScreamingGoat(true);
			goat.spawnAtLocation(level, new ItemStack(ModItems.RARE_GOAT_HORN));
			// 雷击之后 (design 3.2): the mod's own lightning goat is a real
			// conversion even though it never goes through Mob.convertTo, so it is
			// credited here for every qualified witness.
			com.vanillaplus.knowledge.KnowledgeObservers.conversion(level, goat,
					com.vanillaplus.knowledge.KnowledgeIds.EVENT_CONVERSION_LIGHTNING);
		}
	}
}
