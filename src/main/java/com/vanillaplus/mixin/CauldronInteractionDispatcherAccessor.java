package com.vanillaplus.mixin;

import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Accessor for the package-private {@code Dispatcher.put} methods so that
 * VanillaPlus can register cauldron interactions without replacing the
 * vanilla interaction system.
 */
@Mixin(CauldronInteraction.Dispatcher.class)
public interface CauldronInteractionDispatcherAccessor {
	@Invoker("put")
	void invokePut(TagKey<Item> tag, CauldronInteraction interaction);

	@Invoker("put")
	void invokePut(Item item, CauldronInteraction interaction);
}
