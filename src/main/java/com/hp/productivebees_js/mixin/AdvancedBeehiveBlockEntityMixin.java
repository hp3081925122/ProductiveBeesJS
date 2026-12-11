package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import cy.jdkdigital.productivebees.common.block.entity.AdvancedBeehiveBlockEntity;
import cy.jdkdigital.productivebees.util.BeeHelper;
import cy.jdkdigital.productivelib.common.block.entity.InventoryHandlerHelper;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

// 挂接高级蜂箱产出钩子（ProductiveBeesEvents.hiveProduce）与蜂箱基因采样升级钩子（ProductiveBeesEvents.geneExtract）。
@Mixin(AdvancedBeehiveBlockEntity.class)
public abstract class AdvancedBeehiveBlockEntityMixin {
    @Redirect(
            method = "beeReleasePostAction",
            at = @At(
                    value = "INVOKE",
                    target = "Lcy/jdkdigital/productivebees/util/BeeHelper;getBeeProduce(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/animal/bee/Bee;ZD)Ljava/util/List;"
            )
    )
    private List<ItemStack> productiveBeesJS$hookHiveProduce(
            Level level,
            Bee beeEntity,
            boolean hasCombBlockUpgrade,
            double upgradeMod,
            Level argLevel,
            Bee argBee,
            BlockState argState,
            BeehiveBlockEntity.BeeReleaseStatus argStatus
    ) {
        List<ItemStack> defaults = BeeHelper.getBeeProduce(level, beeEntity, hasCombBlockUpgrade, upgradeMod);
        if (!ProductiveBeesEvents.HIVE_PRODUCE.hasListeners()) {
            return defaults;
        }
        List<ItemStack> modified = ProductiveBeesRuntimeBridge.fireHiveProduce(
                level,
                (AdvancedBeehiveBlockEntity) (Object) this,
                argState,
                beeEntity,
                hasCombBlockUpgrade,
                upgradeMod,
                defaults
        );
        return modified != null ? modified : List.of();
    }

    @Redirect(
            method = "beeReleasePostAction",
            at = @At(
                    value = "INVOKE",
                    target = "Lcy/jdkdigital/productivelib/common/block/entity/InventoryHandlerHelper$BlockEntityItemStackHandler;addOutput(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"
            )
    )
    private ItemStack productiveBeesJS$hookHiveGeneSampler(
            InventoryHandlerHelper.BlockEntityItemStackHandler handler,
            ItemStack geneStack,
            Level argLevel,
            Bee argBee,
            BlockState argState,
            BeehiveBlockEntity.BeeReleaseStatus argStatus
    ) {
        if (!ProductiveBeesEvents.GENE_EXTRACT.hasListeners()) {
            return handler.addOutput(geneStack);
        }
        AdvancedBeehiveBlockEntity self = (AdvancedBeehiveBlockEntity) (Object) this;
        ProductiveBeesRuntimeBridge.GeneExtractHookResult result = ProductiveBeesRuntimeBridge.fireGeneExtract(
                argLevel,
                self.getBlockPos(),
                "hive_sampler",
                argBee,
                List.of(geneStack)
        );
        if (result.canceled() || result.outputs().isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack leftover = ItemStack.EMPTY;
        for (ItemStack out : result.outputs()) {
            if (!out.isEmpty()) {
                leftover = handler.addOutput(out.copy());
            }
        }
        return leftover;
    }
}
