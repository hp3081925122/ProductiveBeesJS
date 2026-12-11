package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import cy.jdkdigital.productivebees.common.block.entity.BottlerBlockEntity;
import cy.jdkdigital.productivebees.common.item.GeneBottle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

// 挂接 1.20.1 装瓶机活塞压榨蜜蜂提取基因瓶的 geneExtract 钩子（source = "bottler_squash"）。
@Mixin(BottlerBlockEntity.class)
public abstract class BottlerBlockEntityMixin {
    @Redirect(
            method = "lambda$tick$4",
            at = @At(
                    value = "INVOKE",
                    target = "Lcy/jdkdigital/productivebees/common/item/GeneBottle;getStack(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/item/ItemStack;"
            ),
            remap = false
    )
    private static ItemStack productiveBeesJS$hookBottlerGeneSquash(
            Entity entity,
            Bee argBee,
            Level level,
            BlockPos pos,
            IItemHandlerModifiable invHandler
    ) {
        ItemStack defaultBottle = GeneBottle.getStack(entity);
        if (defaultBottle.isEmpty() || !ProductiveBeesEvents.GENE_EXTRACT.hasListeners()) {
            return defaultBottle;
        }
        Bee bee = entity instanceof Bee b ? b : argBee;
        ProductiveBeesRuntimeBridge.GeneExtractHookResult result = ProductiveBeesRuntimeBridge.fireGeneExtract(
                level,
                pos,
                "bottler_squash",
                bee,
                List.of(defaultBottle)
        );
        if (result.canceled() || result.outputs().isEmpty()) {
            return ItemStack.EMPTY;
        }
        for (int i = 1; i < result.outputs().size(); i++) {
            ItemStack extra = result.outputs().get(i);
            if (!extra.isEmpty()) {
                ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, extra.copy());
                drop.setDefaultPickUpDelay();
                level.addFreshEntity(drop);
            }
        }
        return result.outputs().get(0).copy();
    }
}
