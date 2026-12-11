package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.core.CustomFlowerRule;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.kubejs.typings.Param;
import dev.latvian.mods.rhino.util.HideFromJS;

import java.util.ArrayList;
import java.util.List;

// 为任意蜜蜂（含非可配置特种蜂或 '*' 通配全部蜜蜂）声明式追加额外合法花朵的热重载事件。
@Info("为任意蜜蜂声明式追加额外合法采蜜花朵（方块、物品、流体或生物，支持 #标签与 '*' 通配）")
public class RegisterCustomFlowersEventJS implements KubeEvent {
    private final List<CustomFlowerRule> rules = new ArrayList<>();

    @Info(value = "为指定蜜蜂追加额外合法花朵方块或 #方块标签", params = {
            @Param(name = "beeId", value = "蜜蜂 ID（如 'diamond'、'productivebees:lumber_bee' 或 '*' 表示全部蜜蜂）"),
            @Param(name = "blockOrTag", value = "方块 ID 或 #方块标签")
    })
    public void addBlock(String beeId, String blockOrTag) {
        rules.add(new CustomFlowerRule(normalizeOrWildcard(beeId), CustomFlowerRule.Kind.BLOCK, blockOrTag.trim()));
    }

    @Info("为指定蜜蜂追加喂食槽额外合法花朵物品或 #物品标签")
    public void addItem(String beeId, String itemOrTag) {
        rules.add(new CustomFlowerRule(normalizeOrWildcard(beeId), CustomFlowerRule.Kind.ITEM, itemOrTag.trim()));
    }

    @Info("为指定蜜蜂追加额外合法花朵流体或 #流体标签")
    public void addFluid(String beeId, String fluidOrTag) {
        rules.add(new CustomFlowerRule(normalizeOrWildcard(beeId), CustomFlowerRule.Kind.FLUID, fluidOrTag.trim()));
    }

    @Info("为指定蜜蜂追加额外合法采蜜生物类型或 #实体标签")
    public void addEntity(String beeId, String entityOrTag) {
        rules.add(new CustomFlowerRule(normalizeOrWildcard(beeId), CustomFlowerRule.Kind.ENTITY, entityOrTag.trim()));
    }

    private static String normalizeOrWildcard(String beeId) {
        String trimmed = beeId.trim();
        return "*".equals(trimmed) ? "*" : BeeIdUtil.normalizeBeeId(trimmed).toString();
    }

    @HideFromJS
    public List<CustomFlowerRule> getRules() {
        return List.copyOf(rules);
    }
}
