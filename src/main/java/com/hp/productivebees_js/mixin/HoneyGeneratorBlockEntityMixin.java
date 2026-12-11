package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.core.GeneratorFuelRule;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import cy.jdkdigital.productivebees.ProductiveBeesConfig;
import cy.jdkdigital.productivebees.common.block.entity.FluidTankBlockEntity;
import cy.jdkdigital.productivebees.common.block.entity.HoneyGeneratorBlockEntity;
import cy.jdkdigital.productivebees.init.ModItems;
import cy.jdkdigital.productivebees.init.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 扩展 1.20.1 蜂蜜发电机支持热重载自定义流体燃料（自定义发电/耗液速率）与自定义物品转液体燃料，并支持关闭本体默认蜂蜜/默认容器转化。
@Mixin(HoneyGeneratorBlockEntity.class)
public abstract class HoneyGeneratorBlockEntityMixin {
    @Shadow(remap = false)
    protected int tickCounter;

    @Shadow(remap = false)
    public boolean hasLoaded;

    @Shadow(remap = false)
    private LazyOptional<IItemHandlerModifiable> inventoryHandler;

    @Shadow(remap = false)
    protected LazyOptional<IFluidHandler> fluidInventory;

    @Shadow(remap = false)
    protected LazyOptional<IEnergyStorage> energyHandler;

    @Shadow(remap = false)
    protected abstract void setOn(boolean on);

    @Shadow(remap = false)
    public abstract void sendOutPower(int modifier);

    @Shadow(remap = false)
    public abstract void refreshConnectedTileEntityCache();

