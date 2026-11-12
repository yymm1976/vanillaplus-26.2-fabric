package com.vanillaplus.client.mixin;

import com.vanillaplus.item.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Enlarges the ley line map's hand-held view (blueprint 4.3, ruling
 * 2026-08-31): the map still displays like a vanilla held map — raised into
 * the hands, filling the view — but noticeably bigger.
 *
 * <p>Vanilla's held-map path triggers on the {@code MAP_ID} component alone
 * (26.2 bytecode of {@code ItemInHandRenderer#submitArmWithItem}), so the ley
 * line map inherits the one- and two-handed map renderers unchanged. The only
 * edit is the map-plane scale: {@code renderMap} draws the 128-pixel map with
 * {@code PoseStack.scale(0.38f, ...)}; the redirect multiplies that one call
 * by 1.5 when the held stack is the ley line map, and leaves vanilla maps,
 * arms and hands untouched. The flag is captured at the head of every
 * {@code renderMap} call (which always follows its wrapper's pushPose), so it
 * can never leak into a neighbouring render.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	@Unique
	private static final float VANILLAPLUS$MAP_PLANE_SCALE = 0.38F;
	@Unique
	private static final float VANILLAPLUS$MAP_SCALE_BOOST = 1.5F;

	@Unique
	private boolean vanillaplus$enlargedMap;

	@Inject(method = "renderMap", require = 0, at = @At("HEAD"))
	private void vanillaplus$captureMapStack(PoseStack poseStack,
			SubmitNodeCollector collector, int light, ItemStack stack, CallbackInfo ci) {
		vanillaplus$enlargedMap = stack.is(ModItems.LEY_LINE_MAP);
	}

	// First PoseStack.scale in renderMap: the 0.38f map-plane scale. The second
	// (0.0078125f) converts map pixels and is left alone.
	@Redirect(method = "renderMap", require = 0, at = @At(value = "INVOKE",
			target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V", ordinal = 0))
	private void vanillaplus$scaleMapPlane(PoseStack stack, float x, float y, float z) {
		if (vanillaplus$enlargedMap && x == VANILLAPLUS$MAP_PLANE_SCALE) {
			stack.scale(x * VANILLAPLUS$MAP_SCALE_BOOST, y * VANILLAPLUS$MAP_SCALE_BOOST, z);
		} else {
			stack.scale(x, y, z);
		}
	}
}
