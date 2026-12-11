package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.recipe.CustomIncubationRecipe;
import cy.jdkdigital.productivelib.common.block.entity.InventoryHandlerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 放行匹配自定义孵化器配方（productivebees_js:incubation）的输入与催化剂物品进入 1.20.1 孵化器 0/1 号槽。
@Mixin(targets = "cy.jdkdigital.productivebees.common.block.entity.IncubatorBlockEntity$1")
public abstract class IncubatorInventoryHandlerMixin extends InventoryHandlerHelper.BlockEntityItemStackHandler {
    protected IncubatorInventoryHandlerMixin() {
        super(0);
    }

    @Inject(method = "isInputSlotItem(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true, remap = false)
    private void productiveBeesJS$allowCustomIncubationItems(int slot, ItemStack item, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || item.isEmpty() || this.blockEntity == null) {
            return;
        }
        Level level = this.blockEntity.getLevel();
        if (level == null) {
            return;
        }
        if (slot == 0 && CustomIncubationRecipe.isValidInputItem(level, item)) {
            cir.setReturnValue(true);
        } else if (slot == 1 && CustomIncubationRecipe.isValidCatalystItem(level, item)) {
            cir.setReturnValue(true);
        }
    }
}