    // 拦截蜂蜜发电机储罐的流体合法性校验 lambda
    @Inject(method = "lambda$new$1", at = @At("HEAD"), cancellable = true, remap = false)
    private static void productiveBeesJS$overrideFluidValidator(FluidStack fluidStack, CallbackInfoReturnable<Boolean> cir) {
        if (fluidStack == null || fluidStack.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        if (ProductiveBeesJSRegistry.matchGeneratorFluidFuel(false, fluidStack) != null
                || ProductiveBeesJSRegistry.matchGeneratorFluidFuel(true, fluidStack) != null) {
            cir.setReturnValue(true);
            return;
        }
        if (ProductiveBeesJSRegistry.getServerSnapshot().disableDefaultGeneratorHoney()) {
            cir.setReturnValue(false);
            return;
        }
        cir.setReturnValue(fluidStack.getFluid().is(ModTags.HONEY));
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void productiveBeesJS$tickCustomFluidFuel(
            Level level,
            BlockPos pos,
            BlockState state,
            HoneyGeneratorBlockEntity blockEntity,
            CallbackInfo ci
    ) {
        HoneyGeneratorBlockEntityMixin self = (HoneyGeneratorBlockEntityMixin) (Object) blockEntity;
        IFluidHandler fluidHandler = self.fluidInventory.orElse(null);
        IEnergyStorage energyStorage = self.energyHandler.orElse(null);
        if (fluidHandler == null || energyStorage == null) {
            return;
        }

        FluidStack currentFluid = fluidHandler.getFluidInTank(0);
        boolean isClient = level.isClientSide();
        GeneratorFuelRule.FluidFuel customFuel = ProductiveBeesJSRegistry.matchGeneratorFluidFuel(isClient, currentFluid);
        boolean disableDefaultHoney = ProductiveBeesJSRegistry.getEffectiveSnapshot(isClient).disableDefaultGeneratorHoney();

        if (customFuel == null && !disableDefaultHoney) {
            return;
        }

        int tickRate = 10;
        if (!blockEntity.hasLoaded) {
            blockEntity.refreshConnectedTileEntityCache();
            blockEntity.hasLoaded = true;
        }
        if (++self.tickCounter % tickRate == 0) {
            if (customFuel != null) {
                int basePower = customFuel.energyPerTick() > 0
                        ? customFuel.energyPerTick()
                        : ProductiveBeesConfig.GENERAL.generatorPowerGen.get();
                int baseFluid = customFuel.fluidPerTick() > 0
                        ? customFuel.fluidPerTick()
                        : ProductiveBeesConfig.GENERAL.generatorHoneyUse.get();
                double consumeModifier = 1.0 + blockEntity.getUpgradeCount(ModItems.UPGRADE_PRODUCTIVITY.get());
                double speedModifier = 1.0 + ProductiveBeesConfig.UPGRADES.timeBonus.get()
                        * blockEntity.getUpgradeCount(ModItems.UPGRADE_TIME.get());
                int inputPowerAmount = (int) ((double) (basePower * tickRate) * speedModifier);
                int fluidConsumeAmount = Math.max(1, (int) ((double) (baseFluid * tickRate) * speedModifier / consumeModifier));

                if (currentFluid.getAmount() >= fluidConsumeAmount && energyStorage.receiveEnergy(inputPowerAmount, true) > 0) {
                    energyStorage.receiveEnergy(inputPowerAmount, false);
                    fluidHandler.drain(fluidConsumeAmount, IFluidHandler.FluidAction.EXECUTE);
                    self.setOn(true);
                } else {
                    self.setOn(false);
                }
            } else {
                self.setOn(false);
            }
            blockEntity.sendOutPower(tickRate);
        }
        FluidTankBlockEntity.tick(level, pos, state, blockEntity);
        ci.cancel();
    }

    @Inject(method = "tickFluidTank", at = @At("HEAD"), cancellable = true, remap = false)
    private void productiveBeesJS$tickCustomItemFuel(
            Level level,
            BlockPos pos,
            BlockState state,
            FluidTankBlockEntity blockEntity,
            CallbackInfo ci
    ) {
        IItemHandlerModifiable inv = this.inventoryHandler.orElse(null);
        IFluidHandler fluidHandler = this.fluidInventory.orElse(null);
        if (inv == null || fluidHandler == null) {
            return;
        }
        ItemStack invItem = inv.getStackInSlot(0);
        if (invItem.isEmpty()) {
            return;
        }
        boolean isClient = level.isClientSide();
        GeneratorFuelRule.ItemFuel rule = ProductiveBeesJSRegistry.matchGeneratorItemFuel(isClient, invItem);
        if (rule != null) {
            Fluid fluid = rule.resolveFluid();
            if (fluid == null) {
                ci.cancel();
                return;
            }
            int fluidSpace = fluidHandler.getTankCapacity(0) - fluidHandler.getFluidInTank(0).getAmount();
            FluidStack toFill = new FluidStack(fluid, rule.fluidAmount());
            if (rule.fluidAmount() > fluidSpace || fluidHandler.fill(toFill, IFluidHandler.FluidAction.SIMULATE) < rule.fluidAmount()) {
                ci.cancel();
                return;
            }
            ItemStack remainder = rule.createRemainderStack();
            ItemStack outputInvItem = inv.getStackInSlot(1);
            if (!remainder.isEmpty() && !outputInvItem.isEmpty()) {
                if (!ItemStack.isSameItemSameTags(outputInvItem, remainder)
                        || outputInvItem.getCount() + remainder.getCount() > outputInvItem.getMaxStackSize()) {
                    ci.cancel();
                    return;
                }
            }
            fluidHandler.fill(toFill, IFluidHandler.FluidAction.EXECUTE);
            invItem.shrink(1);
            if (!remainder.isEmpty()) {
                if (outputInvItem.isEmpty()) {
                    inv.setStackInSlot(1, remainder);
                } else {
                    outputInvItem.grow(remainder.getCount());
                }
            }
            ci.cancel();
            return;
        }

        if (ProductiveBeesJSRegistry.getEffectiveSnapshot(isClient).disableDefaultGeneratorItems()) {
            ci.cancel();
        }
    }
}
