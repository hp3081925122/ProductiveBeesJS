package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeIdUtil;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.bee.Bee;
import org.jspecify.annotations.Nullable;

// 蜜蜂交配繁殖（自然交配、蜂箱幼蜂升级或繁殖室）结算子代时的拦截与改写事件。
@Info("蜜蜂繁殖结算子代时触发：可 cancel() 阻止产出，或用 setOffspringBeeId(...) 动态替换子代蜜蜂类型")
public class BeeBreedingEventJS implements KubeEvent {
    private final ServerLevel level;
    private final Bee parent1;
    private final AgeableMob parent2;
    @Nullable
    private final Entity defaultOffspring;
    @Nullable
    private String overrideOffspringBeeId;
    private boolean overridden = false;

    public BeeBreedingEventJS(
            ServerLevel level,
            Bee parent1,
            AgeableMob parent2,
            @Nullable Entity defaultOffspring
    ) {
        this.level = level;
        this.parent1 = parent1;
        this.parent2 = parent2;
        this.defaultOffspring = defaultOffspring;
        this.overrideOffspringBeeId = defaultOffspring != null ? BeeIdUtil.getEntityBeeId(defaultOffspring) : null;
    }

    @Info("获取当前服务端维度")
    public ServerLevel getLevel() {
        return level;
    }

    @Info("获取亲本 1 蜜蜂实体")
    public Bee getParent1() {
        return parent1;
    }

    @Info("获取亲本 2 实体")
    public AgeableMob getParent2() {
        return parent2;
    }

    @Info("获取亲本 1 的规范化蜜蜂 ID")
    public String getParent1Id() {
        return BeeIdUtil.getEntityBeeId(parent1);
    }

    @Info("获取亲本 2 的规范化蜜蜂 ID")
    public String getParent2Id() {
        return BeeIdUtil.getEntityBeeId(parent2);
    }

    @Nullable
    @Info("获取当前计划产出的子代蜜蜂 ID")
    public String getOffspringBeeId() {
        return overrideOffspringBeeId;
    }

    @Nullable
    @Info("获取默认创建的子代实体实例（尚未改写前）")
    public Entity getDefaultOffspring() {
        return defaultOffspring;
    }

    @Info("覆写繁殖产出的子代蜜蜂 ID（简写自动补全 productivebees:）")
    public void setOffspringBeeId(@Nullable String beeId) {
        this.overridden = true;
        if (beeId == null || beeId.isBlank()) {
            this.overrideOffspringBeeId = null;
        } else {
            this.overrideOffspringBeeId = BeeIdUtil.normalizeBeeId(beeId).toString();
        }
    }

    @HideFromJS
    public boolean isOverridden() {
        return overridden;
    }
}
