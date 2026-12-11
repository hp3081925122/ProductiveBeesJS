package com.hp.productivebees_js.kubejs.builder;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.core.CustomBeeDefinition;
import cy.jdkdigital.productivebees.util.GeneAttribute;
import cy.jdkdigital.productivebees.util.GeneValue;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.kubejs.typings.Param;
import dev.latvian.mods.rhino.util.HideFromJS;
import dev.latvian.mods.rhino.util.ReturnsSelf;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// 声明式自定义或修改可配置蜜蜂的链式构建器：完整覆盖 BeeCreator 全部字段、被动药水光环、多语言名称与一键生成默认产出/离心配方。
@ReturnsSelf
@Info("自定义/修改 Productive Bees 蜜蜂的链式构建器")
public class BeeDefinitionBuilder {
    private final ResourceLocation id;
    private final boolean modification;
    private final JsonObject json = new JsonObject();
    private final Map<String, Integer> passiveEffects = new LinkedHashMap<>();
    private final Map<String, String> displayNames = new LinkedHashMap<>();
    private final Map<String, String> descriptions = new LinkedHashMap<>();
    private final List<CustomBeeDefinition.AutoCentrifugeOutput> autoCentrifugeOutputs = new ArrayList<>();
    private String group = "";
    private boolean autoHiveProduce = false;
    private float autoPollenChance = 0.05f;
    @Nullable
    private String autoCentrifugeFluid = null;
    private int autoCentrifugeFluidAmount = 100;
    private int autoCentrifugeTime = 0;

    @HideFromJS
    public BeeDefinitionBuilder(ResourceLocation id, boolean modification) {
        this.id = id;
        this.modification = modification;
    }

    // ==================== 外观与颜色 ====================

    @Info("设置蜜蜂主色（支持 #RRGGBB 字符串或 0xRRGGBB 整数）")
    public BeeDefinitionBuilder primaryColor(Object color) {
        json.addProperty("primaryColor", BeeIdUtil.normalizeHexColor(color));
        return this;
    }

    @Info("设置蜜蜂副色（条纹/翅边色）")
    public BeeDefinitionBuilder secondaryColor(Object color) {
        json.addProperty("secondaryColor", BeeIdUtil.normalizeHexColor(color));
        return this;
    }

    @Info("设置蜜蜂第三色（水晶层或蜜脾细节色）")
    public BeeDefinitionBuilder tertiaryColor(Object color) {
        json.addProperty("tertiaryColor", BeeIdUtil.normalizeHexColor(color));
        return this;
    }

    @Info("一次性设置主色、副色与第三色")
    public BeeDefinitionBuilder colors(Object primary, Object secondary, Object tertiary) {
        primaryColor(primary);
        secondaryColor(secondary);
        tertiaryColor(tertiary);
        return this;
    }

    @Info("设置蜜蜂花粉粒子颜色")
    public BeeDefinitionBuilder particleColor(Object color) {
        json.addProperty("particleColor", BeeIdUtil.normalizeHexColor(color));
        return this;
    }

    @Info("设置粒子类型（drip / pop / lava / portal / rising）")
    public BeeDefinitionBuilder particleType(String type) {
        json.addProperty("particleType", type);
        return this;
    }

    @Info("开启主色与第三色之间的动态渐变循环")
    public BeeDefinitionBuilder colorCycle(boolean enabled) {
        json.addProperty("colorCycle", enabled);
        return this;
    }

    @Info("设置自定义贴图路径（例如 'mypack:textures/entity/bee/custom/bee'，不含 .png 后缀）")
    public BeeDefinitionBuilder beeTexture(String texturePath) {
        json.addProperty("beeTexture", texturePath);
        return this;
    }

    @Info("设置本体渲染模型（default / default_crystal / default_shell / default_foliage / elvis / small / slim / tiny / thicc / translucent_with_center）")
    public BeeDefinitionBuilder renderer(String renderer) {
        json.addProperty("renderer", renderer);
        return this;
    }

    @Info("设置渲染变换（none / flipped）")
    public BeeDefinitionBuilder renderTransform(String transform) {
        json.addProperty("renderTransform", transform);
        return this;
    }

