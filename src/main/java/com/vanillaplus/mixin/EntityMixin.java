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
	@Inject(method = "thunderHit", require = 0, at = @At("HEAD"))
	private void vanillaplus$goatLightning(ServerLevel level, LightningBolt lightning, CallbackInfo ci) {
		if ((Object) this instanceof Goat goat) {
			goat.spawnAtLocation(level, new ItemStack(ModItems.RARE_GOAT_HORN));
		}
	}
}
