package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import cy.jdkdigital.productivelib.common.block.entity.InventoryHandlerHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Set;

// 补齐 1.20.1 缺失的 validUpgrades 钩子：允许脚本动态增删任意可升级机器/蜂箱的合法升级卡。
@Mixin(InventoryHandlerHelper.UpgradeHandler.class)
public abstract class UpgradeHandlerMixin extends InventoryHandlerHelper.BlockEntityItemStackHandler {
    protected UpgradeHandlerMixin() {
        super(0);
    }

    @Inject(method = "isInputSlotItem(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("RETURN"), cancellable = true, remap = false)
    private void productiveBeesJS$hookValidUpgrades(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack == null || stack.isEmpty() || this.blockEntity == null || !ProductiveBeesEvents.VALID_UPGRADES.hasListeners()) {
            return;
        }
        List<Item> initial = cir.getReturnValue() ? List.of(stack.getItem()) : List.of();
        Set<Item> resolved = ProductiveBeesRuntimeBridge.fireValidUpgrades(this.blockEntity, initial);
        boolean allowed = resolved.contains(stack.getItem());
        if (allowed != cir.getReturnValue()) {
            cir.setReturnValue(allowed);
        }
    }
}