    @Info("设置半透明渲染")
    public BeeDefinitionBuilder translucent(boolean enabled) {
        json.addProperty("translucent", enabled);
        return this;
    }

    @Info("设置发光图层")
    public BeeDefinitionBuilder useGlowLayer(boolean enabled) {
        json.addProperty("useGlowLayer", enabled);
        return this;
    }

    @Info("设置模型路径（GeckoLib 可选）")
    public BeeDefinitionBuilder model(String model) {
        json.addProperty("model", model);
        return this;
    }

    @Info("设置动画路径（GeckoLib 可选）")
    public BeeDefinitionBuilder animation(String animation) {
        json.addProperty("animation", animation);
        return this;
    }

    // ==================== 花朵与采蜜目标 ====================

    @Info("设置花朵标签（方块/物品/实体标签；可带 # 或不带 #，实体标签支持前缀 '!' 反转）")
    public BeeDefinitionBuilder flowerTag(String tag) {
        String cleaned = tag.trim();
        if (cleaned.startsWith("#")) {
            cleaned = cleaned.substring(1);
        }
        clearFlowerFields();
        json.addProperty("flowerTag", cleaned);
        return this;
    }

    @Info("设置单个花朵方块 ID（如 'minecraft:diamond_block'）")
    public BeeDefinitionBuilder flowerBlock(String blockId) {
        clearFlowerFields();
        json.addProperty("flowerBlock", blockId.trim());
        json.addProperty("flowerType", "blocks");
        return this;
    }

    @Info("设置单个花朵物品 ID（适用于喂食槽）")
    public BeeDefinitionBuilder flowerItem(String itemId) {
        clearFlowerFields();
        json.addProperty("flowerItem", itemId.trim());
        json.addProperty("flowerType", "blocks");
        return this;
    }

    @Info("设置花朵流体 ID 或 #流体标签（如 'minecraft:lava' 或 '#c:water'）")
    public BeeDefinitionBuilder flowerFluid(String fluidOrTag) {
        clearFlowerFields();
        json.addProperty("flowerFluid", fluidOrTag.trim());
        json.addProperty("flowerType", "blocks");
        return this;
    }

    @Info("设置采蜜目标为生物标签（例如 'c:bosses' 或 '!productivebees:ranchables'）")
    public BeeDefinitionBuilder flowerEntityTag(String entityTag) {
        String cleaned = entityTag.trim();
        if (cleaned.startsWith("#")) {
            cleaned = cleaned.substring(1);
        }
        clearFlowerFields();
        json.addProperty("flowerType", "entity_types");
        json.addProperty("flowerTag", cleaned);
        return this;
    }

    @Info("显式设置花朵类型（blocks / entity_types）")
    public BeeDefinitionBuilder flowerType(String flowerType) {
        json.addProperty("flowerType", flowerType);
        return this;
    }

    @Info("设置野生巢穴偏好方块标签（不带 #，设置后此蜜蜂会寻找对应独居巢）")
    public BeeDefinitionBuilder nestingPreference(String blockTag) {
        String cleaned = blockTag.trim();
        if (cleaned.startsWith("#")) {
            cleaned = cleaned.substring(1);
        }
        json.addProperty("nestingPreference", cleaned);
        return this;
    }

    // ==================== 体型、属性与繁殖 ====================

    @Info("设置蜜蜂体型倍率（默认 1.0）")
    public BeeDefinitionBuilder size(float size) {
        json.addProperty("size", size);
        return this;
    }

    @Info("设置蜜蜂采蜜后的体型倍率")
    public BeeDefinitionBuilder pollinatedSize(float size) {
        json.addProperty("pollinatedSize", size);
        return this;
    }

    @Info("设置飞行速度倍率（默认 1.0）")
    public BeeDefinitionBuilder speed(float speed) {
        json.addProperty("speed", speed);
        return this;
    }

    @Info("设置攻击伤害值（默认 2.0）")
    public BeeDefinitionBuilder attack(double damage) {
        json.addProperty("attack", damage);
        return this;
    }

