package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeIdUtil;
import cy.jdkdigital.productivebees.common.block.entity.AdvancedBeehiveBlockEntity;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.level.CachedLevelBlock;
import dev.latvian.mods.kubejs.level.LevelBlock;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

// 高级蜂箱结算蜜蜂产出时的可取消/可改写钩子事件。
@Info("高级蜂箱结算蜜蜂产出时触发：可增删改产出物品列表，或调用 event.cancel() 阻止本次产出")
public class HiveProduceEventJS implements KubeEvent {
    private final Level level;
    private final AdvancedBeehiveBlockEntity hive;
    private final BlockState state;
    private final Bee bee;
    private final boolean combBlockUpgrade;
    private final double upgradeModifier;
    private final List<ItemStack> outputs;

    public HiveProduceEventJS(
            Level level,
            AdvancedBeehiveBlockEntity hive,
            BlockState state,
            Bee bee,
            boolean combBlockUpgrade,
            double upgradeModifier,
            List<ItemStack> outputs
    ) {
        this.level = level;
        this.hive = hive;
        this.state = state;
        this.bee = bee;
        this.combBlockUpgrade = combBlockUpgrade;
        this.upgradeModifier = upgradeModifier;
        this.outputs = new ArrayList<>(outputs);
    }

    @Info("获取当前维度 Level")
    public Level getLevel() {
        return level;
    }

    @Info("获取当前维度 ID 字符串")
    public String getDimension() {
        return level.dimension().identifier().toString();
    }

    @Info("获取蜂箱方块实体")
    public AdvancedBeehiveBlockEntity getHive() {
        return hive;
    }

    @Info("获取蜂箱方块坐标")
    public BlockPos getPos() {
        return hive.getBlockPos();
    }

    @Info("获取蜂箱方块状态")
    public BlockState getState() {
        return state;
    }

    @Info("获取蜂箱的 KubeJS 方块包装对象")
    public LevelBlock getBlock() {
        return new CachedLevelBlock(level, hive.getBlockPos());
    }

    @Info("获取本次产蜜的蜜蜂实体")
    public Bee getBee() {
        return bee;
    }

    @Info("获取规范化蜜蜂类型 ID")
    public String getBeeId() {
        return BeeIdUtil.getEntityBeeId(bee);
    }

    @Info("当前蜂箱是否启用了蜜脾块产出升级")
    public boolean hasCombBlockUpgrade() {
        return combBlockUpgrade;
    }

    @Info("当前蜂箱是否处于模拟模式")
    public boolean isSimulated() {
        return hive.isSim();
    }

    @Info("获取蜂箱产能升级累计倍率")
    public double getUpgradeModifier() {
        return upgradeModifier;
    }

    @Info("获取当前待插入蜂箱的产出物品列表（可直接读取）")
    public List<ItemStack> getOutputs() {
        return outputs;
    }

    @Info("追加一项额外产出物品到本次产出列表")
    public void addOutput(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            outputs.add(stack.copy());
        }
    }

    @Info("清空本次产出列表")
    public void clearOutputs() {
        outputs.clear();
    }

    @Info("用新的物品列表替换本次全部产出")
    public void setOutputs(List<ItemStack> newOutputs) {
        outputs.clear();
        if (newOutputs != null) {
            for (ItemStack stack : newOutputs) {
                if (stack != null && !stack.isEmpty()) {
                    outputs.add(stack.copy());
                }
            }
        }
    }
}
