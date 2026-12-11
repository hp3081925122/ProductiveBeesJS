package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import cy.jdkdigital.productivebees.common.entity.bee.ProductiveBee;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 挂接非可配置蜜蜂（ProductiveBee 基类）的自定义额外花朵规则与 flowerCheck 动态判定钩子。
@Mixin(ProductiveBee.class)
public abstract class ProductiveBeeMixin {
    @Inject(method = "isFlowerBlock", at = @At("RETURN"), cancellable = true)
    private void productiveBeesJS$extraFlowerBlock(BlockState flowerBlock, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || flowerBlock.isAir()) {
            return;
        }
        ProductiveBee self = (ProductiveBee) (Object) this;
        String beeId = BeeIdUtil.getEntityBeeId(self);
        if (ProductiveBeesJSRegistry.matchesCustomFlowerBlock(self.level().isClientSide(), beeId, flowerBlock)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isFlowerItem", at = @At("RETURN"), cancellable = true)
    private void productiveBeesJS$extraFlowerItem(ItemStack flowerItem, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || flowerItem.isEmpty()) {
            return;
        }
        ProductiveBee self = (ProductiveBee) (Object) this;
        String beeId = BeeIdUtil.getEntityBeeId(self);
        if (ProductiveBeesJSRegistry.matchesCustomFlowerItem(self.level().isClientSide(), beeId, flowerItem)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isFlowerValid(Lnet/minecraft/core/BlockPos;)Z", at = @At("RETURN"), cancellable = true)
    private void productiveBeesJS$hookFlowerCheck(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (pos == null || !ProductiveBeesEvents.FLOWER_CHECK.hasListeners()) {
            return;
        }
        ProductiveBee self = (ProductiveBee) (Object) this;
        boolean resolved = ProductiveBeesRuntimeBridge.fireFlowerCheck(self.level(), self, pos, cir.getReturnValue());
        if (resolved != cir.getReturnValue()) {
            cir.setReturnValue(resolved);
        }
    }
}
