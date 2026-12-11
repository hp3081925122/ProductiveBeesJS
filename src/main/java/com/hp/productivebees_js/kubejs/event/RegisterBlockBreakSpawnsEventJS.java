package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BlockBreakSpawnRule;
import com.hp.productivebees_js.kubejs.builder.BlockBreakSpawnBuilder;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.kubejs.typings.Param;
import dev.latvian.mods.rhino.util.HideFromJS;

import java.util.ArrayList;
import java.util.List;

// 注册破坏指定方块（或标签 + 状态属性）生成蜜蜂的热重载规则事件（支持 /reload 与可选 JEI 展示）。
@Info("注册破坏指定方块或 #方块标签时概率生成蜜蜂的热重载规则（支持 /reload 与 JEI 展示）")
public class RegisterBlockBreakSpawnsEventJS implements KubeEvent {
    private final List<BlockBreakSpawnBuilder> builders = new ArrayList<>();
    private boolean disableDefaultSugarbag = false;
    private boolean disableDefaultUtheric = false;

    @Info(value = "新增一条破坏方块生成蜜蜂规则并返回链式构建器", params = {
            @Param(name = "ruleId", value = "唯一规则 ID（如 'mypack:amethyst_break_bee'）"),
            @Param(name = "blockOrTag", value = "方块 ID 或 #方块标签（如 'minecraft:amethyst_cluster'、'#c:ores/diamond'）"),
            @Param(name = "beeId", value = "生成的蜜蜂 ID（简写自动补全 productivebees:）")
    })
    public BlockBreakSpawnBuilder add(String ruleId, String blockOrTag, String beeId) {
        BlockBreakSpawnBuilder builder = new BlockBreakSpawnBuilder(ruleId, blockOrTag, beeId);
        builders.add(builder);
        return builder;
    }

    @Info("关闭本体破坏成熟可可豆概率生成糖袋蜂（productivebees:sugarbag）的内置行为")
    public void disableDefaultSugarbag(boolean disable) {
        this.disableDefaultSugarbag = disable;
    }

    @Info("关闭本体破坏幽暗瓜概率生成乌瑟蜂（productivebees:utheric）的内置行为")
    public void disableDefaultUtheric(boolean disable) {
        this.disableDefaultUtheric = disable;
    }

    @HideFromJS
    public List<BlockBreakSpawnRule> buildRules() {
        List<BlockBreakSpawnRule> result = new ArrayList<>(builders.size());
        for (BlockBreakSpawnBuilder builder : builders) {
            result.add(builder.build());
        }
        return List.copyOf(result);
    }

    @HideFromJS
    public boolean isDisableDefaultSugarbag() {
        return disableDefaultSugarbag;
    }

    @HideFromJS
    public boolean isDisableDefaultUtheric() {
        return disableDefaultUtheric;
    }
}
