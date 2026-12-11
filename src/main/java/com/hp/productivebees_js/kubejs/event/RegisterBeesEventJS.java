package com.hp.productivebees_js.kubejs.event;

import com.hp.productivebees_js.core.BeeDefinitionRegistry;
import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.core.CustomBeeDefinition;
import com.hp.productivebees_js.kubejs.builder.BeeDefinitionBuilder;
import dev.latvian.mods.kubejs.client.LangKubeEvent;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.kubejs.typings.Param;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

// 声明式新增、增量修改或禁用 Productive Bees 可配置蜜蜂的事件（支持 startup_scripts 与 server_scripts 热重载）。
@Info("声明式注册、修改或禁用 Productive Bees 可配置蜜蜂的事件")
public class RegisterBeesEventJS implements KubeEvent {
    private final Map<Identifier, CustomBeeDefinition> createdBees = new LinkedHashMap<>();
    private final Map<Identifier, CustomBeeDefinition> modifiedBees = new LinkedHashMap<>();
    private final Set<Identifier> disabledBees = new LinkedHashSet<>();

    @Info(value = "注册一只全新的可配置蜜蜂（ID 会自动规范化到 productivebees:<name>）", params = {
            @Param(name = "beeId", value = "蜜蜂名或完整 ID（例如 'mythril' 或 'productivebees:mythril'）"),
            @Param(name = "config", value = "链式蜜蜂构建回调")
    })
    public void create(String beeId, Consumer<BeeDefinitionBuilder> config) {
        Identifier id = BeeIdUtil.normalizeConfigurableBeeId(beeId);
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
        Identifier id = BeeIdUtil.normalizeConfigurableBeeId(beeId);
        BeeDefinitionBuilder builder = new BeeDefinitionBuilder(id, true);
        config.accept(builder);
        modifiedBees.put(id, builder.build());
    }

    @Info("彻底禁用一只或多只蜜蜂（同时令 productivebees:bee_exists 条件返回 false，自动关闭关联配方）")
    public void disable(String... beeIds) {
        for (String beeId : beeIds) {
            Identifier id = BeeIdUtil.normalizeConfigurableBeeId(beeId);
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

    // 输出所有通过 startup_scripts 声明的中英文名称与 JEI 简介翻译键
    @HideFromJS
    public static void emitLang(LangKubeEvent event, BeeDefinitionRegistry.Snapshot snapshot) {
        emitLangForDefinitions(event, snapshot.createdBees().values());
        emitLangForDefinitions(event, snapshot.modifiedBees().values());
    }

    private static void emitLangForDefinitions(LangKubeEvent event, Iterable<CustomBeeDefinition> defs) {
        for (CustomBeeDefinition def : defs) {
            String path = def.getId().getPath();
            String entityKey = "entity.productivebees." + path + "_bee";
            String descKey = "productivebees.ingredient.description." + path + "_bee";
            for (Map.Entry<String, String> entry : def.getDisplayNames().entrySet()) {
                event.add(entry.getKey(), entityKey, entry.getValue());
            }
            for (Map.Entry<String, String> entry : def.getDescriptions().entrySet()) {
                event.add(entry.getKey(), descKey, entry.getValue());
            }
        }
    }

    // 输出自定义蜜蜂的 Datapack Registry JSON（productivebees/bee_data/...）及勾选的自动蜂箱产出/离心配方 JSON
    @HideFromJS
    public static void emitAutoRecipes(KubeDataGenerator generator, BeeDefinitionRegistry.Snapshot snapshot) {
        for (CustomBeeDefinition def : snapshot.createdBees().values()) {
            Identifier simpleId = def.getId();
            if (snapshot.disabledBees().contains(simpleId)) {
                continue;
            }
            Identifier groupedKey = BeeDefinitionRegistry.toGroupedKey(simpleId, def.getGroup());
            com.google.gson.JsonObject beeDataJson = def.mergeOnto(null);
            beeDataJson.remove("passiveEffects");
            generator.json(
                    Identifier.fromNamespaceAndPath(groupedKey.getNamespace(), "productivebees/bee_data/" + groupedKey.getPath()),
                    beeDataJson
            );

            String path = simpleId.getPath();
            if (def.isAutoHiveProduce()) {
                generator.json(
                        Identifier.fromNamespaceAndPath("productivebees_js", "recipe/bee_produce/" + path + "_bee"),
                        def.buildAutoHiveProduceRecipeJson()
                );
            }
            if (!def.getAutoCentrifugeOutputs().isEmpty()) {
                generator.json(
                        Identifier.fromNamespaceAndPath("productivebees_js", "recipe/centrifuge/honeycomb_" + path),
                        def.buildAutoCentrifugeRecipeJson()
                );
            }
        }
    }
}
