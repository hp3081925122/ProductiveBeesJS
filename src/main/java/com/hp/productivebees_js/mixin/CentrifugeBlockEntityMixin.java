package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import cy.jdkdigital.productivebees.ProductiveBeesConfig;
import cy.jdkdigital.productivebees.common.block.entity.CentrifugeBlockEntity;
import cy.jdkdigital.productivebees.common.item.Gene;
import cy.jdkdigital.productivebees.common.item.GeneBottle;
import cy.jdkdigital.productivebees.common.recipe.CentrifugeRecipe;
import cy.jdkdigital.productivebees.init.ModTags;
import cy.jdkdigital.productivebees.util.GeneGroup;
import cy.jdkdigital.productivelib.common.block.entity.InventoryHandlerHelper;
import cy.jdkdigital.productivelib.registry.LibItems;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

// 挂接离心机/电动离心机/加热离心机配方产出钩子（centrifugeComplete）与基因瓶提取钩子（geneExtract，适配 26.1.2）。
@Mixin(CentrifugeBlockEntity.class)
public abstract class CentrifugeBlockEntityMixin {
    @Shadow
    public FluidStacksResourceHandler fluidHandler;

    @Inject(
            method = "completeRecipeProcessing(Lnet/minecraft/world/item/crafting/RecipeHolder;Lcy/jdkdigital/productivelib/common/block/entity/InventoryHandlerHelper$BlockEntityItemStackHandler;Lnet/minecraft/util/RandomSource;ZI)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void productiveBeesJS$hookCentrifugeComplete(
            RecipeHolder<CentrifugeRecipe> recipe,
            InventoryHandlerHelper.BlockEntityItemStackHandler invHandler,
            RandomSource random,
            boolean stripWax,
            int productivityModifier,
            CallbackInfo ci
    ) {
        if (!ProductiveBeesEvents.CENTRIFUGE_COMPLETE.hasListeners()) {
            return;
        }
        CentrifugeBlockEntity self = (CentrifugeBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }

        ItemStack inputStack = invHandler.getStackInSlot(1);
        ItemStack inputSnapshot = inputStack.copy();
        double stabilityBonus = (double) (self.getUpgradeCount(LibItems.UPGRADE_STABILITY.get()) + 1)
                * ProductiveBeesConfig.UPGRADES.stabilityChanceIncrease.get();

        List<ItemStack> calculatedItems = new ArrayList<>();
        recipe.value().getRecipeOutputs().forEach((itemStack, recipeValues) -> {
            if (!(stripWax && itemStack.is(ModTags.Common.WAXES))
                    && (double) random.nextFloat() <= (double) recipeValues.chance() + stabilityBonus) {
                int count = Mth.nextInt(random, Mth.floor(recipeValues.min()), Mth.floor(recipeValues.max()));
                ItemStack output = itemStack.copy();
                output.setCount(count * productivityModifier);
                calculatedItems.add(output);
            }
        });

        FluidStack fluidOutput = recipe.value().getFluidOutputs().copy();
        if (!fluidOutput.isEmpty()) {
            fluidOutput.setAmount(fluidOutput.getAmount() * productivityModifier);
        }

        ProductiveBeesRuntimeBridge.CentrifugeHookResult result = ProductiveBeesRuntimeBridge.fireCentrifugeComplete(
                level,
                self,
                recipe.id().identifier(),
                inputSnapshot,
                productivityModifier,
                stripWax,
                calculatedItems,
                fluidOutput
        );
        if (!result.canceled()) {
            for (ItemStack out : result.items()) {
                if (!out.isEmpty()) {
                    invHandler.addOutput(out.copy());
                }
            }
            ItemStack remaining = inputStack.copy();
            remaining.shrink(productivityModifier);
            invHandler.setStackInSlot(1, remaining);
            if (!result.fluid().isEmpty()) {
                try (Transaction tx = Transaction.openRoot()) {
                    this.fluidHandler.insert(FluidResource.of(result.fluid()), result.fluid().getAmount(), tx);
                    tx.commit();
                }
            }
        }
        ci.cancel();
    }

    @Inject(method = "completeGeneProcessing", at = @At("HEAD"), cancellable = true)
    private void productiveBeesJS$hookCentrifugeGeneBottle(
            InventoryHandlerHelper.BlockEntityItemStackHandler invHandler,
            RandomSource random,
            CallbackInfo ci
    ) {
        if (!ProductiveBeesEvents.GENE_EXTRACT.hasListeners()) {
            return;
        }
        CentrifugeBlockEntity self = (CentrifugeBlockEntity) (Object) this;
        Level level = self.getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        ItemStack geneBottle = invHandler.getStackInSlot(1);
        List<GeneGroup> entityData = GeneBottle.getGenes(geneBottle);
        if (entityData.isEmpty()) {
            return;
        }
        double chance = ProductiveBeesConfig.BEE_ATTRIBUTES.geneExtractChance.get();
        List<ItemStack> defaults = new ArrayList<>();
        for (GeneGroup geneGroup : entityData) {
            if (random.nextDouble() <= chance) {
                defaults.add(Gene.getStack(geneGroup, 1));
            }
        }
        ProductiveBeesRuntimeBridge.GeneExtractHookResult result = ProductiveBeesRuntimeBridge.fireGeneExtract(
                level,
                self.getBlockPos(),
                "centrifuge_bottle",
                null,
                defaults
        );
        if (!result.canceled()) {
            for (ItemStack out : result.outputs()) {
                if (!out.isEmpty()) {
                    invHandler.addOutput(out.copy());
                }
            }
            ItemStack remaining = geneBottle.copy();
            remaining.shrink(1);
            invHandler.setStackInSlot(1, remaining);
        }
        ci.cancel();
    }
}
