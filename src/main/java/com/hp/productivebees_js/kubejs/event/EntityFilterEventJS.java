package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeIdUtil;
import cy.jdkdigital.productivelib.event.AddEntityToFilterEvent;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

// 桥接 ProductiveLib 原生 AddEntityToFilterEvent：使用实体过滤升级卡右键生物时触发，可修改记录的键值或取消录入。
@Info("实体过滤升级卡右键生物录入过滤器时触发（可修改记录键或调用 event.cancel() 禁止录入）")
public class EntityFilterEventJS implements KubeEvent {
    private final AddEntityToFilterEvent nativeEvent;

    public EntityFilterEventJS(AddEntityToFilterEvent nativeEvent) {
        this.nativeEvent = nativeEvent;
    }

    @Info("获取当前维度 Level")
    public Level getLevel() {
        return nativeEvent.getLevel();
    }

    @Info("获取被右键的目标生物实体")
    public LivingEntity getEntity() {
        return nativeEvent.getEntity();
    }

    @Info("获取目标实体的蜜蜂或实体类型 ID")
    public String getEntityId() {
        return BeeIdUtil.getEntityBeeId(nativeEvent.getEntity());
    }

    @Info("获取即将写入过滤升级卡的资源键")
    public String getKey() {
        return nativeEvent.getKey().toString();
    }

    @Info("覆写即将写入过滤升级卡的资源键")
    public void setKey(String newKey) {
        nativeEvent.setKey(ResourceLocation.parse(newKey.trim()));
    }
}
