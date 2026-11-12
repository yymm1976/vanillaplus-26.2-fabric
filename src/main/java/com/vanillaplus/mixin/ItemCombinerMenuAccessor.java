package com.vanillaplus.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ResultContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemCombinerMenu.class)
public interface ItemCombinerMenuAccessor {
	@Accessor("access")
	net.minecraft.world.inventory.ContainerLevelAccess vanillaplus$access();
	@Accessor("inputSlots")
	Container getInputSlots();

	@Accessor("resultSlots")
	ResultContainer getResultSlots();

	@Accessor("player")
	net.minecraft.world.entity.player.Player vanillaplus$player();
}
