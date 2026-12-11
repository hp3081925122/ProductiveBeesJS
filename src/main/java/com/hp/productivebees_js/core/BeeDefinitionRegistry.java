package com.hp.productivebees_js.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cy.jdkdigital.productivebees.setup.BeeData;
import cy.jdkdigital.productivebees.util.BeeEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

// 统一维护 startup_scripts 与 server_scripts 注册的自定义蜜蜂、增量修改、禁用列表与被动药水光环（含 26.1.2 客户端同步视图）。
public final class BeeDefinitionRegistry {
    public record Snapshot(
            Map<Identifier, CustomBeeDefinition> createdBees,
            Map<Identifier, CustomBeeDefinition> modifiedBees,
            Set<Identifier> disabledBees
    ) {
        public static final Snapshot EMPTY = new Snapshot(Map.of(), Map.of(), Set.of());

        public boolean isEmpty() {
            return createdBees.isEmpty() && modifiedBees.isEmpty() && disabledBees.isEmpty();
        }
    }

    // 同步给客户端的轻量蜜蜂覆写快照：包含增量补丁 JSON、禁用集合与被动药水光环映射
    public record ClientSyncData(
            Map<Identifier, String> modifiedPatches,
            Set<Identifier> disabledBees,
            Map<Identifier, Map<String, Integer>> passiveEffects
    ) {
        public static final ClientSyncData EMPTY = new ClientSyncData(Map.of(), Set.of(), Map.of());

        public static final StreamCodec<RegistryFriendlyByteBuf, ClientSyncData> STREAM_CODEC =
                StreamCodec.of(ClientSyncData::encode, ClientSyncData::decode);

        private static void encode(RegistryFriendlyByteBuf buf, ClientSyncData data) {
            ByteBufCodecs.VAR_INT.encode(buf, data.modifiedPatches.size());
            for (Map.Entry<Identifier, String> entry : data.modifiedPatches.entrySet()) {
                Identifier.STREAM_CODEC.encode(buf, entry.getKey());
                ByteBufCodecs.STRING_UTF8.encode(buf, entry.getValue());
            }
            ByteBufCodecs.VAR_INT.encode(buf, data.disabledBees.size());
            for (Identifier id : data.disabledBees) {
                Identifier.STREAM_CODEC.encode(buf, id);
            }
            ByteBufCodecs.VAR_INT.encode(buf, data.passiveEffects.size());
            for (Map.Entry<Identifier, Map<String, Integer>> entry : data.passiveEffects.entrySet()) {
                Identifier.STREAM_CODEC.encode(buf, entry.getKey());
                Map<String, Integer> effects = entry.getValue();
                ByteBufCodecs.VAR_INT.encode(buf, effects.size());
                for (Map.Entry<String, Integer> eff : effects.entrySet()) {
                    ByteBufCodecs.STRING_UTF8.encode(buf, eff.getKey());
                    ByteBufCodecs.VAR_INT.encode(buf, eff.getValue());
                }
            }
        }

        private static ClientSyncData decode(RegistryFriendlyByteBuf buf) {
            int patchCount = ByteBufCodecs.VAR_INT.decode(buf);
            Map<Identifier, String> patches = new LinkedHashMap<>(patchCount);
            for (int i = 0; i < patchCount; i++) {
                Identifier id = Identifier.STREAM_CODEC.decode(buf);
                String json = ByteBufCodecs.STRING_UTF8.decode(buf);
                patches.put(id, json);
            }
            int disabledCount = ByteBufCodecs.VAR_INT.decode(buf);
            Set<Identifier> disabled = new LinkedHashSet<>(disabledCount);
            for (int i = 0; i < disabledCount; i++) {
                disabled.add(Identifier.STREAM_CODEC.decode(buf));
            }
            int effectBeeCount = ByteBufCodecs.VAR_INT.decode(buf);
            Map<Identifier, Map<String, Integer>> effects = new LinkedHashMap<>(effectBeeCount);
            for (int i = 0; i < effectBeeCount; i++) {
                Identifier id = Identifier.STREAM_CODEC.decode(buf);
                int effCount = ByteBufCodecs.VAR_INT.decode(buf);
                Map<String, Integer> map = new LinkedHashMap<>(effCount);
                for (int j = 0; j < effCount; j++) {
                    String effId = ByteBufCodecs.STRING_UTF8.decode(buf);
                    int dur = ByteBufCodecs.VAR_INT.decode(buf);
                    map.put(effId, dur);
                }
                effects.put(id, Collections.unmodifiableMap(map));
            }
            return new ClientSyncData(
                    Collections.unmodifiableMap(patches),
                    Collections.unmodifiableSet(disabled),
                    Collections.unmodifiableMap(effects)
            );
        }
    }

