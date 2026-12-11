package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeIdUtil;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// 基因提取统一钩子事件：涵盖装瓶机活塞压榨（bottler_squash）、离心机提取基因瓶（centrifuge_bottle）与蜂箱基因采样升级（hive_sampler）。
@Info("蜜蜂基因提取/采样时触发：source 为 bottler_squash / centrifuge_bottle / hive_sampler，可改写产物基因或 cancel()")
public class GeneExtractEventJS implements KubeEvent {
    private final Level level;
    private final BlockPos pos;
    private final String source;
    @Nullable
    private final Bee bee;
    private final List<ItemStack> outputs;

    public GeneExtractEventJS(
            Level level,
            BlockPos pos,
            String source,
            @Nullable Bee bee,
            List<ItemStack> outputs
    ) {
        this.level = level;
        this.pos = pos;
        this.source = source;
        this.bee = bee;
        this.outputs = new ArrayList<>(outputs);
    }

    @Info("获取当前维度 Level")
    public Level getLevel() {
        return level;
    }

    @Info("获取发生提取的方块坐标")
    public BlockPos getPos() {
        return pos;
    }

    @Info("获取提取来源（'bottler_squash' | 'centrifuge_bottle' | 'hive_sampler'）")
    public String getSource() {
        return source;
    }

    @Nullable
    @Info("获取源蜜蜂实体（离心机处理基因瓶时为 null）")
    public Bee getBee() {
        return bee;
    }

    @Nullable
    @Info("获取源蜜蜂规范化类型 ID（离心机处理基因瓶时为 null）")
    public String getBeeId() {
        return bee != null ? BeeIdUtil.getEntityBeeId(bee) : null;
    }

    @Info("获取当前待产出的基因或基因瓶物品列表")
    public List<ItemStack> getOutputs() {
        return outputs;
    }

    @Info("追加一项基因或额外物品产出")
    public void addOutput(ItemStack stack) {
        if (stack != null && !stack.isEmpty()) {
            outputs.add(stack.copy());
        }
    }

    @Info("清空当前待产出列表")
    public void clearOutputs() {
        outputs.clear();
    }

    @Info("用新的物品列表替换待产出列表")
    public void setOutputs(List<ItemStack> stacks) {
        outputs.clear();
        if (stacks != null) {
            for (ItemStack stack : stacks) {
                if (stack != null && !stack.isEmpty()) {
                    outputs.add(stack.copy());
                }
            }
        }
    }
}
