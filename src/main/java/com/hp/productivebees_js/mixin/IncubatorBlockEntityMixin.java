package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.recipe.CustomIncubationRecipe;
import cy.jdkdigital.productivebees.common.block.entity.IncubatorBlockEntity;
import cy.jdkdigital.productivebees.common.recipe.TimedRecipeInterface;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 让 1.20.1 孵化器真正读取并执行自定义孵化器配方（productivebees_js:incubation），同时完整保留本体原有孵化功能。
@Mixin(IncubatorBlockEntity.class)
public abstract class IncubatorBlockEntityMixin {
    @Shadow(remap = false)
    public int recipeProgress;

    @Shadow(remap = false)
    public boolean isRunning;

    @Shadow(remap = false)
    private LazyOptional<IItemHandlerModifiable> inventoryHandler;

    @Shadow(remap = false)
    protected LazyOptional<IEnergyStorage> energyHandler;

    @Shadow(remap = false)
    protected abstract double getEnergyConsumptionModifier();

    @Shadow(remap = false)
    public abstract int getProcessingTime(TimedRecipeInterface recipe);

    @Unique
    private CustomIncubationRecipe productiveBeesJS$currentRecipe;

    @Inject(method = "getCurrentRecipe", at = @At("HEAD"), cancellable = true, remap = false)
    private void productiveBeesJS$getCurrentRecipe(CallbackInfoReturnable<TimedRecipeInterface> cir) {
        if (this.productiveBeesJS$currentRecipe != null) {
            cir.setReturnValue(this.productiveBeesJS$currentRecipe);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void productiveBeesJS$tickCustomRecipe(
            Level level,
            BlockPos pos,
            BlockState state,
            IncubatorBlockEntity blockEntity,
            CallbackInfo ci
    ) {
        IncubatorBlockEntityMixin self = (IncubatorBlockEntityMixin) (Object) blockEntity;
        IItemHandlerModifiable inv = self.inventoryHandler.orElse(null);
        IEnergyStorage energy = self.energyHandler.orElse(null);
        if (inv == null || energy == null) {
            return;
        }

        ItemStack inItem = inv.getStackInSlot(0);
        if (inItem.isEmpty()) {
            if (self.productiveBeesJS$currentRecipe != null) {
                blockEntity.recipeProgress = 0;
                blockEntity.isRunning = false;
                self.productiveBeesJS$currentRecipe = null;
            }
            return;
        }
        ItemStack catalystItem = inv.getStackInSlot(1);
        CustomIncubationRecipe recipe = CustomIncubationRecipe.findMatch(level, inItem, catalystItem);
        if (recipe == null) {
            if (self.productiveBeesJS$currentRecipe != null) {
                blockEntity.recipeProgress = 0;
                blockEntity.isRunning = false;
                self.productiveBeesJS$currentRecipe = null;
            }
            return;
        }

        self.productiveBeesJS$currentRecipe = recipe;
        ItemStack resultTemplate = recipe.output;
        ItemStack outItem = inv.getStackInSlot(2);
        boolean canFitOutput = !resultTemplate.isEmpty()
                && (outItem.isEmpty()
                || (ItemStack.isSameItemSameTags(outItem, resultTemplate)
                && outItem.getCount() + resultTemplate.getCount() <= outItem.getMaxStackSize()));
        int energyPerTick = (int) (recipe.getEnergyPerTick() * self.getEnergyConsumptionModifier());
        boolean hasEnoughEnergy = energyPerTick <= 0 || energy.getEnergyStored() >= energyPerTick;

        if (canFitOutput && hasEnoughEnergy) {
            blockEntity.isRunning = true;
            if (level instanceof ServerLevel && energyPerTick > 0) {
                energy.extractEnergy(energyPerTick, false);
            }
            int totalTime = blockEntity.getProcessingTime(recipe);
            if (blockEntity.recipeProgress >= totalTime) {
                if (level instanceof ServerLevel) {
                    ItemStack resultCopy = resultTemplate.copy();
                    if (outItem.isEmpty()) {
                        inv.setStackInSlot(2, resultCopy);
                    } else {
                        outItem.grow(resultCopy.getCount());
                    }
                    inItem.shrink(recipe.inputCount);
                    if (!recipe.catalyst.isEmpty() && recipe.catalystCount > 0) {
                        catalystItem.shrink(recipe.catalystCount);
                    }
                }
                blockEntity.recipeProgress = 0;
                blockEntity.setChanged();
            } else {
                blockEntity.recipeProgress = Math.min(totalTime, blockEntity.recipeProgress + 1);
            }
        } else {
            blockEntity.isRunning = false;
            if (!canFitOutput) {
                blockEntity.recipeProgress = 0;
            }
        }
        ci.cancel();
    }
}