    @Info("设置繁殖所需食物物品 ID 或 #物品标签，默认消耗 1 个")
    public BeeDefinitionBuilder breedingItem(String itemOrTag) {
        json.addProperty("breedingItem", itemOrTag.trim());
        return this;
    }

    @Info("设置繁殖所需食物物品与每次繁殖消耗数量")
    public BeeDefinitionBuilder breedingItem(String itemOrTag, int count) {
        json.addProperty("breedingItem", itemOrTag.trim());
        json.addProperty("breedingItemCount", Math.max(1, count));
        return this;
    }

    @Info("设置是否允许两只同类蜜蜂自我繁殖（默认 true）")
    public BeeDefinitionBuilder selfbreed(boolean enabled) {
        json.addProperty("selfbreed", enabled);
        return this;
    }

    @Info("设置是否为该蜜蜂在创造模式标签页生成默认可配置蜜脾与蜜脾块（默认 true）")
    public BeeDefinitionBuilder createComb(boolean enabled) {
        json.addProperty("createComb", enabled);
        return this;
    }

    // ==================== 行为与特性开关 ====================

    @Info("设置攻击反击行为（fire / lava）")
    public BeeDefinitionBuilder attackResponse(String response) {
        json.addProperty("attackResponse", response);
        return this;
    }

    @Info("设置采蜜完成后执行的内置行为（amber_encase / bonemeal / force_grow_crop / sus）")
    public BeeDefinitionBuilder postPollination(String action) {
        json.addProperty("postPollination", action);
        return this;
    }

    @Info("设置防火免伤")
    public BeeDefinitionBuilder fireproof(boolean enabled) {
        json.addProperty("fireproof", enabled);
        return this;
    }

    @Info("设置凋零特性（免疫凋零且攻击附带凋零）")
    public BeeDefinitionBuilder withered(boolean enabled) {
        json.addProperty("withered", enabled);
        return this;
    }

    @Info("设置致盲特性（攻击附带失明）")
    public BeeDefinitionBuilder blinding(boolean enabled) {
        json.addProperty("blinding", enabled);
        return this;
    }

    @Info("设置龙息特性（末地自动采龙息并免疫龙息）")
    public BeeDefinitionBuilder draconic(boolean enabled) {
        json.addProperty("draconic", enabled);
        return this;
    }

    @Info("设置史莱姆特性")
    public BeeDefinitionBuilder slimy(boolean enabled) {
        json.addProperty("slimy", enabled);
        return this;
    }

    @Info("设置瞬移特性")
    public BeeDefinitionBuilder teleporting(boolean enabled) {
        json.addProperty("teleporting", enabled);
        return this;
    }

    @Info("设置饥饿特性（攻击附带饥饿效果）")
    public BeeDefinitionBuilder munchies(boolean enabled) {
        json.addProperty("munchies", enabled);
        return this;
    }

    @Info("设置红石特性（采蜜后发光并在下方释放隐形红石信号）")
    public BeeDefinitionBuilder redstoned(boolean enabled) {
        json.addProperty("redstoned", enabled);
        return this;
    }

    @Info("设置蛛丝特性（不受蜘蛛网减速）")
    public BeeDefinitionBuilder stringy(boolean enabled) {
        json.addProperty("stringy", enabled);
        return this;
    }

    @Info("设置无刺特性（蛰人后不会失刺死亡）")
    public BeeDefinitionBuilder stingless(boolean enabled) {
        json.addProperty("stingless", enabled);
        return this;
    }

    @Info("设置防水特性（免疫溺水）")
    public BeeDefinitionBuilder waterproof(boolean enabled) {
        json.addProperty("waterproof", enabled);
        return this;
    }

    @Info("设置耐寒特性（免疫细雪冻伤）")
    public BeeDefinitionBuilder coldResistant(boolean enabled) {
        json.addProperty("coldResistant", enabled);
        return this;
    }

    @Info("设置周期自愈特性")
    public BeeDefinitionBuilder selfheal(boolean enabled) {
        json.addProperty("selfheal", enabled);
        return this;
    }

