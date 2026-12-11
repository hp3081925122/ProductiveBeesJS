package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeIdUtil;
import cy.jdkdigital.productivebees.common.block.entity.AdvancedBeehiveBlockEntity;
import cy.jdkdigital.productivelib.event.BeeReleaseEvent;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.level.CachedLevelBlock;
import dev.latvian.mods.kubejs.level.LevelBlock;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// 桥接 ProductiveLib 原生 BeeReleaseEvent：蜜蜂从蜂箱/独居巢释放（含模拟模式）时触发，支持 cancel() 跳过默认出巢后处理。
@Info("蜜蜂从高级蜂箱或独居巢释放时触发（支持 event.cancel() 阻止默认出巢后处理）")
public class BeeReleaseEventJS implements KubeEvent {
    private final BeeReleaseEvent nativeEvent;

    public BeeReleaseEventJS(BeeReleaseEvent nativeEvent) {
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

    @Info("获取释放出的蜜蜂实体")
    public Bee getBee() {
        return nativeEvent.getBee();
    }

    @Info("获取规范化蜜蜂类型 ID")
    public String getBeeId() {
        return BeeIdUtil.getEntityBeeId(nativeEvent.getBee());
    }

    @Info("获取蜂箱方块实体")
    public BlockEntity getHiveBlockEntity() {
        return nativeEvent.getBlockEntity();
    }

    @Info("获取蜂箱方块坐标")
    public BlockPos getPos() {
        return nativeEvent.getBlockEntity().getBlockPos();
    }

    @Info("获取蜂箱方块状态")
    public BlockState getState() {
        return nativeEvent.getState();
    }

    @Info("获取蜂箱的 KubeJS 方块包装对象")
    public LevelBlock getBlock() {
        return new CachedLevelBlock(nativeEvent.getLevel(), nativeEvent.getBlockEntity().getBlockPos());
    }

    @Info("获取蜜蜂释放状态名称（HONEY_DELIVERED / BEE_RELEASED / EMERGENCY）")
    public String getReleaseStatus() {
        return nativeEvent.getBeeState().name();
    }

    @Info("本次释放是否为已采蜜交付状态")
    public boolean isHoneyDelivered() {
        return nativeEvent.getBeeState() == BeehiveBlockEntity.BeeReleaseStatus.HONEY_DELIVERED;
    }

    @Info("当前高级蜂箱是否处于模拟模式（安装了模拟升级或高级产能升级）")
    public boolean isSimulated() {
        return nativeEvent.getBlockEntity() instanceof AdvancedBeehiveBlockEntity hive && hive.isSim();
    }
}
