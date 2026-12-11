package com.hp.productivebees_js.kubejs.event;

import cy.jdkdigital.productivebees.common.block.entity.CentrifugeBlockEntity;
import cy.jdkdigital.productivebees.common.block.entity.HeatedCentrifugeBlockEntity;
import cy.jdkdigital.productivebees.common.block.entity.PoweredCentrifugeBlockEntity;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.level.CachedLevelBlock;
import dev.latvian.mods.kubejs.level.LevelBlock;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

// 离心机 / 电动离心机 / 加热离心机完成一次配方加工时的产出改写与拦截钩子事件。
@Info("离心机/电动离心机/加热离心机结算配方产出时触发：可增删改物品与流体产出，或 cancel() 跳过默认产出")
public class CentrifugeCompleteEventJS implements KubeEvent {
    private final Level level;
    private final CentrifugeBlockEntity centrifuge;
    private final ResourceLocation recipeId;
    private final ItemStack inputSnapshot;
    private final int batchMultiplier;
    private final boolean stripWax;
    private final List<ItemStack> itemOutputs;
    private FluidStack fluidOutput;

    public CentrifugeCompleteEventJS(
            Level level,
            CentrifugeBlockEntity centrifuge,
            ResourceLocation recipeId,
            ItemStack inputSnapshot,
            int batchMultiplier,
            boolean stripWax,
            List<ItemStack> itemOutputs,
            FluidStack fluidOutput
    ) {
        this.level = level;
        this.centrifuge = centrifuge;
        this.recipeId = recipeId;
        this.inputSnapshot = inputSnapshot;
        this.batchMultiplier = batchMultiplier;
        this.stripWax = stripWax;
        this.itemOutputs = new ArrayList<>(itemOutputs);
        this.fluidOutput = fluidOutput != null ? fluidOutput.copy() : FluidStack.EMPTY;
    }

    @Info("获取当前维度 Level")
    public Level getLevel() {
        return level;
    }

    @Info("获取离心机方块实体")
    public CentrifugeBlockEntity getCentrifuge() {
        return centrifuge;
    }

    @Info("获取离心机坐标")
    public BlockPos getPos() {
        return centrifuge.getBlockPos();
    }

    @Info("获取离心机的 KubeJS 方块包装对象")
    public LevelBlock getBlock() {
        return new CachedLevelBlock(level, centrifuge.getBlockPos());
    }

    @Info("是否为加热离心机")
    public boolean isHeated() {
        return centrifuge instanceof HeatedCentrifugeBlockEntity;
    }

    @Info("是否为电动或加热离心机")
    public boolean isPowered() {
        return centrifuge instanceof PoweredCentrifugeBlockEntity;
    }

    @Info("获取触发的离心配方 ID")
    public ResourceLocation getRecipeId() {
        return recipeId;
    }

    @Info("获取本次加工消耗前的输入物品快照")
    public ItemStack getInput() {
        return inputSnapshot;
    }

    @Info("获取本次实际并行处理的批量倍率（受输入数量与产能升级影响）")
    public int getBatchMultiplier() {
        return batchMultiplier;
    }

    @Info("当前离心机是否处于剔除蜂蜡模式（加热离心机为 true）")
    public boolean isStripWax() {
        return stripWax;
    }

    @Info("获取本次计算好的物品产出列表")
    public List<ItemStack> getItemOutputs() {
        return itemOutputs;
    }

    @Info("追加一项物品产出")
    public void addItemOutput(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            itemOutputs.add(stack.copy());
        }
    }

    @Info("清空物品产出列表")
    public void clearItemOutputs() {
        itemOutputs.clear();
    }

    @Info("替换物品产出列表")
    public void setItemOutputs(List<ItemStack> stacks) {
        itemOutputs.clear();
        if (stacks != null) {
            for (ItemStack stack : stacks) {
                if (stack != null && !stack.isEmpty()) {
                    itemOutputs.add(stack.copy());
                }
            }
        }
    }

    @Info("获取本次计算好的流体产出")
    public FluidStack getFluidOutput() {
        return fluidOutput;
    }

    @Info("替换本次流体产出（传 FluidStack.EMPTY 可取消流体产出）")
    public void setFluidOutput(FluidStack fluid) {
        this.fluidOutput = fluid != null ? fluid.copy() : FluidStack.EMPTY;
    }
}