    @Info("设置辐射吸收特性（吸收 Mekanism 辐射并获得花蜜）")
    public BeeDefinitionBuilder irradiated(boolean enabled) {
        json.addProperty("irradiated", enabled);
        return this;
    }

    @Info("添加免疫伤害来源消息 ID（如 'lightningBolt'、'magic'、'inWall'）")
    public BeeDefinitionBuilder invulnerableTo(String... damageMsgIds) {
        JsonArray arr = json.has("invulnerability") && json.get("invulnerability").isJsonArray()
                ? json.getAsJsonArray("invulnerability")
                : new JsonArray();
        for (String msgId : damageMsgIds) {
            if (msgId != null && !msgId.isBlank()) {
                arr.add(msgId.trim());
            }
        }
        json.add("invulnerability", arr);
        return this;
    }

    // ==================== 默认基因属性 ====================

    @Info(value = "设置默认基因属性（支持简写如 ('productivity', 'very_high') 或完整名）", params = {
            @Param(name = "attribute", value = "基因属性名（productivity / endurance / temper / behavior / weather_tolerance）"),
            @Param(name = "value", value = "基因值（如 very_high、strong、passive、metaturnal、any 或完整 serializedName）")
    })
    public BeeDefinitionBuilder attribute(String attribute, String value) {
        GeneAttribute attr = BeeIdUtil.parseGeneAttribute(attribute);
        if (attr == GeneAttribute.TYPE) {
            throw new IllegalArgumentException("默认蜜蜂属性不支持 TYPE");
        }
        GeneValue geneValue = BeeIdUtil.parseGeneValue(attr, value);
        JsonObject attrs = json.has("attributes") && json.get("attributes").isJsonObject()
                ? json.getAsJsonObject("attributes")
                : new JsonObject();
        attrs.addProperty(attr.getSerializedName(), geneValue.getSerializedName());
        json.add("attributes", attrs);
        return this;
    }

    @Info("设置默认生产力基因（normal / medium / high / very_high）")
    public BeeDefinitionBuilder productivity(String level) {
        return attribute("productivity", level);
    }

    @Info("设置默认耐力基因（weak / normal / medium / strong）")
    public BeeDefinitionBuilder endurance(String level) {
        return attribute("endurance", level);
    }

    @Info("设置默认脾气基因（passive / normal / aggressive / hostile）")
    public BeeDefinitionBuilder temper(String level) {
        return attribute("temper", level);
    }

    @Info("设置默认作息习性基因（diurnal / nocturnal / metaturnal）")
    public BeeDefinitionBuilder behavior(String level) {
        return attribute("behavior", level);
    }

    @Info("设置默认耐候性基因（none / rain / any）")
    public BeeDefinitionBuilder weatherTolerance(String level) {
        return attribute("weather_tolerance", level);
    }

    // ==================== 被动光环效果（补全本体空实现） ====================

    @Info(value = "为蜜蜂添加周期性赋予周围玩家的被动药水效果（补全本体未实现的 passiveEffects）", params = {
            @Param(name = "effectId", value = "药水效果 ID（如 'minecraft:regeneration'）"),
            @Param(name = "durationTicks", value = "持续时间（ticks，默认推荐 200~400）")
    })
    public BeeDefinitionBuilder passiveEffect(String effectId, int durationTicks) {
        passiveEffects.put(effectId.trim(), Math.max(1, durationTicks));
        return this;
    }

    // ==================== 分组、多语言与 JEI 描述 ====================

    @Info("设置蜜蜂分组标签（显示在刷怪蛋 Tooltip 底部，例如 'Custom' 或 'Gems'）")
    public BeeDefinitionBuilder group(String group) {
        this.group = group != null ? group.trim() : "";
        return this;
    }

    @Info("设置默认英文名称（同步生成 entity.productivebees.<name>_bee 语言键）")
    public BeeDefinitionBuilder displayName(String englishName) {
        displayNames.put("en_us", englishName);
        return this;
    }

    @Info("设置指定语言的显示名称（例如 'zh_cn', '秘银蜂'）")
    public BeeDefinitionBuilder displayName(String langCode, String text) {
        displayNames.put(langCode.trim().toLowerCase(), text);
        return this;
    }

