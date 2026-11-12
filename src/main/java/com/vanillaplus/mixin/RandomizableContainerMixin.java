package com.vanillaplus.mixin;

import com.vanillaplus.world.OpenedChestData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Records the positions of containers whose loot table a real roll just
 * consumed (see {@link OpenedChestData} for why this is the only reliable
 * discriminator against player chests).
 *
 * <p>Targets the interface so every block-entity container goes through the
 * injected default method; none of them override it. Only server-side block
 * entities record — client worlds have no server to persist to, and minecart
 * containers are not block entities.
 */
@Mixin(RandomizableContainer.class)
public interface RandomizableContainerMixin {
	@Inject(method = "unpackLootTable(Lnet/minecraft/world/entity/player/Player;)V", at = @At("HEAD"))
	private void vanillaplus$trackLootRoll(Player player, CallbackInfo ci) {
		RandomizableContainer self = (RandomizableContainer) (Object) this;
		if (self.getLootTable() == null
				|| !(self instanceof BlockEntity blockEntity)
				|| !(blockEntity.getLevel() instanceof ServerLevel level)) {
			return;
		}
		OpenedChestData.record(level, blockEntity.getBlockPos());
		var data = com.vanillaplus.expansion.EcologyData.get(level);
		data.values.putString("loot_" + blockEntity.getBlockPos().asLong(), self.getLootTable().identifier().toString());
		data.setDirty();
	}
}
