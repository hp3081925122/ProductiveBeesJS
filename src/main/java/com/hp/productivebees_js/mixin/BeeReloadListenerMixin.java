package com.hp.productivebees_js.mixin;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hp.productivebees_js.core.BeeDefinitionRegistry;
import com.hp.productivebees_js.core.CustomBeeDefinition;
import com.hp.productivebees_js.core.ReloadCacheCleaner;
import cy.jdkdigital.productivebees.setup.BeeReloadListener;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

// 拦截 Productive Bees 蜜蜂数据重载：修复 /reload 未清空旧条件缓存的缺陷，合并 KubeJS 新增/修改/禁用蜜蜂，并补全 passiveEffects 与清理静态缓存。
@Mixin(BeeReloadListener.class)
public abstract class BeeReloadListenerMixin {
    @Shadow
    private Map<String, JsonObject> BEE_CONDITIONS;

    @Shadow
    public abstract CompoundTag getData(ResourceLocation id);

    @Inject(
            method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Ljava/util/Map;",
            at = @At("HEAD")
    )
    private void productiveBeesJS$clearOldConditions(
            ResourceManager manager,
            ProfilerFiller profiler,
            CallbackInfoReturnable<Map<ResourceLocation, JsonElement>> cir
    ) {
        if (this.BEE_CONDITIONS != null) {
            this.BEE_CONDITIONS.clear();
        }
    }

    @Inject(
            method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Ljava/util/Map;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void productiveBeesJS$mergeCustomBees(
            ResourceManager manager,
            ProfilerFiller profiler,
            CallbackInfoReturnable<Map<ResourceLocation, JsonElement>> cir
    ) {
        Map<ResourceLocation, JsonElement> merged = BeeDefinitionRegistry.applyToDataMap(cir.getReturnValue());
        // 按最终合并结果重建 BEE_CONDITIONS，确保 productivebees:bee_exists 条件对新增蜜蜂生效、对禁用蜜蜂失效
        this.BEE_CONDITIONS.clear();
        for (Map.Entry<ResourceLocation, JsonElement> entry : merged.entrySet()) {
            if (!entry.getValue().isJsonObject()) {
                continue;
            }
            ResourceLocation id = entry.getKey();
            ResourceLocation simpleId = BeeDefinitionRegistry.toSimpleId(id);
            JsonObject obj = entry.getValue().getAsJsonObject();
            this.BEE_CONDITIONS.put(simpleId.toString(), obj);
            this.BEE_CONDITIONS.put(id.toString(), obj);
        }
        cir.setReturnValue(merged);
    }

    @Inject(
            method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("TAIL")
    )
    private void productiveBeesJS$applyPassiveEffectsAndClearCaches(
            Map<ResourceLocation, JsonElement> dataMap,
            ResourceManager resourceManager,
            ProfilerFiller profiler,
            CallbackInfo ci
    ) {
        for (Map.Entry<ResourceLocation, JsonElement> entry : dataMap.entrySet()) {
            if (!entry.getValue().isJsonObject()) {
                continue;
            }
            JsonObject json = entry.getValue().getAsJsonObject();
            if (!json.has("passiveEffects")) {
                continue;
            }
            ResourceLocation simpleId = BeeDefinitionRegistry.toSimpleId(entry.getKey());
            CompoundTag nbt = this.getData(simpleId);
            if (nbt != null) {
                CustomBeeDefinition.applyPassiveEffectsToNbt(json, nbt);
            }
        }
        ReloadCacheCleaner.clearAllStaticCaches();
    }
}
