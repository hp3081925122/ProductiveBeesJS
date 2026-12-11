package com.hp.productivebees_js.kubejs.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.BeeIdUtil;
import cy.jdkdigital.productivelib.common.recipe.TagOutputRecipe;
import dev.latvian.mods.kubejs.plugin.builtin.wrapper.StringUtilsWrapper;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.SimpleRecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.UniqueIdBuilder;
import dev.latvian.mods.kubejs.recipe.filter.RecipeMatchContext;
import dev.latvian.mods.kubejs.recipe.match.ItemMatch;
import dev.latvian.mods.kubejs.recipe.match.ReplacementMatchInfo;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// ProductiveLib 概率区间产出组件（TagOutputRecipe.ChancedOutput）：
// 支持 'minecraft:diamond'、'3x minecraft:diamond'、'1-3x #c:gems/diamond @ 25%'、'comb:diamond'、ItemStack、{item,min,max,chance} 与 replaceOutput。
public final class ChancedOutputRecipeComponent extends SimpleRecipeComponent<TagOutputRecipe.ChancedOutput> {
    public static final TypeInfo TYPE_INFO = TypeInfo.of(TagOutputRecipe.ChancedOutput.class);
    public static final ResourceKey<RecipeComponentType<?>> TYPE = RecipeComponentType.key(
            Identifier.fromNamespaceAndPath(ProductiveBeesJS.MOD_ID, "chanced_output")
    );
    public static final ChancedOutputRecipeComponent INSTANCE = new ChancedOutputRecipeComponent(TYPE);

    // 匹配尾部概率后缀："... @ 25%" 或 "... @ 0.25"
    private static final Pattern CHANCE_SUFFIX = Pattern.compile("^(.+?)\\s+@\\s*(\\d+(?:\\.\\d+)?)\\s*(%?)\\s*$");
    // 匹配数量区间前缀："1-3x ..." 或 "3x ..."
    private static final Pattern RANGE_PREFIX = Pattern.compile("^(\\d+)(?:\\s*-\\s*(\\d+))?\\s*x\\s+(.+)$");

    public ChancedOutputRecipeComponent(ResourceKey<RecipeComponentType<?>> type) {
        super(type, TagOutputRecipe.ChancedOutput.CODEC, TYPE_INFO);
    }

    @Override
    public boolean hasPriority(RecipeMatchContext cx, Object from) {
        return from instanceof TagOutputRecipe.ChancedOutput
                || from instanceof ItemStack
                || from instanceof Ingredient
                || from instanceof CharSequence;
    }

    @Override
    public TagOutputRecipe.ChancedOutput wrap(RecipeScriptContext cx, Object from) {
        return wrapChancedOutput(cx.cx(), from);
    }

    public static TagOutputRecipe.ChancedOutput wrapChancedOutput(Context cx, @Nullable Object from) {
        if (from == null) {
            throw new IllegalArgumentException("ChancedOutput 不能为空");
        }
        if (from instanceof TagOutputRecipe.ChancedOutput output) {
            return output;
        }
        if (from instanceof ItemStack stack) {
            int count = Math.max(1, stack.getCount());
            return new TagOutputRecipe.ChancedOutput(BeeIdUtil.toComponentAwareIngredient(stack), count, count, 1.0f);
        }
        if (from instanceof Ingredient ingredient) {
            return new TagOutputRecipe.ChancedOutput(ingredient, 1, 1, 1.0f);
        }
        if (from instanceof CharSequence cs) {
            return parseString(cx, cs.toString().trim());
        }
        if (from instanceof JsonObject json) {
            return parseObject(cx, json.get("item"), json.get("min"), json.get("max"), json.get("count"), json.get("chance"));
        }
        if (from instanceof Map<?, ?> map) {
            Object itemObj = map.containsKey("item") ? map.get("item") : map.get("tag");
            if (!map.containsKey("item") && map.containsKey("tag")) {
                String tagStr = String.valueOf(itemObj).trim();
                itemObj = tagStr.startsWith("#") ? tagStr : "#" + tagStr;
            }
            return parseObject(cx, itemObj, map.get("min"), map.get("max"), map.get("count"), map.get("chance"));
        }
        Ingredient fallback = CombAwareIngredientComponent.wrapIngredient(cx, from, false);
        return new TagOutputRecipe.ChancedOutput(fallback, 1, 1, 1.0f);
    }

