package com.vanillaplus.casting;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Context passed to an enchanted-book spell effect.
 */
public record SpellContext(
		ServerPlayer player,
		ServerLevel level,
		ItemStack book,
		InteractionHand hand) {
}
