package com.vanillaplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vanillaplus.expansion.OceanRelic;
import com.vanillaplus.expansion.TacticalCombat;
import com.vanillaplus.config.VanillaPlusConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class ExpansionLivingMixin {
	@Unique private boolean vp$insideDamage;
	@WrapMethod(method = "hurtServer")
	private boolean damage(ServerLevel level, DamageSource source, float amount, Operation<Boolean> original) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (vp$insideDamage) return original.call(level, source, amount);
		if (source.is(DamageTypes.THORNS) && source.getEntity() != null && OceanRelic.awakened(source.getEntity())) return false;
		vp$insideDamage = true;
		try {
			if (source.getEntity() instanceof LivingEntity attacker
					&& com.vanillaplus.alchemy.UnkindAlchemyHandler.hasFrenzy(attacker)
					&& com.vanillaplus.alchemy.UnkindAlchemyHandler.isMeleeDamage(source)) amount *= 2;
			boolean accepted = original.call(level, source, TacticalCombat.exposed(self) && source.getEntity() != null ? amount * 2 : amount);
			if (accepted && source.getEntity() instanceof LivingEntity attacker
					&& com.vanillaplus.alchemy.UnkindAlchemyHandler.isMeleeDamage(source))
				com.vanillaplus.alchemy.UnkindAlchemyHandler.onMeleeAttack(attacker, self);
			if (accepted && OceanRelic.wet(self) && !source.is(OceanRelic.ELECTRIC)
					&& (source.is(DamageTypes.LIGHTNING_BOLT) || (level.isThundering() && source.getEntity() != null)))
				OceanRelic.chain(level, self, source.getEntity());
			if (accepted && OceanRelic.awakened(self) && source.isDirect() && source.getEntity() instanceof LivingEntity attacker
					&& !source.is(net.minecraft.tags.DamageTypeTags.AVOIDS_GUARDIAN_THORNS) && !TacticalCombat.conduit(attacker)) {
				attacker.hurtServer(level, OceanRelic.electric(level, self), (float) VanillaPlusConfig.relicGridDamage);
				TacticalCombat.stagger(attacker, 10);
			}
			return accepted;
		} finally { vp$insideDamage = false; }
	}
	@Inject(method = "getDamageAfterArmorAbsorb", at = @At("RETURN"), cancellable = true)
	private void pierce(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		ItemStack weapon = source.getWeaponItem();
		if (weapon == null || !OceanRelic.wet(self) || source.is(OceanRelic.ELECTRIC)) return;
		int rank = EnchantmentHelper.getItemEnchantmentLevel(self.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.IMPALING), weapon);
		if (rank > 0) {
			float extra = 2.5f * rank;
			if (TacticalCombat.exposed(self) && source.getEntity() != null) extra *= 2;
			if (com.vanillaplus.alchemy.UnkindAlchemyHandler.isMeleeDamage(source)
					&& source.getEntity() instanceof LivingEntity attacker
					&& com.vanillaplus.alchemy.UnkindAlchemyHandler.hasFrenzy(attacker)) extra *= 2;
			cir.setReturnValue(cir.getReturnValueF() + extra);
		}
	}
	@Inject(method = "travel", at = @At("HEAD"), cancellable = true)
	private void rooted(Vec3 movement, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (TacticalCombat.bulwark(self) || TacticalCombat.stunned(self)) {
			self.setDeltaMovement(0, (Math.min(0, self.getDeltaMovement().y) - (self.isNoGravity() || self.onGround() ? 0 : self.getGravity())) * .98, 0);
			self.move(net.minecraft.world.entity.MoverType.SELF, self.getDeltaMovement()); ci.cancel();
		}
	}
	@Inject(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V", at = @At("HEAD"), cancellable = true)
	private void brace(double strength, double x, double z, DamageSource source, float factor, boolean client, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (TacticalCombat.bulwark(self) || TacticalCombat.until(self, "vp_iron_wall") > self.level().getGameTime()) ci.cancel();
	}
	@Inject(method = "blockUsingItem", at = @At("HEAD"))
	private void ravager(ServerLevel level, LivingEntity attacker, DamageSource source, float damage, CallbackInfo ci) {
		if (TacticalCombat.bulwark((LivingEntity) (Object) this) && attacker instanceof Ravager) TacticalCombat.stagger(attacker, 40);
	}
	@Inject(method = "dropCustomDeathLoot", at = @At("TAIL"))
	private void relicLoot(ServerLevel level, DamageSource source, boolean player, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (OceanRelic.awakened(self)) {
			self.spawnAtLocation(level, new ItemStack(Items.HEART_OF_THE_SEA));
			int count = (int) VanillaPlusConfig.relicSpongeDrop;
			while (count > 0) { int amount = Math.min(64, count); self.spawnAtLocation(level, new ItemStack(Items.SPONGE, amount)); count -= amount; }
		}
	}
	@Inject(method = "tick", at = @At("TAIL"))
	private void freeze(CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (com.vanillaplus.alchemy.UnkindAlchemyHandler.hasFrenzy(self) && self.isUsingItem()
				&& self.getUseItem().has(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS)) self.stopUsingItem();
		if (!self.level().isClientSide() && com.vanillaplus.alchemy.UnkindAlchemyHandler.hasVoidCloak(self)
				&& self.getHealth() > 10) self.setHealth(10);
		if (!self.level().isClientSide() && self instanceof net.minecraft.world.entity.monster.Shulker
				&& TacticalCombat.until(self, "vp_exposed") > 0 && !TacticalCombat.exposed(self)) {
			TacticalCombat.mark(self, "vp_exposed", 0);
			((ShulkerAccessor) self).vanillaplus$peek(0);
		}
		if (!self.level().isClientSide() && TacticalCombat.until(self, "vp_frozen_until") > self.level().getGameTime())
			self.setTicksFrozen(Math.max(self.getTicksFrozen(), self.getTicksRequiredToFreeze()));
	}
}