    @Info("设置 JEI 蜜蜂说明文本（默认写入 en_us；也可传自定义语言键给 descriptionKey）")
    public BeeDefinitionBuilder description(String englishDesc) {
        descriptions.put("en_us", englishDesc);
        return this;
    }

    @Info("设置指定语言的 JEI 蜜蜂说明文本")
    public BeeDefinitionBuilder description(String langCode, String text) {
        descriptions.put(langCode.trim().toLowerCase(), text);
        return this;
    }

    @Info("直接设置本体 JSON 的 description 语言键")
    public BeeDefinitionBuilder descriptionKey(String langKey) {
        json.addProperty("description", langKey);
        return this;
    }

    // ==================== 一键自动生成蜂箱产出与离心机配方 ====================

    @Info("自动生成默认高级蜂箱产出配方（100% 产出自身蜜脾 + 5% 产出 #c:pollens 花粉）")
    public BeeDefinitionBuilder withDefaultHiveProduce() {
        this.autoHiveProduce = true;
        return this;
    }

    @Info("自动生成高级蜂箱产出配方并自定义附带花粉概率（传 0 表示不产花粉）")
    public BeeDefinitionBuilder withDefaultHiveProduce(float pollenChance) {
        this.autoHiveProduce = true;
        this.autoPollenChance = Math.max(0.0f, Math.min(1.0f, pollenChance));
        return this;
    }

    @Info("为自动离心机配方追加一项产出（100% 概率，数量 1）")
    public BeeDefinitionBuilder withCentrifugeOutput(String itemOrTag) {
        return withCentrifugeOutput(itemOrTag, 1, 1, 1.0f);
    }

    @Info("为自动离心机配方追加一项概率产出（数量 1）")
    public BeeDefinitionBuilder withCentrifugeOutput(String itemOrTag, float chance) {
        return withCentrifugeOutput(itemOrTag, 1, 1, chance);
    }

    @Info("为自动离心机配方追加一项完整概率区间产出")
    public BeeDefinitionBuilder withCentrifugeOutput(String itemOrTag, int min, int max, float chance) {
        int clampedMin = Math.max(1, min);
        int clampedMax = Math.max(clampedMin, max);
        autoCentrifugeOutputs.add(new CustomBeeDefinition.AutoCentrifugeOutput(
                itemOrTag.trim(), clampedMin, clampedMax, Math.max(0.0f, Math.min(1.0f, chance))
        ));
        return this;
    }

    @Info("设置自动离心机配方的流体产出（默认不写则使用本体 100mB 蜂蜜）")
    public BeeDefinitionBuilder withCentrifugeFluid(String fluidOrTag, int amount) {
        this.autoCentrifugeFluid = fluidOrTag.trim();
        this.autoCentrifugeFluidAmount = Math.max(1, amount);
        return this;
    }

    @Info("设置自动离心机配方的处理耗时（ticks，0 表示沿用配置）")
    public BeeDefinitionBuilder withCentrifugeTime(int ticks) {
        this.autoCentrifugeTime = Math.max(0, ticks);
        return this;
    }

    @Info("直接写入任意原始 Productive Bees JSON 字段，用于前瞻扩展")
    public BeeDefinitionBuilder rawProperty(String key, Object value) {
        if (value instanceof Boolean b) {
            json.addProperty(key, b);
        } else if (value instanceof Number n) {
            json.addProperty(key, n);
        } else if (value != null) {
            json.addProperty(key, String.valueOf(value));
        }
        return this;
    }

    private void clearFlowerFields() {
        json.remove("flowerTag");
        json.remove("flowerBlock");
        json.remove("flowerFluid");
        json.remove("flowerItem");
    }

    @HideFromJS
    public CustomBeeDefinition build() {
        return new CustomBeeDefinition(
                id,
                modification,
                json,
                group,
                passiveEffects,
                displayNames,
                descriptions,
                autoHiveProduce,
                autoPollenChance,
                autoCentrifugeOutputs,
                autoCentrifugeFluid,
                autoCentrifugeFluidAmount,
                autoCentrifugeTime
        );
    }
}