    private static volatile Snapshot startupSnapshot = Snapshot.EMPTY;
    private static volatile Snapshot serverSnapshot = Snapshot.EMPTY;
    private static volatile ClientSyncData clientSyncData = ClientSyncData.EMPTY;
    private static volatile Map<Identifier, JsonObject> clientPatchCache = Map.of();
    private static final Map<Identifier, BeeData> PATCHED_DATA_CACHE = new ConcurrentHashMap<>();

    private BeeDefinitionRegistry() {
    }

    public static void setStartupSnapshot(Snapshot snapshot) {
        startupSnapshot = snapshot != null ? snapshot : Snapshot.EMPTY;
        PATCHED_DATA_CACHE.clear();
    }

    public static void setServerSnapshot(Snapshot snapshot) {
        serverSnapshot = snapshot != null ? snapshot : Snapshot.EMPTY;
        PATCHED_DATA_CACHE.clear();
    }

    public static Snapshot getStartupSnapshot() {
        return startupSnapshot;
    }

    public static Snapshot getServerSnapshot() {
        return serverSnapshot;
    }

    public static void applyClientSyncData(@Nullable ClientSyncData data) {
        clientSyncData = data != null ? data : ClientSyncData.EMPTY;
        Map<Identifier, JsonObject> parsed = new LinkedHashMap<>();
        for (Map.Entry<Identifier, String> entry : clientSyncData.modifiedPatches().entrySet()) {
            try {
                JsonElement el = JsonParser.parseString(entry.getValue());
                if (el.isJsonObject()) {
                    parsed.put(entry.getKey(), el.getAsJsonObject());
                }
            } catch (Exception ignored) {
            }
        }
        clientPatchCache = Collections.unmodifiableMap(parsed);
        PATCHED_DATA_CACHE.clear();
    }

    public static ClientSyncData buildServerSyncData() {
        Snapshot effective = getEffectiveSnapshot();
        Map<Identifier, String> patches = new LinkedHashMap<>();
        Map<Identifier, Map<String, Integer>> passiveEffects = new LinkedHashMap<>();
        for (Map.Entry<Identifier, CustomBeeDefinition> entry : effective.createdBees().entrySet()) {
            if (!entry.getValue().getPassiveEffects().isEmpty()) {
                passiveEffects.put(entry.getKey(), entry.getValue().getPassiveEffects());
            }
        }
        for (Map.Entry<Identifier, CustomBeeDefinition> entry : effective.modifiedBees().entrySet()) {
            patches.put(entry.getKey(), entry.getValue().getPatchJsonCopy().toString());
            if (!entry.getValue().getPassiveEffects().isEmpty()) {
                passiveEffects.put(entry.getKey(), entry.getValue().getPassiveEffects());
            }
        }
        return new ClientSyncData(
                Collections.unmodifiableMap(patches),
                effective.disabledBees(),
                Collections.unmodifiableMap(passiveEffects)
        );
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
        Map<Identifier, CustomBeeDefinition> created = new LinkedHashMap<>(startup.createdBees());
        created.putAll(server.createdBees());

        Map<Identifier, CustomBeeDefinition> modified = new LinkedHashMap<>(startup.modifiedBees());
        modified.putAll(server.modifiedBees());

        Set<Identifier> disabled = new LinkedHashSet<>(startup.disabledBees());
        disabled.addAll(server.disabledBees());
        disabled.removeAll(server.createdBees().keySet());

        return new Snapshot(
                Collections.unmodifiableMap(created),
                Collections.unmodifiableMap(modified),
                Collections.unmodifiableSet(disabled)
        );
    }

