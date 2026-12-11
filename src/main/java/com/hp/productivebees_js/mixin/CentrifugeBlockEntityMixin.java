package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import com.mojang.datafixers.util.Pair;
import cy.jdkdigital.productivebees.ProductiveBeesConfig;
import cy.jdkdigital.productivebees.common.block.entity.CentrifugeBlockEntity;
import cy.jdkdigital.productivebees.common.item.Gene;
import cy.jdkdigital.productivebees.common.item.GeneBottle;
import cy.jdkdigital.productivebees.common.recipe.CentrifugeRecipe;
import cy.jdkdigital.productivebees.init.ModTags;
import cy.jdkdigital.productivebees.util.BeeAttribute;
import cy.jdkdigital.productivebees.util.BeeAttributes;
import cy.jdkdigital.productivelib.common.block.entity.InventoryHandlerHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

// 挂接 1.20.1 离心机/电动离心机/加热离心机配方产出钩子（centrifugeComplete）与基因瓶提取钩子（geneExtract）。
@Mixin(CentrifugeBlockEntity.class)
public abstract class CentrifugeBlockEntityMixin {
    @Shadow(remap = false)
    protected LazyOptional<IFluidHandler> fluidInventory;

    @Inject(
            method = "completeRecipeProcessing(Lcy/jdkdigital/productivebees/common/recipe/CentrifugeRecipe;Lnet/minecraftforge/items/IItemHandlerModifiable;Lnet/minecraft/util/RandomSource;Z)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void productiveBeesJS$hookCentrifugeComplete(
            CentrifugeRecipe recipe,
            IItemHandlerModifiable invHandler,
            RandomSource random,
            boolean stripWax,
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

        List<ItemStack> calculatedItems = new ArrayList<>();
        recipe.getRecipeOutputs().forEach((itemStack, recipeValues) -> {
            if (!(stripWax && itemStack.is(ModTags.Forge.WAX))
                    && random.nextInt(100) <= recipeValues.get(2).getAsInt()) {
                int count = Mth.nextInt(random, recipeValues.get(0).getAsInt(), recipeValues.get(1).getAsInt());
                ItemStack output = itemStack.copy();
                output.setCount(count);
                calculatedItems.add(output);
            }
        });

        FluidStack fluidOutput = FluidStack.EMPTY;
        Pair<Fluid, Integer> fluidPair = recipe.getFluidOutputs();
        if (fluidPair != null && fluidPair.getFirst() != null && fluidPair.getFirst() != Fluids.EMPTY && fluidPair.getSecond() > 0) {
            fluidOutput = new FluidStack(fluidPair.getFirst(), fluidPair.getSecond());
        }

        ProductiveBeesRuntimeBridge.CentrifugeHookResult result = ProductiveBeesRuntimeBridge.fireCentrifugeComplete(
                level,
                self,
                recipe.getId(),
                inputSnapshot,
                1,
                stripWax,
                calculatedItems,
                fluidOutput
        );
        if (!result.canceled()) {
            if (invHandler instanceof InventoryHandlerHelper.BlockEntityItemStackHandler itemHandler) {
                for (ItemStack out : result.items()) {
                    if (!out.isEmpty()) {
                        itemHandler.addOutput(out.copy());
                    }
                }
            }
            inputStack.shrink(1);
            if (!result.fluid().isEmpty()) {
                FluidStack toFill = result.fluid().copy();
                this.fluidInventory.ifPresent(fh -> fh.fill(toFill, IFluidHandler.FluidAction.EXECUTE));
            }
        }
        ci.cancel();
    }

    @Inject(method = "completeGeneProcessing", at = @At("HEAD"), cancellable = true, remap = false)
    private void productiveBeesJS$hookCentrifugeGeneBottle(
            IItemHandlerModifiable invHandler,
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
        CompoundTag entityData = GeneBottle.getGenes(geneBottle);
        if (entityData == null || entityData.isEmpty()) {
            return;
        }
        double chance = ProductiveBeesConfig.BEE_ATTRIBUTES.geneExtractChance.get();
        List<ItemStack> defaults = new ArrayList<>();
        for (String attrName : BeeAttributes.attributeList()) {
            if (random.nextDouble() <= chance && entityData.contains("bee_" + attrName)) {
                BeeAttribute<Integer> attr = BeeAttributes.getAttributeByName(attrName);
                if (attr != null) {
                    int val = entityData.getInt("bee_" + attrName);
                    int purity = Mth.nextInt(random, 1, 20);
                    defaults.add(Gene.getStack(attr, val, 1, purity));
                }
            }
        }
        if (entityData.contains("type") && random.nextDouble() <= chance) {
            defaults.add(Gene.getStack(entityData.getString("type"), Mth.nextInt(random, 1, 20)));
        }

        ProductiveBeesRuntimeBridge.GeneExtractHookResult result = ProductiveBeesRuntimeBridge.fireGeneExtract(
                level,
                self.getBlockPos(),
                "centrifuge_bottle",
                null,
                defaults
        );
        if (!result.canceled()) {
            if (invHandler instanceof InventoryHandlerHelper.BlockEntityItemStackHandler itemHandler) {
                for (ItemStack out : result.outputs()) {
                    if (!out.isEmpty()) {
                        itemHandler.addOutput(out.copy());
                    }
                }
            }
            invHandler.getStackInSlot(1).shrink(1);
        }
        ci.cancel();
    }
}
