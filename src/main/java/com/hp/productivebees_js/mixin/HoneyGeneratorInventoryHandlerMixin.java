package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import cy.jdkdigital.productivelib.common.block.entity.InventoryHandlerHelper;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 允许 1.20.1 蜂蜜发电机 0 号槽接收 KubeJS 注册的自定义固体/容器燃料物品，并在禁用默认转换时屏蔽原版蜂蜜瓶/块/桶。
@Mixin(targets = "cy.jdkdigital.productivebees.common.block.entity.HoneyGeneratorBlockEntity$1")
public abstract class HoneyGeneratorInventoryHandlerMixin extends InventoryHandlerHelper.BlockEntityItemStackHandler {
    protected HoneyGeneratorInventoryHandlerMixin() {
        super(0);
    }

    @Inject(method = "isContainerItem(Lnet/minecraft/world/item/Item;)Z", at = @At("RETURN"), cancellable = true, remap = false)
    private void productiveBeesJS$allowCustomItemFuel(Item item, CallbackInfoReturnable<Boolean> cir) {
        boolean isClient = this.blockEntity != null && this.blockEntity.getLevel() != null && this.blockEntity.getLevel().isClientSide();
        if (ProductiveBeesJSRegistry.hasGeneratorItemFuel(isClient, item)) {
            cir.setReturnValue(true);
            return;
        }
        if (cir.getReturnValue() && ProductiveBeesJSRegistry.getEffectiveSnapshot(isClient).disableDefaultGeneratorItems()) {
            cir.setReturnValue(false);
        }
    }
}
