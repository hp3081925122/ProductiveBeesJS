package com.hp.productivebees_js.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 声明式自定义或增量修改蜜蜂的数据快照，负责生成合并后的 JSON、被动效果 NBT、多语言翻译及可选自动配方（1.20.1 Forge 格式）。
public final class CustomBeeDefinition {
    public record AutoCentrifugeOutput(String itemOrTag, int min, int max, float chance) {
    }

    private final ResourceLocation id;
    private final boolean modification;
    private final JsonObject patchJson;
    private final String group;
    private final Map<String, Integer> passiveEffects;
    private final Map<String, String> displayNames;
    private final Map<String, String> descriptions;
    private final boolean autoHiveProduce;
    private final float autoPollenChance;
    private final List<AutoCentrifugeOutput> autoCentrifugeOutputs;
    @Nullable
    private final String autoCentrifugeFluid;
    private final int autoCentrifugeFluidAmount;
    private final int autoCentrifugeTime;

    public CustomBeeDefinition(
            ResourceLocation id,
            boolean modification,
            JsonObject patchJson,
            @Nullable String group,
            Map<String, Integer> passiveEffects,
            Map<String, String> displayNames,
            Map<String, String> descriptions,
            boolean autoHiveProduce,
            float autoPollenChance,
            List<AutoCentrifugeOutput> autoCentrifugeOutputs,
            @Nullable String autoCentrifugeFluid,
            int autoCentrifugeFluidAmount,
            int autoCentrifugeTime
    ) {
        this.id = id;
        this.modification = modification;
        this.patchJson = patchJson.deepCopy();
        this.group = group != null ? group : "";
        this.passiveEffects = Collections.unmodifiableMap(new LinkedHashMap<>(passiveEffects));
        this.displayNames = Collections.unmodifiableMap(new LinkedHashMap<>(displayNames));
        this.descriptions = Collections.unmodifiableMap(new LinkedHashMap<>(descriptions));
        this.autoHiveProduce = autoHiveProduce;
        this.autoPollenChance = autoPollenChance;
        this.autoCentrifugeOutputs = List.copyOf(autoCentrifugeOutputs);
        this.autoCentrifugeFluid = autoCentrifugeFluid;
        this.autoCentrifugeFluidAmount = autoCentrifugeFluidAmount;
        this.autoCentrifugeTime = autoCentrifugeTime;
    }

    public ResourceLocation getId() {
        return id;
    }

    public boolean isModification() {
        return modification;
    }

    public JsonObject getPatchJsonCopy() {
        return patchJson.deepCopy();
    }

    public String getGroup() {
        return group;
    }

    public Map<String, Integer> getPassiveEffects() {
        return passiveEffects;
    }

    public Map<String, String> getDisplayNames() {
        return displayNames;
    }

    public Map<String, String> getDescriptions() {
        return descriptions;
    }

    public boolean isAutoHiveProduce() {
        return autoHiveProduce;
    }

    public float getAutoPollenChance() {
        return autoPollenChance;
    }

    public List<AutoCentrifugeOutput> getAutoCentrifugeOutputs() {
        return autoCentrifugeOutputs;
    }

    @Nullable
    public String getAutoCentrifugeFluid() {
        return autoCentrifugeFluid;
    }

    public int getAutoCentrifugeFluidAmount() {
        return autoCentrifugeFluidAmount;
    }

    public int getAutoCentrifugeTime() {
        return autoCentrifugeTime;
    }

