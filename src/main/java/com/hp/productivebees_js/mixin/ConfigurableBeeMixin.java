package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.core.BeeDefinitionRegistry;
import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import cy.jdkdigital.productivebees.common.block.entity.AmberBlockEntity;
import cy.jdkdigital.productivebees.common.entity.bee.ConfigurableBee;
import cy.jdkdigital.productivebees.util.BeeEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

// 挂接可配置蜜蜂（ConfigurableBee）的自定义额外花朵规则（方块/物品/流体/生物）与 flowerCheck 动态判定钩子。
@Mixin(ConfigurableBee.class)
public abstract class ConfigurableBeeMixin {
    // 为声明了 .passiveEffect(...) 的自定义/修改蜜蜂提供真实生效的被动药水光环
    @Inject(method = "getBeeEffect", at = @At("RETURN"), cancellable = true)
    private void productiveBeesJS$providePassiveEffect(CallbackInfoReturnable<BeeEffect> cir) {
        if (cir.getReturnValue() != null) {
            return;
        }
        ConfigurableBee self = (ConfigurableBee) (Object) this;
        BeeEffect custom = BeeDefinitionRegistry.buildPassiveBeeEffect(self.getBeeType());
        if (custom != null) {
            cir.setReturnValue(custom);
        }
    }

    @Inject(method = "isFlowerBlock", at = @At("RETURN"), cancellable = true)
    private void productiveBeesJS$extraFlowerBlock(BlockState flowerBlock, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() || flowerBlock.isAir()) {
            return;
        }
        ConfigurableBee self = (ConfigurableBee) (Object) this;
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
        ConfigurableBee self = (ConfigurableBee) (Object) this;
        String beeId = BeeIdUtil.getEntityBeeId(self);
        if (ProductiveBeesJSRegistry.matchesCustomFlowerItem(self.level().isClientSide(), beeId, flowerItem)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isFlowerValid(Lnet/minecraft/core/BlockPos;)Z", at = @At("RETURN"), cancellable = true)
    private void productiveBeesJS$extraEntityAndFlowerCheck(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (pos == null) {
            return;
        }
        ConfigurableBee self = (ConfigurableBee) (Object) this;
        boolean current = cir.getReturnValue();

        if (!current && self.level().isLoaded(pos)) {
            String beeId = BeeIdUtil.getEntityBeeId(self);
            boolean isClient = self.level().isClientSide();
            BlockEntity be = self.level().getBlockEntity(pos);
            if (be instanceof AmberBlockEntity amber) {
                Entity cached = amber.getCachedEntity();
                if (cached != null && ProductiveBeesJSRegistry.matchesCustomFlowerEntity(isClient, beeId, cached)) {
                    current = true;
                }
            } else {
                List<Entity> nearby = self.level().getEntities(
                        self,
                        new AABB(pos).inflate(1.0, 1.0, 1.0),
                        e -> ProductiveBeesJSRegistry.matchesCustomFlowerEntity(isClient, beeId, e)
                );
                if (!nearby.isEmpty()) {
                    current = true;
                }
            }
        }

        if (ProductiveBeesEvents.FLOWER_CHECK.hasListeners()) {
            current = ProductiveBeesRuntimeBridge.fireFlowerCheck(self.level(), self, pos, current);
        }
        if (current != cir.getReturnValue()) {
            cir.setReturnValue(current);
        }
    }
}
