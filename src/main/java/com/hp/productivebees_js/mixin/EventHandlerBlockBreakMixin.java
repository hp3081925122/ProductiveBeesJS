package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import cy.jdkdigital.productivebees.event.EventHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 允许脚本单独关闭 Productive Bees 原版破坏可可豆出糖袋蜂 / 破坏幽暗瓜出乌瑟蜂的内置行为。
@Mixin(EventHandler.class)
public abstract class EventHandlerBlockBreakMixin {
    @Inject(method = "blockBreakSpawn", at = @At("HEAD"), cancellable = true)
    private static void productiveBeesJS$checkDisableDefaultBreakSpawns(BreakBlockEvent event, CallbackInfo ci) {
        ProductiveBeesJSRegistry.Snapshot snapshot = ProductiveBeesJSRegistry.getServerSnapshot();
        if (!snapshot.disableDefaultSugarbagBreakSpawn() && !snapshot.disableDefaultUthericBreakSpawn()) {
            return;
        }
        Block block = event.getState().getBlock();
        if (snapshot.disableDefaultSugarbagBreakSpawn() && block == Blocks.COCOA) {
            ci.cancel();
            return;
        }
        if (snapshot.disableDefaultUthericBreakSpawn()
                && "undergarden:gloomgourd".equals(BuiltInRegistries.BLOCK.getKey(block).toString())) {
            ci.cancel();
        }
    }
}