    // 将当前声明的增量补丁合并到原有 JSON 中（支持 attributes 子对象浅合并、花朵互斥字段清理）
    public JsonObject mergeOnto(@Nullable JsonObject base) {
        JsonObject result = base != null ? base.deepCopy() : new JsonObject();
        if (patchJson.has("flowerTag") || patchJson.has("flowerBlock") || patchJson.has("flowerFluid") || patchJson.has("flowerItem")) {
            result.remove("flowerTag");
            result.remove("flowerBlock");
            result.remove("flowerFluid");
            result.remove("flowerItem");
        }
        for (Map.Entry<String, JsonElement> entry : patchJson.entrySet()) {
            String key = entry.getKey();
            JsonElement value = entry.getValue();
            if ("attributes".equals(key) && value.isJsonObject() && result.has("attributes") && result.get("attributes").isJsonObject()) {
                JsonObject mergedAttrs = result.getAsJsonObject("attributes").deepCopy();
                for (Map.Entry<String, JsonElement> attrEntry : value.getAsJsonObject().entrySet()) {
                    mergedAttrs.add(attrEntry.getKey(), attrEntry.getValue().deepCopy());
                }
                result.add("attributes", mergedAttrs);
            } else {
                result.add(key, value.deepCopy());
            }
        }
        if (!result.has("primaryColor")) {
            result.addProperty("primaryColor", "#ffffff");
        }
        if (!passiveEffects.isEmpty()) {
            // 1.20.1 BeeCreator 要求 passiveEffects 为 [{"effect": "...", "duration": 200}] 数组格式
            Map<String, Integer> mergedEffects = new LinkedHashMap<>();
            if (result.has("passiveEffects")) {
                JsonElement existing = result.get("passiveEffects");
                if (existing.isJsonArray()) {
                    for (JsonElement el : existing.getAsJsonArray()) {
                        if (el.isJsonObject()) {
                            JsonObject obj = el.getAsJsonObject();
                            if (obj.has("effect") && obj.has("duration")) {
                                mergedEffects.put(obj.get("effect").getAsString(), obj.get("duration").getAsInt());
                            }
                        }
                    }
                } else if (existing.isJsonObject()) {
                    for (Map.Entry<String, JsonElement> e : existing.getAsJsonObject().entrySet()) {
                        if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber()) {
                            mergedEffects.put(e.getKey(), e.getValue().getAsInt());
                        }
                    }
                }
            }
            mergedEffects.putAll(passiveEffects);
            JsonArray effectsArr = new JsonArray();
            for (Map.Entry<String, Integer> e : mergedEffects.entrySet()) {
                JsonObject obj = new JsonObject();
                obj.addProperty("effect", e.getKey());
                obj.addProperty("duration", Math.max(1, e.getValue()));
                effectsArr.add(obj);
            }
            result.add("passiveEffects", effectsArr);
        }
        return result;
    }

    // 从合并后的 JSON 提取 passiveEffects 并写入 BeeCreator 生成的 CompoundTag("effect") 字段（兼容数组与对象格式）
    public static void applyPassiveEffectsToNbt(JsonObject json, CompoundTag nbt) {
        if (!json.has("passiveEffects")) {
            return;
        }
        JsonElement raw = json.get("passiveEffects");
        List<Map.Entry<String, Integer>> validEffects = new ArrayList<>();
        if (raw.isJsonArray()) {
            for (JsonElement el : raw.getAsJsonArray()) {
                if (el.isJsonObject()) {
                    JsonObject obj = el.getAsJsonObject();
                    if (obj.has("effect") && obj.has("duration")) {
                        validEffects.add(Map.entry(obj.get("effect").getAsString(), Math.max(1, obj.get("duration").getAsInt())));
                    }
                }
            }
        } else if (raw.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : raw.getAsJsonObject().entrySet()) {
                if (entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isNumber()) {
                    int duration = Math.max(1, entry.getValue().getAsInt());
                    validEffects.add(Map.entry(entry.getKey(), duration));
                }
            }
        }
        if (validEffects.isEmpty()) {
            return;
        }
        CompoundTag effectTag = new CompoundTag();
        effectTag.putInt("i", validEffects.size());
        for (int idx = 0; idx < validEffects.size(); idx++) {
            CompoundTag single = new CompoundTag();
            single.putString("effect", validEffects.get(idx).getKey());
            single.putInt("duration", validEffects.get(idx).getValue());
            effectTag.put("effect_" + idx, single);
        }
        nbt.put("effect", effectTag);
    }

    // 构造 1.20.1 自动蜂箱产出配方 JSON（productivebees:advanced_beehive）
    public JsonObject buildAutoHiveProduceRecipeJson() {
        JsonObject root = new JsonObject();
        root.addProperty("type", "productivebees:advanced_beehive");
        root.addProperty("ingredient", id.toString());

        JsonArray results = new JsonArray();
        JsonObject combEntry = new JsonObject();
        combEntry.add("item", createCombIngredientJson(id));
        results.add(combEntry);

        if (autoPollenChance > 0.0f) {
            JsonObject pollenEntry = new JsonObject();
            JsonObject pollenItem = new JsonObject();
            pollenItem.addProperty("tag", "forge:pollen");
            pollenEntry.add("item", pollenItem);
            pollenEntry.addProperty("chance", toPercentChance(autoPollenChance));
            results.add(pollenEntry);
        }
        root.add("results", results);

        JsonArray conditions = new JsonArray();
        JsonObject beeExists = new JsonObject();
        beeExists.addProperty("type", "productivebees:bee_exists");
        beeExists.addProperty("bee", id.toString());
        conditions.add(beeExists);
        root.add("conditions", conditions);
        return root;
    }

    // 构造 1.20.1 自动离心机配方 JSON（productivebees:centrifuge，流体输出作为 outputs 数组元素）
    public JsonObject buildAutoCentrifugeRecipeJson() {
        JsonObject root = new JsonObject();
        root.addProperty("type", "productivebees:centrifuge");
        root.add("ingredient", createCombIngredientJson(id));

        JsonArray outputs = new JsonArray();
        for (AutoCentrifugeOutput out : autoCentrifugeOutputs) {
            JsonObject entry = new JsonObject();
            JsonObject itemObj = new JsonObject();
            String raw = out.itemOrTag().trim();
            if (raw.startsWith("#")) {
                itemObj.addProperty("tag", raw.substring(1));
            } else {
                itemObj.addProperty("item", raw);
            }
            entry.add("item", itemObj);
            if (out.min() != 1) {
                entry.addProperty("min", out.min());
            }
            if (out.max() != 1) {
                entry.addProperty("max", out.max());
            }
            int pct = toPercentChance(out.chance());
            if (pct != 100) {
                entry.addProperty("chance", pct);
            }
            outputs.add(entry);
        }

        if (autoCentrifugeFluid != null && !autoCentrifugeFluid.isBlank() && autoCentrifugeFluidAmount > 0) {
            JsonObject fluidWrapper = new JsonObject();
            JsonObject fluidObj = new JsonObject();
            String fluidStr = autoCentrifugeFluid.trim();
            if (fluidStr.startsWith("#")) {
                fluidObj.addProperty("tag", fluidStr.substring(1));
            } else {
                fluidObj.addProperty("fluid", fluidStr);
            }
            fluidWrapper.add("fluid", fluidObj);
            fluidWrapper.addProperty("amount", autoCentrifugeFluidAmount);
            outputs.add(fluidWrapper);
        }
        root.add("outputs", outputs);

        if (autoCentrifugeTime > 0) {
            root.addProperty("processingTime", autoCentrifugeTime);
        }

        JsonArray conditions = new JsonArray();
        JsonObject beeExists = new JsonObject();
        beeExists.addProperty("type", "productivebees:bee_exists");
        beeExists.addProperty("bee", id.toString());
        conditions.add(beeExists);
        root.add("conditions", conditions);
        return root;
    }

    public static int toPercentChance(float chance) {
        if (chance <= 0.0f) {
            return 0;
        }
        if (chance <= 1.0f) {
            return Math.max(1, Math.min(100, Math.round(chance * 100.0f)));
        }
        return Math.max(1, Math.min(100, Math.round(chance)));
    }

    public static JsonObject createCombIngredientJson(ResourceLocation beeId) {
        JsonObject obj = new JsonObject();
        obj.addProperty("type", "forge:nbt");
        obj.addProperty("item", "productivebees:configurable_honeycomb");
        JsonObject nbt = new JsonObject();
        JsonObject entityTag = new JsonObject();
        entityTag.addProperty("type", beeId.toString());
        nbt.add("EntityTag", entityTag);
        obj.add("nbt", nbt);
        return obj;
    }
}
