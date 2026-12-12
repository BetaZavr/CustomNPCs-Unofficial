package noppes.npcs.mixin.entity.player;

import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = InventoryPlayer.class, priority = 498)
public class InventoryPlayerMixin {

    @Final @Shadow public NonNullList<ItemStack> mainInventory;

    /**
     * @author Ar2t1ie
     * @reason The recipe book counts items ignoring NBT (RecipeItemHelper), so placement must find them the same way
     */
    @Inject(method = "findSlotMatchingUnusedItem", at = @At("RETURN"), cancellable = true)
    private void npcs$findSlotMatchingUnusedItem(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() != -1 || stack.isEmpty()) { return; }
        for (int i = 0; i < mainInventory.size(); ++i) {
            ItemStack slot = mainInventory.get(i);
            if (!slot.isEmpty() && slot.getItem() == stack.getItem() && slot.getMetadata() == stack.getMetadata() &&
                    !slot.isItemDamaged() && !slot.isItemEnchanted() && !slot.hasDisplayName()) {
                cir.setReturnValue(i);
                return;
            }
        }
    }

}
