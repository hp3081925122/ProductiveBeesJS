package com.hp.productivebees_js.mixin;

import cy.jdkdigital.productivebees.common.recipe.BottlerRecipe;
import cy.jdkdigital.productivebees.init.ModRecipeTypes;
import cy.jdkdigital.productivelib.common.block.entity.InventoryHandlerHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 解除 1.20.1 装瓶机 0 号槽仅允许玻璃瓶/桶/蜂脾的硬编码限制：允许放入任意已注册 productivebees:bottler 配方的输入物品。
@Mixin(targets = "cy.jdkdigital.productivebees.common.block.entity.BottlerBlockEntity$1")
public abstract class BottlerInventoryHandlerMixin extends InventoryHandlerHelper.BlockEntityItemStackHandler {
    protected BottlerInventoryHandlerMixin() {
        super(0);
    }

    @Inject(method = "isContainerItem(Lnet/minecraft/world/item/Item;)Z", at = @At("RETURN"), cancellable = true, remap = false)
    private void productiveBeesJS$allowCustomBottlerInputs(Item item, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || item == null || this.blockEntity == null) {
            return;
        }
        Level level = this.blockEntity.getLevel();
        if (level == null) {
            return;
        }
        ItemStack probe = new ItemStack(item);
        for (BottlerRecipe recipe : level.getRecipeManager().getAllRecipesFor(ModRecipeTypes.BOTTLER_TYPE.get())) {
            if (recipe.itemInput.test(probe)) {
                cir.setReturnValue(true);
                return;
            }
        }
    }
}