    private static TagOutputRecipe.ChancedOutput parseString(Context cx, String raw) {
        if (raw.isEmpty()) {
            throw new IllegalArgumentException("ChancedOutput 字符串不能为空");
        }
        float chance = 1.0f;
        String body = raw;
        Matcher chanceMatcher = CHANCE_SUFFIX.matcher(body);
        if (chanceMatcher.matches()) {
            body = chanceMatcher.group(1).trim();
            double num = Double.parseDouble(chanceMatcher.group(2));
            boolean percent = "%".equals(chanceMatcher.group(3));
            chance = clampChance(percent ? num / 100.0 : num);
        }

        int min = 1;
        int max = 1;
        Matcher rangeMatcher = RANGE_PREFIX.matcher(body);
        if (rangeMatcher.matches()) {
            min = Math.max(1, Integer.parseInt(rangeMatcher.group(1)));
            max = rangeMatcher.group(2) != null ? Math.max(min, Integer.parseInt(rangeMatcher.group(2))) : min;
            body = rangeMatcher.group(3).trim();
        }

        Ingredient ingredient = CombAwareIngredientComponent.wrapIngredient(cx, body, false);
        return new TagOutputRecipe.ChancedOutput(ingredient, min, max, chance);
    }

    private static TagOutputRecipe.ChancedOutput parseObject(
            Context cx,
            @Nullable Object itemObj,
            @Nullable Object minObj,
            @Nullable Object maxObj,
            @Nullable Object countObj,
            @Nullable Object chanceObj
    ) {
        if (itemObj == null) {
            throw new IllegalArgumentException("ChancedOutput 对象缺少 'item' 字段");
        }
        Ingredient ingredient = CombAwareIngredientComponent.wrapIngredient(cx, itemObj, false);
        int defaultCount = parseInt(countObj, 1);
        int min = Math.max(1, parseInt(minObj, defaultCount));
        int max = Math.max(min, parseInt(maxObj, Math.max(min, defaultCount)));
        float chance = clampChance(parseChance(chanceObj));
        return new TagOutputRecipe.ChancedOutput(ingredient, min, max, chance);
    }

    private static int parseInt(@Nullable Object val, int fallback) {
        if (val == null) {
            return fallback;
        }
        if (val instanceof JsonElement el && el.isJsonPrimitive()) {
            return el.getAsInt();
        }
        if (val instanceof Number n) {
            return n.intValue();
        }
        return StringUtilsWrapper.parseInt(val, fallback);
    }

    private static double parseChance(@Nullable Object val) {
        if (val == null) {
            return 1.0;
        }
        if (val instanceof JsonElement el && el.isJsonPrimitive()) {
            if (el.getAsJsonPrimitive().isNumber()) {
                return el.getAsDouble();
            }
            return parseChanceText(el.getAsString());
        }
        if (val instanceof Number n) {
            return n.doubleValue();
        }
        return parseChanceText(String.valueOf(val));
    }

    private static double parseChanceText(String text) {
        String trimmed = text.trim();
        if (trimmed.endsWith("%")) {
            return StringUtilsWrapper.parseDouble(trimmed.substring(0, trimmed.length() - 1).trim(), 100.0) / 100.0;
        }
        return StringUtilsWrapper.parseDouble(trimmed, 1.0);
    }

    private static float clampChance(double value) {
        return (float) Mth.clamp(value, 0.0, 1.0);
    }

    @Override
    public boolean matches(RecipeMatchContext cx, TagOutputRecipe.ChancedOutput value, ReplacementMatchInfo match) {
        if (value == null || value.ingredient().isEmpty()) {
            return false;
        }
        return match.match() instanceof ItemMatch itemMatch && itemMatch.matches(cx, value.ingredient(), match.exact());
    }

    @Override
    public TagOutputRecipe.ChancedOutput replace(RecipeScriptContext cx, TagOutputRecipe.ChancedOutput original, ReplacementMatchInfo match, Object with) {
        if (!matches(cx, original, match)) {
            return original;
        }
        if (with instanceof TagOutputRecipe.ChancedOutput direct) {
            return direct;
        }
        TagOutputRecipe.ChancedOutput wrapped = wrapChancedOutput(cx.cx(), with);
        float chance = Math.abs(wrapped.chance() - 1.0f) > 1e-6f ? wrapped.chance() : original.chance();
        int min = wrapped.min() != 1 ? wrapped.min() : original.min();
        int max = wrapped.max() != 1 ? wrapped.max() : Math.max(min, original.max());
        return new TagOutputRecipe.ChancedOutput(wrapped.ingredient(), min, max, chance);
    }

    @Override
    public boolean isEmpty(TagOutputRecipe.ChancedOutput value) {
        // 允许空标签产出（如 #c:pollens 在部分整合包未绑定物品时），避免 KubeJS 误判并拒绝解析原生蜂箱配方
        return value == null;
    }

    @Override
    public void buildUniqueId(UniqueIdBuilder builder, TagOutputRecipe.ChancedOutput value) {
        if (value == null || value.ingredient().isEmpty()) {
            return;
        }
        value.ingredient().items().findFirst().ifPresent(holder -> {
            Identifier key = BuiltInRegistries.ITEM.getKey(holder.value());
            if (key != null) {
                builder.append(key);
            }
        });
    }
}
