package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeIdUtil;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.kubejs.level.BlockContainerJS;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

// 蜜蜂采蜜完成钩子事件（1.20.1 由 ProductiveBeeMixin.postPollinate 精准触发，支持 cancel()）。
@Info("蜜蜂完成采蜜时触发（可读取蜜蜂、花朵位置与方块，并编写自定义采蜜后逻辑）")
public class BeePollinationEventJS extends EventJS {
    private final Level level;
    private final Bee bee;
    @Nullable
    private final BlockPos flowerPos;

    public BeePollinationEventJS(Level level, Bee bee, @Nullable BlockPos flowerPos) {
        this.level = level;
        this.bee = bee;
        this.flowerPos = flowerPos;
    }

    @Info("获取当前维度 Level")
    public Level getLevel() {
        return level;
    }

    @Info("获取当前维度 ID 字符串")
    public String getDimension() {
        return level.dimension().location().toString();
    }

    @Info("获取采蜜的蜜蜂实体")
    public Bee getBee() {
        return bee;
    }

    @Info("获取规范化的蜜蜂类型 ID（如 'productivebees:diamond' 或 'minecraft:bee'）")
    public String getBeeId() {
        return BeeIdUtil.getEntityBeeId(bee);
    }

    @Nullable
    @Info("获取采蜜花朵的方块坐标")
    public BlockPos getFlowerPos() {
        return flowerPos;
    }

    @Nullable
    @Info("获取采蜜花朵的方块状态")
    public BlockState getFlowerState() {
        return flowerPos != null ? level.getBlockState(flowerPos) : null;
    }

    @Nullable
    @Info("获取采蜜花朵的 KubeJS 方块包装对象")
    public BlockContainerJS getFlowerBlock() {
        return flowerPos != null ? new BlockContainerJS(level, flowerPos) : null;
    }
}
