package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeDefinitionRegistry;
import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.core.CustomBeeDefinition;
import com.hp.productivebees_js.kubejs.builder.BeeDefinitionBuilder;
import dev.latvian.mods.kubejs.client.LangEventJS;
import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.kubejs.generator.DataJsonGenerator;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.kubejs.typings.Param;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

// 声明式新增、增量修改或禁用 Productive Bees 可配置蜜蜂的事件（支持 startup_scripts 与 server_scripts 热重载）。
@Info("声明式注册、修改或禁用 Productive Bees 可配置蜜蜂的事件")
public class RegisterBeesEventJS extends EventJS {
    private final Map<ResourceLocation, CustomBeeDefinition> createdBees = new LinkedHashMap<>();
    private final Map<ResourceLocation, CustomBeeDefinition> modifiedBees = new LinkedHashMap<>();
    private final Set<ResourceLocation> disabledBees = new LinkedHashSet<>();

    @Info(value = "注册一只全新的可配置蜜蜂（ID 会自动规范化到 productivebees:<name>）", params = {
            @Param(name = "beeId", value = "蜜蜂名或完整 ID（例如 'mythril' 或 'productivebees:mythril'）"),
            @Param(name = "config", value = "链式蜜蜂构建回调")
    })
    public void create(String beeId, Consumer<BeeDefinitionBuilder> config) {
        ResourceLocation id = BeeIdUtil.normalizeConfigurableBeeId(beeId);
        BeeDefinitionBuilder builder = new BeeDefinitionBuilder(id, false);
        config.accept(builder);
        createdBees.put(id, builder.build());
        disabledBees.remove(id);
    }

    @Info("create 的别名：注册一只全新的可配置蜜蜂")
    public void bee(String beeId, Consumer<BeeDefinitionBuilder> config) {
        create(beeId, config);
    }

    @Info(value = "增量修改一只已存在的蜜蜂（自动定位本体任意子目录中的定义并只覆写你修改的字段）", params = {
            @Param(name = "beeId", value = "目标蜜蜂名或完整 ID（例如 'diamond' 或 'productivebees:diamond'）"),
            @Param(name = "config", value = "增量修改回调")
    })
    public void modify(String beeId, Consumer<BeeDefinitionBuilder> config) {
        ResourceLocation id = BeeIdUtil.normalizeConfigurableBeeId(beeId);
        BeeDefinitionBuilder builder = new BeeDefinitionBuilder(id, true);
        config.accept(builder);
        modifiedBees.put(id, builder.build());
    }

    @Info("彻底禁用一只或多只蜜蜂（同时令 productivebees:bee_exists 条件返回 false，自动关闭关联配方）")
    public void disable(String... beeIds) {
        for (String beeId : beeIds) {
            ResourceLocation id = BeeIdUtil.normalizeConfigurableBeeId(beeId);
            disabledBees.add(id);
            createdBees.remove(id);
        }
    }

    @Info("disable 的别名：移除一只或多只蜜蜂")
    public void remove(String... beeIds) {
        disable(beeIds);
    }

    @HideFromJS
    public BeeDefinitionRegistry.Snapshot toSnapshot() {
        return new BeeDefinitionRegistry.Snapshot(
                Collections.unmodifiableMap(new LinkedHashMap<>(createdBees)),
                Collections.unmodifiableMap(new LinkedHashMap<>(modifiedBees)),
                Collections.unmodifiableSet(new LinkedHashSet<>(disabledBees))
        );
    }

    // 通过 KubeJS 6 LangEventJS 注入所有通过 startup_scripts 声明的多语言名称与 JEI 简介翻译键（同时写入 en_us、zh_cn 等全部声明语言）
    @HideFromJS
    public static void emitLang(LangEventJS event, BeeDefinitionRegistry.Snapshot snapshot) {
        emitLangForDefs(event, snapshot.createdBees().values());
        emitLangForDefs(event, snapshot.modifiedBees().values());
    }

    private static void emitLangForDefs(LangEventJS event, Iterable<CustomBeeDefinition> defs) {
        for (CustomBeeDefinition def : defs) {
            String path = def.getId().getPath();
            String entityKey = "entity.productivebees." + path + "_bee";
            String descKey = "productivebees.ingredient.description." + path + "_bee";
            for (Map.Entry<String, String> entry : def.getDisplayNames().entrySet()) {
                String langCode = entry.getKey().trim().toLowerCase();
                if (!langCode.isEmpty() && entry.getValue() != null && !entry.getValue().isEmpty()) {
                    event.map.put(new LangEventJS.Key("productivebees_js", langCode, entityKey), entry.getValue());
                }
            }
            for (Map.Entry<String, String> entry : def.getDescriptions().entrySet()) {
                String langCode = entry.getKey().trim().toLowerCase();
                if (!langCode.isEmpty() && entry.getValue() != null && !entry.getValue().isEmpty()) {
                    event.map.put(new LangEventJS.Key("productivebees_js", langCode, descKey), entry.getValue());
                }
            }
        }
    }

    // 输出勾选了自动生成蜂箱产出或离心配方的虚拟数据包配方 JSON（1.20.1 复数目录 recipes/）
    @HideFromJS
    public static void emitAutoRecipes(DataJsonGenerator generator, BeeDefinitionRegistry.Snapshot snapshot) {
        for (CustomBeeDefinition def : snapshot.createdBees().values()) {
            String path = def.getId().getPath();
            if (def.isAutoHiveProduce()) {
                generator.json(
                        new ResourceLocation("productivebees_js", "recipes/bee_produce/" + path + "_bee"),
                        def.buildAutoHiveProduceRecipeJson()
                );
            }
            if (!def.getAutoCentrifugeOutputs().isEmpty()) {
                generator.json(
                        new ResourceLocation("productivebees_js", "recipes/centrifuge/honeycomb_" + path),
                        def.buildAutoCentrifugeRecipeJson()
                );
            }
        }
    }
}
