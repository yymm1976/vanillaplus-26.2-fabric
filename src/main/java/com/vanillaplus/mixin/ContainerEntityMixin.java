package com.vanillaplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vanillaplus.util.EntityDataHelper;
import com.vanillaplus.world.VehicleLootContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ContainerEntity.class)
public interface ContainerEntityMixin {
	@WrapMethod(method = "unpackChestVehicleLootTable")
	private void rememberLoot(Player player, Operation<Void> original) {
		ContainerEntity container = (ContainerEntity) (Object) this;
		if (container.getContainerLootTable() == null || !((Object) this instanceof Entity entity) || entity.level().isClientSide()) {
			original.call(player); return;
		}
		var tag = EntityDataHelper.getTag(entity);
		tag.putString("vp_original_loot", container.getContainerLootTable().identifier().toString());
		EntityDataHelper.setTag(entity, tag);
		Entity previous = VehicleLootContext.CURRENT.get();
		VehicleLootContext.CURRENT.set(entity);
		try { original.call(player); }
		finally { if (previous == null) VehicleLootContext.CURRENT.remove(); else VehicleLootContext.CURRENT.set(previous); }
	}
}
