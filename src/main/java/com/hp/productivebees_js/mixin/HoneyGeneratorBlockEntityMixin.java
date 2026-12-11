package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.core.GeneratorFuelRule;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import cy.jdkdigital.productivebees.ProductiveBeesConfig;
import cy.jdkdigital.productivebees.common.block.entity.HoneyGeneratorBlockEntity;
import cy.jdkdigital.productivelib.common.block.entity.FluidTankBlockEntity;
import cy.jdkdigital.productivelib.common.block.entity.InventoryHandlerHelper;
import cy.jdkdigital.productivelib.registry.LibItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 扩展蜂蜜发电机支持热重载自定义流体燃料（自定义发电/耗液速率）与自定义物品转液体燃料，并支持关闭本体默认蜂蜜/默认容器转化（适配 26.1.2 Transfer API）。
@Mixin(HoneyGeneratorBlockEntity.class)
public abstract class HoneyGeneratorBlockEntityMixin {
    @Shadow
    protected int tickCounter;

    @Shadow
    public boolean hasLoaded;

    @Shadow
    public InventoryHandlerHelper.BlockEntityItemStackHandler inventoryHandler;

    @Shadow
    public FluidStacksResourceHandler fluidHandler;

    @Shadow
    public SimpleEnergyHandler energyHandler;

    @Shadow
    protected abstract void setOn(boolean on);

    @Shadow
    public abstract void sendOutPower(int modifier);

    @Shadow
    public abstract void refreshConnectedTileEntityCache();

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private static void productiveBeesJS$tickCustomFluidFuel(
            Level level,
            BlockPos pos,
            BlockState state,
            HoneyGeneratorBlockEntity blockEntity,
            CallbackInfo ci
    ) {
        FluidResource currentRes = blockEntity.fluidHandler.getResource(0);
        int currentAmount = blockEntity.fluidHandler.getAmountAsInt(0);
        FluidStack currentFluid = currentRes.isEmpty() || currentAmount <= 0 ? FluidStack.EMPTY : currentRes.toStack(currentAmount);
        boolean isClient = level.isClientSide();
        GeneratorFuelRule.FluidFuel customFuel = ProductiveBeesJSRegistry.matchGeneratorFluidFuel(isClient, currentFluid);
        boolean disableDefaultHoney = ProductiveBeesJSRegistry.getEffectiveSnapshot(isClient).disableDefaultGeneratorHoney();

        if (customFuel == null && !disableDefaultHoney) {
            return;
        }

        HoneyGeneratorBlockEntityMixin self = (HoneyGeneratorBlockEntityMixin) (Object) blockEntity;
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
                double consumeModifier = 1.0 + blockEntity.getUpgradeCount(LibItems.UPGRADE_PRODUCTIVITY.get());
                double speedModifier = 1.0 + ProductiveBeesConfig.UPGRADES.timeBonus.get()
                        * (blockEntity.getUpgradeCount(LibItems.UPGRADE_TIME_2.get()) * 2 + blockEntity.getUpgradeCount(LibItems.UPGRADE_TIME.get()));
                int inputPowerAmount = (int) ((double) (basePower * tickRate) * speedModifier);
                int fluidConsumeAmount = Math.max(1, (int) ((double) (baseFluid * tickRate) * speedModifier / consumeModifier));

                if (currentAmount >= fluidConsumeAmount) {
                    boolean generated = false;
                    try (Transaction tx = Transaction.openRoot()) {
                        int accepted = blockEntity.energyHandler.insert(inputPowerAmount, tx);
                        if (accepted > 0) {
                            int drained = blockEntity.fluidHandler.extract(0, currentRes, fluidConsumeAmount, tx);
                            if (drained >= fluidConsumeAmount) {
                                tx.commit();
                                generated = true;
                            }
                        }
                    }
                    self.setOn(generated);
                } else {
                    self.setOn(false);
                }
            } else {
                // 默认蜂蜜已被禁用且当前流体未匹配自定义规则
                self.setOn(false);
            }
            blockEntity.sendOutPower(tickRate);
        }
        FluidTankBlockEntity.tick(level, pos, state, blockEntity);
        ci.cancel();
    }

    @Inject(method = "tickFluidTank", at = @At("HEAD"), cancellable = true)
    private void productiveBeesJS$tickCustomItemFuel(
            Level level,
            BlockPos pos,
            BlockState state,
            FluidTankBlockEntity blockEntity,
            CallbackInfo ci
    ) {
        ItemStack invItem = this.inventoryHandler.getStackInSlot(0);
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
            FluidResource fluidRes = FluidResource.of(fluid);
            int fluidSpace = this.fluidHandler.getCapacityAsInt(0, fluidRes) - this.fluidHandler.getAmountAsInt(0);
            if (rule.fluidAmount() > fluidSpace) {
                ci.cancel();
                return;
            }
            ItemStack remainder = rule.createRemainderStack();
            ItemStack outputInvItem = this.inventoryHandler.getStackInSlot(1);
            if (!remainder.isEmpty() && !outputInvItem.isEmpty()) {
                if (!ItemStack.isSameItemSameComponents(outputInvItem, remainder)
                        || outputInvItem.getCount() + remainder.getCount() > outputInvItem.getMaxStackSize()) {
                    ci.cancel();
                    return;
                }
            }
            boolean filled = false;
            try (Transaction tx = Transaction.openRoot()) {
                int inserted = this.fluidHandler.insert(0, fluidRes, rule.fluidAmount(), tx);
                if (inserted >= rule.fluidAmount()) {
                    tx.commit();
                    filled = true;
                }
            }
            if (!filled) {
                ci.cancel();
                return;
            }
            ItemStack nextIn = invItem.copy();
            nextIn.shrink(1);
            this.inventoryHandler.setStackInSlot(0, nextIn);
            if (!remainder.isEmpty()) {
                if (outputInvItem.isEmpty()) {
                    this.inventoryHandler.setStackInSlot(1, remainder);
                } else {
                    ItemStack merged = outputInvItem.copy();
                    merged.grow(remainder.getCount());
                    this.inventoryHandler.setStackInSlot(1, merged);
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
