package com.vanillaplus.mixin;

import com.vanillaplus.VanillaPlusMod;
import com.vanillaplus.knowledge.KnowledgeGraph;
import net.minecraft.server.ServerAdvancementManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Apply the six-branch layout after vanilla's single-parent layout pass. */
@Mixin(ServerAdvancementManager.class)
public class ServerAdvancementManagerMixin {
	@Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
			at = @At("RETURN"))
	private void vanillaplus$positionKnowledge(CallbackInfo ci) {
		ServerAdvancementManager manager = (ServerAdvancementManager) (Object) this;
		for (var node : KnowledgeGraph.all()) {
			var holder = manager.get(VanillaPlusMod.id(node.id()));
			if (holder != null) holder.value().display().ifPresent(display -> display.setLocation(node.x(), node.y()));
		}
	}
}
