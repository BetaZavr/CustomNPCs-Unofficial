package noppes.npcs.mixin.inv;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.network.play.server.SPacketSetSlot;
import net.minecraft.world.World;
import net.minecraftforge.common.crafting.IRecipeContainer;
import noppes.npcs.api.handler.data.INpcRecipe;
import noppes.npcs.controllers.data.Availability;
import noppes.npcs.util.CustomNPCsScheduler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/*
 * Since custom recipes can contain more than 1 count ingredient,
 * it is necessary to check the recipes whenever the inventory changes.
 */
@Mixin(value = Container.class, priority = 498)
public class ContainerMixin {

    @Shadow
    public int windowId;

    /**
     * @author BetaZavr
     * @reason Commit change for custom recipes
     */
    @Inject(method = "slotClick", at = @At("TAIL"))
    public void npcs$slotClick(int slotId, int dragType, ClickType clickTypeIn, EntityPlayer player, CallbackInfoReturnable<ItemStack> cir) {
        if (slotId < 0) { return; }
        InventoryCrafting craftMatrix = null;
        if (((Object) this) instanceof ContainerWorkbench) { craftMatrix = ((ContainerWorkbench) (Object) this).craftMatrix; }
        else if (((Object) this) instanceof ContainerPlayer) { craftMatrix = ((ContainerPlayer) (Object) this).craftMatrix; }
        else if (this instanceof IRecipeContainer) { craftMatrix = ((IRecipeContainer) this).getCraftMatrix(); }
        if (craftMatrix != null) { ((Container) (Object) this).onCraftMatrixChanged(craftMatrix); }
    }

    /**
     * @author BetaZavr
     * @reason Added availability check for custom recipes
     */
    @Overwrite
    protected void slotChangedCraftingGrid(World world, EntityPlayer player, InventoryCrafting invCrafting, InventoryCraftResult invCraftResult) {
        if (world.isRemote || !(player instanceof EntityPlayerMP)) { return; }
        EntityPlayerMP playerMP = (EntityPlayerMP) player;
        npcs$updateCraftResult(world, playerMP, invCrafting, invCraftResult, true);
        CustomNPCsScheduler.runTack(() -> playerMP.getServerWorld().addScheduledTask(() -> npcs$updateCraftResult(world, playerMP, invCrafting, invCraftResult, false)), 50);
    }

    @Unique
    private void npcs$updateCraftResult(World world, EntityPlayerMP player, InventoryCrafting invCrafting, InventoryCraftResult invCraftResult, boolean force) {
        if (!force && player.openContainer != (Object) this) { return; }
        IRecipe irecipe = CraftingManager.findMatchingRecipe(invCrafting, world);
        ItemStack itemstack = ItemStack.EMPTY;
        boolean available = !(irecipe instanceof INpcRecipe) || ((Availability) ((INpcRecipe) irecipe).getAvailability()).isAvailable(player);
        if (irecipe != null && available && (irecipe.isDynamic() || !world.getGameRules().getBoolean("doLimitedCrafting") || player.getRecipeBook().isUnlocked(irecipe))) {
            invCraftResult.setRecipeUsed(irecipe);
            itemstack = irecipe.getCraftingResult(invCrafting);
        }
        if (!force && ItemStack.areItemStacksEqual(invCraftResult.getStackInSlot(0), itemstack)) { return; }
        invCraftResult.setInventorySlotContents(0, itemstack);
        player.connection.sendPacket(new SPacketSetSlot(windowId, 0, itemstack));
    }

}
