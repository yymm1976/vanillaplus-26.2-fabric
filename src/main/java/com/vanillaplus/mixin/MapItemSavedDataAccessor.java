package com.vanillaplus.mixin;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Map;

@Mixin(MapItemSavedData.class)
public interface MapItemSavedDataAccessor {
	@Accessor("decorations")
	Map<String, MapDecoration> vanillaplus$decorations();

	@Invoker("removeDecoration")
	void vanillaplus$removeDecoration(String key);

	@Invoker("addDecoration")
	void vanillaplus$addDecoration(Holder<MapDecorationType> type, LevelAccessor level,
			String key, double x, double z, double rotation, Component name);
}