    // 判断某只蜜蜂是否被禁用（兼容带分组路径与简化名）
    public static boolean isDisabled(@Nullable Identifier rawId) {
        if (rawId == null) {
            return false;
        }
        Identifier simpleId = toSimpleId(rawId);
        Snapshot effective = getEffectiveSnapshot();
        if (effective.disabledBees().contains(rawId) || effective.disabledBees().contains(simpleId)) {
            return true;
        }
        Set<Identifier> clientDisabled = clientSyncData.disabledBees();
        return clientDisabled.contains(rawId) || clientDisabled.contains(simpleId);
    }

    // 对给定蜜蜂的 BeeData 应用增量修改补丁（带缓存，避免每次查询重复编解码）
    @Nullable
    public static BeeData applyPatchIfPresent(@Nullable Identifier rawId, @Nullable BeeData base) {
        if (rawId == null || base == null) {
            return base;
        }
        if (isDisabled(rawId)) {
            return null;
        }
        Identifier simpleId = toSimpleId(rawId);
        JsonObject patch = findModifyPatch(simpleId);
        if (patch == null || patch.isEmpty()) {
            return base;
        }
        return PATCHED_DATA_CACHE.computeIfAbsent(simpleId, key -> BeeDataPatcher.applyPatch(base, patch));
    }

    @Nullable
    private static JsonObject findModifyPatch(Identifier simpleId) {
        Snapshot effective = getEffectiveSnapshot();
        CustomBeeDefinition mod = effective.modifiedBees().get(simpleId);
        if (mod != null) {
            return mod.getPatchJsonCopy();
        }
        return clientPatchCache.get(simpleId);
    }

    // 获取指定蜜蜂的被动药水光环 BeeEffect（供 ConfigurableBeeMixin.getBeeEffect 使用）
    @Nullable
    public static BeeEffect buildPassiveBeeEffect(@Nullable Identifier rawId) {
        if (rawId == null) {
            return null;
        }
        Identifier simpleId = toSimpleId(rawId);
        Map<String, Integer> rawEffects = null;
        Snapshot effective = getEffectiveSnapshot();
        CustomBeeDefinition mod = effective.modifiedBees().get(simpleId);
        if (mod != null && !mod.getPassiveEffects().isEmpty()) {
            rawEffects = mod.getPassiveEffects();
        } else {
            CustomBeeDefinition created = effective.createdBees().get(simpleId);
            if (created != null && !created.getPassiveEffects().isEmpty()) {
                rawEffects = created.getPassiveEffects();
            } else {
                rawEffects = clientSyncData.passiveEffects().get(simpleId);
            }
        }
        if (rawEffects == null || rawEffects.isEmpty()) {
            return null;
        }
        Map<Holder<MobEffect>, Integer> resolved = new HashMap<>(rawEffects.size());
        for (Map.Entry<String, Integer> entry : rawEffects.entrySet()) {
            Identifier effectId = Identifier.tryParse(entry.getKey());
            if (effectId == null) {
                continue;
            }
            BuiltInRegistries.MOB_EFFECT.get(effectId).ifPresent(holder ->
                    resolved.put(holder, Math.max(1, entry.getValue()))
            );
        }
        return resolved.isEmpty() ? null : new BeeEffect(resolved);
    }

    public static Identifier toSimpleId(Identifier rawKey) {
        String path = rawKey.getPath();
        int slash = path.lastIndexOf('/');
        if (slash >= 0) {
            return Identifier.fromNamespaceAndPath(rawKey.getNamespace(), path.substring(slash + 1));
        }
        return rawKey;
    }

    public static Identifier toGroupedKey(Identifier simpleId, String group) {
        if (group == null || group.isBlank()) {
            return simpleId;
        }
        String cleaned = group.trim().replace('\\', '/').toLowerCase(Locale.ROOT);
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
        return Identifier.fromNamespaceAndPath(simpleId.getNamespace(), cleaned + "/" + simpleId.getPath());
    }
}
