package com.vanillaplus.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.vanillaplus.knowledge.KnowledgeProgress;
import com.vanillaplus.util.MenuClickCapture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Permission context and attribution belong to the actual inventory mutation. */
@Mixin(AbstractContainerMenu.class)
public class MenuClickMixin {
    @WrapMethod(method = "doClick")
    private void vanillaplus$click(int slot, int button, ContainerInput input, Player player, Operation<Void> original) {
        Player previous = MenuClickCapture.get();
        BrewingStandBlockEntity stand = null;
        ItemStack before = ItemStack.EMPTY;
        if (player instanceof ServerPlayer) {
            for (var candidate : ((AbstractContainerMenu) (Object) this).slots) {
                if (candidate.container instanceof BrewingStandBlockEntity brewing && candidate.getContainerSlot() == 3) {
                    stand = brewing;
                    before = candidate.getItem().copy();
                    break;
                }
            }
        }
        MenuClickCapture.set(player);
        try {
            original.call(slot, button, input, player);
        } finally {
            if (previous == null) MenuClickCapture.clear(); else MenuClickCapture.set(previous);
            if (stand != null && stand.getLevel() instanceof ServerLevel level && player instanceof ServerPlayer actor) {
                ItemStack after = stand.getItem(3);
                if (!after.is(Items.OMINOUS_BOTTLE)) {
                    KnowledgeProgress.forgetBrewer(level, stand.getBlockPos());
                } else if (!ItemStack.isSameItemSameComponents(before, after) || after.getCount() > before.getCount()) {
                    KnowledgeProgress.rememberBrewer(level, stand.getBlockPos(), actor.getUUID());
                }
            }
        }
    }
}