package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeIdUtil;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

// 实体过滤升级卡右键生物录入过滤器时触发（1.20.1 由 FilterUpgradeItemMixin 精准补齐）。
@Info("实体过滤升级卡右键生物录入过滤器时触发（可修改记录键或调用 event.cancel() 禁止录入）")
public class EntityFilterEventJS extends EventJS {
    private final Level level;
    private final LivingEntity entity;
    private String key;

    public EntityFilterEventJS(Level level, LivingEntity entity, String initialKey) {
        this.level = level;
        this.entity = entity;
        this.key = initialKey;
    }

    @Info("获取当前维度 Level")
    public Level getLevel() {
        return level;
    }

    @Info("获取被右键的目标生物实体")
    public LivingEntity getEntity() {
        return entity;
    }

    @Info("获取目标实体的蜜蜂或实体类型 ID")
    public String getEntityId() {
        return BeeIdUtil.getEntityBeeId(entity);
    }

    @Info("获取即将写入过滤升级卡的资源键")
    public String getKey() {
        return key;
    }

    @Info("覆写即将写入过滤升级卡的资源键")
    public void setKey(String newKey) {
        if (newKey != null && !newKey.isBlank()) {
            this.key = BeeIdUtil.normalizeBeeId(newKey).toString();
        }
    }
}
