package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.core.BeeDefinitionRegistry;
import cy.jdkdigital.productivebees.common.crafting.conditions.BeeExistsCondition;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 当某只蜜蜂被 ProductiveBeesJS 禁用时，强制让 productivebees:bee_exists 条件返回 false 以联动关闭关联配方。
@Mixin(BeeExistsCondition.class)
public abstract class BeeExistsConditionMixin {
    @Shadow
    @Final
    private Identifier beeName;

    @Inject(method = "test", at = @At("HEAD"), cancellable = true)
    private void productiveBeesJS$blockDisabledBeeCondition(ICondition.IContext context, CallbackInfoReturnable<Boolean> cir) {
        if (BeeDefinitionRegistry.isDisabled(this.beeName)) {
            cir.setReturnValue(false);
        }
    }
}
