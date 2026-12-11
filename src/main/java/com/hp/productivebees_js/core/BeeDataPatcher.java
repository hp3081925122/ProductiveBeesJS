package com.hp.productivebees_js.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hp.productivebees_js.ProductiveBeesJS;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import cy.jdkdigital.productivebees.setup.BeeData;

import java.util.Map;

// 通过 BeeData.CODEC + JsonOps 将增量修改补丁无损合并到不可变 BeeData 记录上，完整保留所有字段。
public final class BeeDataPatcher {
    private BeeDataPatcher() {
    }

    public static BeeData applyPatch(BeeData base, JsonObject patchJson) {
        if (base == null || patchJson == null || patchJson.isEmpty()) {
            return base;
        }
        DataResult<JsonElement> encoded = BeeData.CODEC.encodeStart(JsonOps.INSTANCE, base);
        if (encoded.error().isPresent() || !encoded.getOrThrow().isJsonObject()) {
            ProductiveBeesJS.LOGGER.warn("[ProductiveBeesJS] 编码原始 BeeData 失败，跳过增量补丁: {}", encoded.error().map(DataResult.Error::message).orElse("non-object"));
            return base;
        }
        JsonObject merged = encoded.getOrThrow().getAsJsonObject().deepCopy();
        // 若补丁指定了新的花朵字段，先清理旧花朵互斥字段，避免原版花朵优先级压制新花朵
        if (patchJson.has("flowerTag") || patchJson.has("flowerBlock") || patchJson.has("flowerFluid") || patchJson.has("flowerItem")) {
            merged.remove("flowerTag");
            merged.remove("flowerBlock");
            merged.remove("flowerFluid");
            merged.remove("flowerItem");
        }
        for (Map.Entry<String, JsonElement> entry : patchJson.entrySet()) {
            String key = entry.getKey();
            if ("passiveEffects".equals(key)) {
                continue;
            }
            JsonElement value = entry.getValue();
            if ("attributes".equals(key) && value.isJsonObject() && merged.has("attributes") && merged.get("attributes").isJsonObject()) {
                JsonObject mergedAttrs = merged.getAsJsonObject("attributes").deepCopy();
                for (Map.Entry<String, JsonElement> attrEntry : value.getAsJsonObject().entrySet()) {
                    mergedAttrs.add(attrEntry.getKey(), attrEntry.getValue().deepCopy());
                }
                merged.add("attributes", mergedAttrs);
            } else {
                merged.add(key, value.deepCopy());
            }
        }
        DataResult<BeeData> decoded = BeeData.CODEC.parse(JsonOps.INSTANCE, merged);
        if (decoded.error().isPresent()) {
            ProductiveBeesJS.LOGGER.warn("[ProductiveBeesJS] 解析合并后的 BeeData 失败，回退原始定义: {}", decoded.error().get().message());
            return base;
        }
        return decoded.getOrThrow();
    }
}
