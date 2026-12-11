package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.recipe.CustomIncubationRecipe;
import cy.jdkdigital.productivebees.common.block.entity.IncubatorBlockEntity;
import cy.jdkdigital.productivebees.common.recipe.TimedRecipeInterface;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 让孵化器真正读取并执行自定义孵化器配方（productivebees_js:incubation），同时完整保留本体原有孵化功能。
@Mixin(IncubatorBlockEntity.class)
public abstract class IncubatorBlockEntityMixin {
    @Shadow
    public int recipeProgress;

    @Shadow
    public boolean isRunning;

    @Shadow
    public IItemHandlerModifiable inventoryHandler;

    @Shadow
    public EnergyStorage energyHandler;

    @Shadow
    protected abstract double getEnergyConsumptionModifier();

    @Shadow
    public abstract int getProcessingTime(RecipeHolder<? extends TimedRecipeInterface> recipe);

    @Unique
    private RecipeHolder<CustomIncubationRecipe> productiveBeesJS$currentRecipe;

    @Inject(method = "getCurrentRecipe", at = @At("HEAD"), cancellable = true)
    private void productiveBeesJS$getCurrentRecipe(CallbackInfoReturnable<RecipeHolder<? extends TimedRecipeInterface>> cir) {
        if (this.productiveBeesJS$currentRecipe != null) {
            cir.setReturnValue(this.productiveBeesJS$currentRecipe);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private static void productiveBeesJS$tickCustomRecipe(
            Level level,
            BlockPos pos,
            BlockState state,
            IncubatorBlockEntity blockEntity,
            CallbackInfo ci
    ) {
        IncubatorBlockEntityMixin self = (IncubatorBlockEntityMixin) (Object) blockEntity;
        ItemStack inItem = blockEntity.inventoryHandler.getStackInSlot(0);
        if (inItem.isEmpty()) {
            if (self.productiveBeesJS$currentRecipe != null) {
                blockEntity.recipeProgress = 0;
                blockEntity.isRunning = false;
                self.productiveBeesJS$currentRecipe = null;
            }
            return;
        }
        ItemStack catalystItem = blockEntity.inventoryHandler.getStackInSlot(1);
        RecipeHolder<CustomIncubationRecipe> match = CustomIncubationRecipe.findMatch(level, inItem, catalystItem);
        if (match == null) {
            if (self.productiveBeesJS$currentRecipe != null) {
                blockEntity.recipeProgress = 0;
                blockEntity.isRunning = false;
                self.productiveBeesJS$currentRecipe = null;
            }
            return;
        }

        self.productiveBeesJS$currentRecipe = match;
        CustomIncubationRecipe recipe = match.value();
        ItemStack resultTemplate = recipe.output;
        ItemStack outItem = blockEntity.inventoryHandler.getStackInSlot(2);
        boolean canFitOutput = !resultTemplate.isEmpty()
                && (outItem.isEmpty()
                || (ItemStack.isSameItemSameComponents(outItem, resultTemplate)
                && outItem.getCount() + resultTemplate.getCount() <= outItem.getMaxStackSize()));
        int energyPerTick = (int) (recipe.getEnergyPerTick() * self.getEnergyConsumptionModifier());
        boolean hasEnoughEnergy = energyPerTick <= 0 || blockEntity.energyHandler.getEnergyStored() >= energyPerTick;

        if (canFitOutput && hasEnoughEnergy) {
            blockEntity.isRunning = true;
            if (level instanceof ServerLevel && energyPerTick > 0) {
                blockEntity.energyHandler.extractEnergy(energyPerTick, false);
            }
            int totalTime = blockEntity.getProcessingTime(match);
            if (blockEntity.recipeProgress >= totalTime) {
                if (level instanceof ServerLevel) {
                    ItemStack resultCopy = resultTemplate.copy();
                    if (outItem.isEmpty()) {
                        blockEntity.inventoryHandler.setStackInSlot(2, resultCopy);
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
