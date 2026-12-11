package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeIdUtil;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.level.CachedLevelBlock;
import dev.latvian.mods.kubejs.level.LevelBlock;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

// 蜜蜂动态判定花朵位置是否合法的钩子事件（零监听器时完全跳过事件构造，零额外开销）。
@Info("蜜蜂检查某处花朵坐标是否合法时触发：调用 event.allow() 强制允许，event.deny() 强制拒绝，不调用则保持原判定")
public class FlowerCheckEventJS implements KubeEvent {
    private final Level level;
    private final Bee bee;
    private final BlockPos flowerPos;
    private final boolean defaultResult;
    private Boolean overrideResult = null;

    public FlowerCheckEventJS(Level level, Bee bee, BlockPos flowerPos, boolean defaultResult) {
        this.level = level;
        this.bee = bee;
        this.flowerPos = flowerPos;
        this.defaultResult = defaultResult;
    }

    @Info("获取当前维度 Level")
    public Level getLevel() {
        return level;
    }

    @Info("获取当前维度 ID 字符串")
    public String getDimension() {
        return level.dimension().identifier().toString();
    }

    @Info("获取正在寻花的蜜蜂实体")
    public Bee getBee() {
        return bee;
    }

    @Info("获取规范化蜜蜂类型 ID")
    public String getBeeId() {
        return BeeIdUtil.getEntityBeeId(bee);
    }

    @Info("获取待检查的花朵坐标")
    public BlockPos getFlowerPos() {
        return flowerPos;
    }

    @Info("获取待检查的方块状态")
    public BlockState getFlowerState() {
        return level.getBlockState(flowerPos);
    }

    @Info("获取待检查方块的 KubeJS 包装对象")
    public LevelBlock getFlowerBlock() {
        return new CachedLevelBlock(level, flowerPos);
    }

    @Info("获取本体（含额外花朵规则）原本的判定结果")
    public boolean getDefaultResult() {
        return defaultResult;
    }

    @Info("强制允许蜜蜂将此位置作为合法花朵")
    public void allow() {
        this.overrideResult = Boolean.TRUE;
    }

    @Info("强制拒绝蜜蜂将此位置作为合法花朵")
    public void deny() {
        this.overrideResult = Boolean.FALSE;
    }

    @Info("显式设置判定结果")
    public void setAllowed(boolean allowed) {
        this.overrideResult = allowed;
    }

    @HideFromJS
    public boolean resolveResult() {
        return overrideResult != null ? overrideResult : defaultResult;
    }
}
