package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeIdUtil;
import cy.jdkdigital.productivelib.event.BeePollinationCompleteEvent;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.level.CachedLevelBlock;
import dev.latvian.mods.kubejs.level.LevelBlock;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

// 桥接 ProductiveLib 原生 BeePollinationCompleteEvent：蜜蜂完成采蜜时触发，可用于实现自定义采蜜后效果。
@Info("蜜蜂完成采蜜时触发（可读取蜜蜂、花朵位置与方块，并编写自定义采蜜后逻辑）")
public class BeePollinationEventJS implements KubeEvent {
    private final BeePollinationCompleteEvent nativeEvent;

    public BeePollinationEventJS(BeePollinationCompleteEvent nativeEvent) {
        this.nativeEvent = nativeEvent;
    }

    @Info("获取当前维度 Level")
    public Level getLevel() {
        return nativeEvent.getLevel();
    }

    @Info("获取当前维度 ID 字符串")
    public String getDimension() {
        return nativeEvent.getLevel().dimension().identifier().toString();
    }

    @Info("获取采蜜的蜜蜂实体")
    public Bee getBee() {
        return nativeEvent.getBee();
    }

    @Info("获取规范化的蜜蜂类型 ID（如 'productivebees:diamond' 或 'minecraft:bee'）")
    public String getBeeId() {
        return BeeIdUtil.getEntityBeeId(nativeEvent.getBee());
    }

    @Nullable
    @Info("获取采蜜花朵的方块坐标")
    public BlockPos getFlowerPos() {
        return nativeEvent.getBlockPos();
    }

    @Nullable
    @Info("获取采蜜花朵的方块状态")
    public BlockState getFlowerState() {
        BlockPos pos = nativeEvent.getBlockPos();
        return pos != null ? nativeEvent.getLevel().getBlockState(pos) : null;
    }

    @Nullable
    @Info("获取采蜜花朵的 KubeJS 方块包装对象")
    public LevelBlock getFlowerBlock() {
        BlockPos pos = nativeEvent.getBlockPos();
        return pos != null ? new CachedLevelBlock(nativeEvent.getLevel(), pos) : null;
    }
}
