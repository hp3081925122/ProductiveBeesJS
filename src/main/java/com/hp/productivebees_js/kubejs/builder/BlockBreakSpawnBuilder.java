package com.hp.productivebees_js.kubejs.builder;

import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.core.BlockBreakSpawnRule;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.rhino.util.HideFromJS;
import dev.latvian.mods.rhino.util.ReturnsSelf;

import java.util.LinkedHashMap;
import java.util.Map;

// 破坏方块生成蜜蜂规则的链式构建器。
@ReturnsSelf
@Info("方块破坏生成蜜蜂规则的链式构建器")
public class BlockBreakSpawnBuilder {
    private final String id;
    private final String blockOrTag;
    private final String beeId;
    private final Map<String, String> requiredProperties = new LinkedHashMap<>();
    private int minCount = 1;
    private int maxCount = 1;
    private float chance = 0.05f;
    private boolean angry = false;
    private boolean ignoreCreative = true;
    private boolean requireNoSilkTouch = false;

    @HideFromJS
    public BlockBreakSpawnBuilder(String id, String blockOrTag, String beeId) {
        this.id = id;
        this.blockOrTag = blockOrTag.trim();
        this.beeId = BeeIdUtil.normalizeBeeId(beeId).toString();
    }

    @Info("限定破坏的方块必须满足指定方块状态属性（例如 'age', '2'）")
    public BlockBreakSpawnBuilder blockProperty(String propertyName, String expectedValue) {
        requiredProperties.put(propertyName.trim(), expectedValue.trim());
        return this;
    }

    @Info("设置触发生成时的蜜蜂固定数量")
    public BlockBreakSpawnBuilder count(int count) {
        int clamped = Math.max(1, count);
        this.minCount = clamped;
        this.maxCount = clamped;
        return this;
    }

    @Info("设置触发生成时的蜜蜂数量区间 [min, max]")
    public BlockBreakSpawnBuilder count(int min, int max) {
        this.minCount = Math.max(1, min);
        this.maxCount = Math.max(this.minCount, max);
        return this;
    }

    @Info("设置触发概率（0.0 ~ 1.0，默认 0.05）")
    public BlockBreakSpawnBuilder chance(float chance) {
        this.chance = Math.max(0.0f, Math.min(1.0f, chance));
        return this;
    }

    @Info("设置生成的蜜蜂是否立刻仇恨破坏方块的玩家（默认 false）")
    public BlockBreakSpawnBuilder angry(boolean angry) {
        this.angry = angry;
        return this;
    }

    @Info("设置是否在创造模式下忽略触发（默认 true）")
    public BlockBreakSpawnBuilder ignoreCreative(boolean ignoreCreative) {
        this.ignoreCreative = ignoreCreative;
        return this;
    }

    @Info("设置是否要求破坏工具不带精准采集附魔（默认 false）")
    public BlockBreakSpawnBuilder requireNoSilkTouch(boolean requireNoSilkTouch) {
        this.requireNoSilkTouch = requireNoSilkTouch;
        return this;
    }

    @HideFromJS
    public BlockBreakSpawnRule build() {
        return new BlockBreakSpawnRule(
                id,
                blockOrTag,
                Map.copyOf(requiredProperties),
                beeId,
                minCount,
                maxCount,
                chance,
                angry,
                ignoreCreative,
                requireNoSilkTouch
        );
    }
}
