package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import cy.jdkdigital.productivebees.common.recipe.BottlerRecipe;
import cy.jdkdigital.productivebees.init.ModRecipeTypes;
import cy.jdkdigital.productivelib.common.block.entity.InventoryHandlerHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 解除装瓶机 0 号槽仅允许玻璃瓶/桶/蜂脾的硬编码限制：允许放入任意已注册 productivebees:bottler 配方的输入物品（双端支持）。
@Mixin(targets = "cy.jdkdigital.productivebees.common.block.entity.BottlerBlockEntity$1")
public abstract class BottlerInventoryHandlerMixin extends InventoryHandlerHelper.BlockEntityItemStackHandler {
    protected BottlerInventoryHandlerMixin() {
        super(0);
    }

    @Inject(method = "isContainerItem(Lnet/minecraft/world/item/Item;)Z", at = @At("RETURN"), cancellable = true)
    private void productiveBeesJS$allowCustomBottlerInputs(Item item, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || item == null || this.blockEntity == null) {
            return;
        }
        Level level = this.blockEntity.getLevel();
        if (level == null) {
            return;
        }
        ItemStack probe = new ItemStack(item);
        if (level instanceof ServerLevel serverLevel) {
            for (RecipeHolder<BottlerRecipe> holder : serverLevel.recipeAccess().recipeMap().byType(ModRecipeTypes.BOTTLER_TYPE.get())) {
                if (holder.value().itemInput.test(probe)) {
                    cir.setReturnValue(true);
                    return;
                }
            }
            return;
        }
        if (ProductiveBeesJSRegistry.matchesClientBottlerInput(probe)) {
            cir.setReturnValue(true);
        }
    }
}
