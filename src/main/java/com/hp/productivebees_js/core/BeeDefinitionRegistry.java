package com.hp.productivebees_js.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 统一维护 startup_scripts 与 server_scripts 注册的自定义蜜蜂、增量修改与禁用列表。
public final class BeeDefinitionRegistry {
    public record Snapshot(
            Map<ResourceLocation, CustomBeeDefinition> createdBees,
            Map<ResourceLocation, CustomBeeDefinition> modifiedBees,
            Set<ResourceLocation> disabledBees
    ) {
        public static final Snapshot EMPTY = new Snapshot(Map.of(), Map.of(), Set.of());

        public boolean isEmpty() {
            return createdBees.isEmpty() && modifiedBees.isEmpty() && disabledBees.isEmpty();
        }
    }

    private static volatile Snapshot startupSnapshot = Snapshot.EMPTY;
    private static volatile Snapshot serverSnapshot = Snapshot.EMPTY;

    private BeeDefinitionRegistry() {
    }

    public static void setStartupSnapshot(Snapshot snapshot) {
        startupSnapshot = snapshot != null ? snapshot : Snapshot.EMPTY;
    }

    public static void setServerSnapshot(Snapshot snapshot) {
        serverSnapshot = snapshot != null ? snapshot : Snapshot.EMPTY;
    }

    public static Snapshot getStartupSnapshot() {
        return startupSnapshot;
    }

    public static Snapshot getServerSnapshot() {
        return serverSnapshot;
    }

    // 合并 startup 与 server 两个阶段的最终蜜蜂变更视图（server 优先级高于 startup）
    public static Snapshot getEffectiveSnapshot() {
        Snapshot startup = startupSnapshot;
        Snapshot server = serverSnapshot;
        if (startup.isEmpty()) {
            return server;
        }
        if (server.isEmpty()) {
            return startup;
        }
        Map<ResourceLocation, CustomBeeDefinition> created = new LinkedHashMap<>(startup.createdBees());
        created.putAll(server.createdBees());

        Map<ResourceLocation, CustomBeeDefinition> modified = new LinkedHashMap<>(startup.modifiedBees());
        modified.putAll(server.modifiedBees());

        Set<ResourceLocation> disabled = new LinkedHashSet<>(startup.disabledBees());
        disabled.addAll(server.disabledBees());
        // 若 server 显式重新创建了某只蜜蜂，则取消其禁用状态
        disabled.removeAll(server.createdBees().keySet());

        return new Snapshot(
                Collections.unmodifiableMap(created),
                Collections.unmodifiableMap(modified),
                Collections.unmodifiableSet(disabled)
        );
    }

    // 将原始 dataMap（键可能带子目录如 productivebees:gems/diamond）按规范合并新增、修改与禁用操作
    public static Map<ResourceLocation, JsonElement> applyToDataMap(Map<ResourceLocation, JsonElement> rawMap) {
        Snapshot effective = getEffectiveSnapshot();
        if (effective.isEmpty()) {
            return rawMap;
        }
        Map<ResourceLocation, JsonElement> result = new LinkedHashMap<>(rawMap);

        // 建立 simpleId -> 原始路径键集合 的索引，解决本体蜜蜂分布在几十个子目录的定位痛点
        Map<ResourceLocation, List<ResourceLocation>> simpleToRawKeys = new LinkedHashMap<>();
        for (ResourceLocation rawKey : result.keySet()) {
            ResourceLocation simpleId = toSimpleId(rawKey);
            simpleToRawKeys.computeIfAbsent(simpleId, k -> new ArrayList<>()).add(rawKey);
        }

        // 1. 移除被禁用的蜜蜂（同时清除所有子目录下的同名文件）
        for (ResourceLocation disabledId : effective.disabledBees()) {
            List<ResourceLocation> rawKeys = simpleToRawKeys.remove(disabledId);
            if (rawKeys != null) {
                for (ResourceLocation rawKey : rawKeys) {
                    result.remove(rawKey);
                }
            }
            result.remove(disabledId);
        }

        // 2. 新增自定义蜜蜂（若有显式 group，则构造成 <group>/<path> 路径让本体自动识别分组）
        for (CustomBeeDefinition def : effective.createdBees().values()) {
            ResourceLocation simpleId = def.getId();
            if (effective.disabledBees().contains(simpleId)) {
                continue;
            }
            // 移除原有同名条目避免 HashMap 顺序不确定
            List<ResourceLocation> oldKeys = simpleToRawKeys.remove(simpleId);
            JsonObject base = null;
            if (oldKeys != null) {
                for (ResourceLocation oldKey : oldKeys) {
                    JsonElement prev = result.remove(oldKey);
                    if (prev != null && prev.isJsonObject()) {
                        base = prev.getAsJsonObject();
                    }
                }
            }
            ResourceLocation targetKey = toGroupedKey(simpleId, def.getGroup());
            JsonObject merged = def.mergeOnto(null);
            // 保留自定义创建时设置的字段，不混入旧原版数据
            result.put(targetKey, merged);
            simpleToRawKeys.computeIfAbsent(simpleId, k -> new ArrayList<>()).add(targetKey);
        }

        // 3. 增量修改已有蜜蜂（按 simpleId 定位任意子目录中的原版文件并就地合并）
        for (CustomBeeDefinition mod : effective.modifiedBees().values()) {
            ResourceLocation simpleId = mod.getId();
            if (effective.disabledBees().contains(simpleId)) {
                continue;
            }
            List<ResourceLocation> rawKeys = simpleToRawKeys.get(simpleId);
            if (rawKeys != null && !rawKeys.isEmpty()) {
                ResourceLocation primaryKey = rawKeys.get(rawKeys.size() - 1);
                JsonElement prev = result.get(primaryKey);
                JsonObject base = prev != null && prev.isJsonObject() ? prev.getAsJsonObject() : new JsonObject();
                JsonObject merged = mod.mergeOnto(base);
                // 若修改时指定了新分组，则迁移路径键
                if (!mod.getGroup().isEmpty()) {
                    for (ResourceLocation oldKey : rawKeys) {
                        result.remove(oldKey);
                    }
                    ResourceLocation groupedKey = toGroupedKey(simpleId, mod.getGroup());
                    result.put(groupedKey, merged);
                    simpleToRawKeys.put(simpleId, new ArrayList<>(List.of(groupedKey)));
                } else {
                    result.put(primaryKey, merged);
                }
            }
        }

        return result;
    }

    public static ResourceLocation toSimpleId(ResourceLocation rawKey) {
        String path = rawKey.getPath();
        int slash = path.lastIndexOf('/');
        if (slash >= 0) {
            return ResourceLocation.fromNamespaceAndPath(rawKey.getNamespace(), path.substring(slash + 1));
        }
        return rawKey;
    }

    public static ResourceLocation toGroupedKey(ResourceLocation simpleId, String group) {
        if (group == null || group.isBlank()) {
            return simpleId;
        }
        String cleaned = group.trim().replace('\\', '/').toLowerCase(java.util.Locale.ROOT);
        while (cleaned.startsWith("/")) {
            cleaned = cleaned.substring(1);
        }
        while (cleaned.endsWith("/")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1);
        }
        cleaned = cleaned.replaceAll("[^a-z0-9/._-]", "_");
        if (cleaned.isEmpty()) {
            return simpleId;
        }
        return ResourceLocation.fromNamespaceAndPath(simpleId.getNamespace(), cleaned + "/" + simpleId.getPath());
    }
}
