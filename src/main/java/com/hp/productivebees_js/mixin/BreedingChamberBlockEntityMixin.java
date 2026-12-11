package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import cy.jdkdigital.productivebees.common.block.entity.BreedingChamberBlockEntity;
import cy.jdkdigital.productivebees.common.entity.bee.ConfigurableBee;
import cy.jdkdigital.productivebees.common.entity.bee.ProductiveBee;
import cy.jdkdigital.productivebees.common.item.BeeCage;
import cy.jdkdigital.productivebees.common.recipe.BeeBreedingRecipe;
import cy.jdkdigital.productivebees.compat.jei.ingredients.BeeIngredient;
import cy.jdkdigital.productivebees.util.BeeHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 让 1.20.1 繁殖室的繁殖产物也同步触发 ProductiveBeesEvents.beeBreeding 钩子，与自然交配和蜂箱幼蜂升级保持一致。
@Mixin(BreedingChamberBlockEntity.class)
public abstract class BreedingChamberBlockEntityMixin {
    @Shadow(remap = false)
    public BeeBreedingRecipe chosenRecipe;

    @Shadow(remap = false)
    protected abstract boolean canProcessInput(IItemHandlerModifiable invHandler, boolean firstRun);

    @Inject(method = "completeBreeding", at = @At("HEAD"), cancellable = true, remap = false)
    private void productiveBeesJS$hookBreedingChamber(IItemHandlerModifiable invHandler, CallbackInfoReturnable<Boolean> cir) {
        if (!ProductiveBeesEvents.BEE_BREEDING.hasListeners()) {
            return;
        }
        BreedingChamberBlockEntity self = (BreedingChamberBlockEntity) (Object) this;
        Level level = self.getLevel();
        ItemStack cage = invHandler.getStackInSlot(0);
        if (cage.isEmpty() || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.chosenRecipe == null || !invHandler.getStackInSlot(5).isEmpty()
                || !(cage.getItem() instanceof BeeCage) || !this.canProcessInput(invHandler, false)) {
            return;
        }

        if (this.chosenRecipe.offspring == null) {
            return;
        }
        BeeIngredient beeIngredient = this.chosenRecipe.offspring.get();
        if (beeIngredient == null) {
            return;
        }
        Entity defaultOffspring = beeIngredient.getBeeEntity().create(serverLevel);
        if (defaultOffspring instanceof ConfigurableBee configurableBee && beeIngredient.isConfigurable()) {
            configurableBee.setBeeType(beeIngredient.getBeeType().toString());
            configurableBee.setDefaultAttributes();
        }
        Bee bee1 = BeeCage.getEntityFromStack(invHandler.getStackInSlot(1), serverLevel, true);
        Bee bee2 = BeeCage.getEntityFromStack(invHandler.getStackInSlot(2), serverLevel, true);

        Entity finalOffspring = (bee1 != null && bee2 != null)
                ? ProductiveBeesRuntimeBridge.fireBeeBreeding(serverLevel, bee1, bee2, defaultOffspring)
                : defaultOffspring;

        if (!(finalOffspring instanceof Bee offspringBee)) {
            cir.setReturnValue(false);
            return;
        }
        if (offspringBee instanceof ProductiveBee pbOffspring && bee1 instanceof ProductiveBee pb1 && bee2 != null) {
            BeeHelper.setOffspringAttributes(pbOffspring, pb1, bee2);
        }
        offspringBee.setAge(-24000);
        ItemStack newCage = new ItemStack(cage.getItem());
        BeeCage.captureEntity(offspringBee, newCage);
        cage.shrink(1);
        invHandler.setStackInSlot(5, newCage);
        cir.setReturnValue(true);
    }
}
