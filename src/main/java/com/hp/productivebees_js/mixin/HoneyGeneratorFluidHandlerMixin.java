package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import cy.jdkdigital.productivebees.common.block.entity.HoneyGeneratorBlockEntity;
import cy.jdkdigital.productivebees.init.ModTags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 拦截蜂蜜发电机流体槽（HoneyGeneratorBlockEntity$2）校验逻辑：放行自定义流体燃料，并支持禁用本体默认蜂蜜。
@Mixin(targets = "cy.jdkdigital.productivebees.common.block.entity.HoneyGeneratorBlockEntity$2")
public abstract class HoneyGeneratorFluidHandlerMixin {
    @Shadow
    @Final
    HoneyGeneratorBlockEntity this$0;

    @Inject(method = "isValid(ILnet/neoforged/neoforge/transfer/fluid/FluidResource;)Z", at = @At("HEAD"), cancellable = true)
    private void productiveBeesJS$validateCustomFluidFuel(int index, FluidResource resource, CallbackInfoReturnable<Boolean> cir) {
        if (resource == null || resource.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        boolean isClient = this.this$0.getLevel() != null && this.this$0.getLevel().isClientSide();
        FluidStack probe = resource.toStack(1);
        if (ProductiveBeesJSRegistry.matchGeneratorFluidFuel(isClient, probe) != null) {
            cir.setReturnValue(true);
            return;
        }
        if (ProductiveBeesJSRegistry.getEffectiveSnapshot(isClient).disableDefaultGeneratorHoney()) {
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(resource.getFluid().is(ModTags.HONEY));
    }
}
