package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import cy.jdkdigital.productivebees.common.entity.bee.ProductiveBee;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Predicate;

// 包装 ProductiveBee$PollinateGoal.flowerPredicate，使自由飞行寻花阶段同样响应 ProductiveBeesEvents.flowerCheck 动态判定钩子。
@Mixin(ProductiveBee.PollinateGoal.class)
public abstract class PollinateGoalMixin {
    @Shadow
    public Predicate<BlockPos> flowerPredicate;

    @Shadow
    @Final
    ProductiveBee this$0;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void productiveBeesJS$wrapFlowerPredicate(ProductiveBee outerBee, CallbackInfo ci) {
        Predicate<BlockPos> original = this.flowerPredicate;
        this.flowerPredicate = pos -> {
            boolean base = original.test(pos);
            if (!ProductiveBeesEvents.FLOWER_CHECK.hasListeners()) {
                return base;
            }
            return ProductiveBeesRuntimeBridge.fireFlowerCheck(this.this$0.level(), this.this$0, pos, base);
        };
    }
}
