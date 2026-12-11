package com.hp.productivebees_js.kubejs.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.core.CustomBeeDefinition;
import dev.latvian.mods.kubejs.recipe.ItemMatch;
import dev.latvian.mods.kubejs.recipe.OutputReplacement;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.ReplacementMatch;
import dev.latvian.mods.kubejs.recipe.component.ComponentRole;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 1.20.1 概率区间产出组件（KubeJS 6）：支持 '1-3x #forge:gems/diamond @ 25%'、'comb:diamond'、ItemStack、{item,min,max,chance}，并输出 1.20.1 百分比整数 chance。
public final class ChancedOutputRecipeComponent implements RecipeComponent<ChancedOutputRecipeComponent.ChancedOutput> {
    public record ChancedOutput(Ingredient ingredient, int min, int max, float chance) {
    }

    public static final ChancedOutputRecipeComponent INSTANCE = new ChancedOutputRecipeComponent();

    private static final Pattern CHANCE_SUFFIX = Pattern.compile("^(.+?)\\s+@\\s*(\\d+(?:\\.\\d+)?)\\s*(%?)\\s*$");
    private static final Pattern RANGE_PREFIX = Pattern.compile("^(\\d+)(?:\\s*-\\s*(\\d+))?\\s*x\\s+(.+)$");

    private ChancedOutputRecipeComponent() {
    }

    @Override
    public ComponentRole role() {
        return ComponentRole.OUTPUT;
    }

    @Override
    public String componentType() {
        return "productivebees_js:chanced_output";
    }

    @Override
    public Class<?> componentClass() {
        return ChancedOutput.class;
    }

    @Override
    public JsonElement write(RecipeJS recipe, ChancedOutput value) {
        JsonObject obj = new JsonObject();
        if (value == null || value.ingredient().isEmpty()) {
            return obj;
        }
        obj.add("item", value.ingredient().toJson());
        if (value.min() != 1) {
            obj.addProperty("min", value.min());
        }
        if (value.max() != 1) {
            obj.addProperty("max", value.max());
        }
        int pct = CustomBeeDefinition.toPercentChance(value.chance());
        if (pct != 100) {
            obj.addProperty("chance", pct);
        }
        return obj;
    }

    @Override
    public ChancedOutput read(RecipeJS recipe, Object from) {
        return wrapChancedOutput(from);
    }

    public static ChancedOutput wrapChancedOutput(@Nullable Object from) {
        if (from == null) {
            throw new IllegalArgumentException("ChancedOutput 不能为空");
        }
        if (from instanceof ChancedOutput output) {
            return output;
        }
        if (from instanceof ItemStack stack) {
            int count = Math.max(1, stack.getCount());
            return new ChancedOutput(BeeIdUtil.toComponentAwareIngredient(stack), count, count, 1.0f);
        }
        if (from instanceof Ingredient ingredient) {
            return new ChancedOutput(ingredient, 1, 1, 1.0f);
        }
        if (from instanceof CharSequence cs) {
            return parseString(cs.toString().trim());
        }
        if (from instanceof JsonObject json) {
            return parseObject(json.get("item"), json.get("min"), json.get("max"), json.get("count"), json.get("chance"));
        }
        if (from instanceof Map<?, ?> map) {
            Object itemObj = map.containsKey("item") ? map.get("item") : map.get("tag");
            if (!map.containsKey("item") && map.containsKey("tag")) {
                String tagStr = String.valueOf(itemObj).trim();
                itemObj = tagStr.startsWith("#") ? tagStr : "#" + tagStr;
            }
            return parseObject(itemObj, map.get("min"), map.get("max"), map.get("count"), map.get("chance"));
        }
        Ingredient fallback = CombAwareIngredientComponent.wrapIngredient(from, false);
        return new ChancedOutput(fallback, 1, 1, 1.0f);
    }

    private static ChancedOutput parseString(String raw) {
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

        Ingredient ingredient = CombAwareIngredientComponent.wrapIngredient(body, false);
        return new ChancedOutput(ingredient, min, max, chance);
    }

    private static ChancedOutput parseObject(
            @Nullable Object itemObj,
            @Nullable Object minObj,
            @Nullable Object maxObj,
            @Nullable Object countObj,
            @Nullable Object chanceObj
    ) {
        if (itemObj == null) {
            throw new IllegalArgumentException("ChancedOutput 对象缺少 'item' 字段");
        }
        Ingredient ingredient = CombAwareIngredientComponent.wrapIngredient(itemObj, false);
        int defaultCount = parseInt(countObj, 1);
        int min = Math.max(1, parseInt(minObj, defaultCount));
        int max = Math.max(min, parseInt(maxObj, Math.max(min, defaultCount)));
        float chance = clampChance(parseChance(chanceObj));
        return new ChancedOutput(ingredient, min, max, chance);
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
        try {
            return Integer.parseInt(String.valueOf(val).trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static double parseChance(@Nullable Object val) {
        if (val == null) {
            return 1.0;
        }
        if (val instanceof JsonElement el && el.isJsonPrimitive()) {
            if (el.getAsJsonPrimitive().isNumber()) {
                double d = el.getAsDouble();
                return d > 1.0 ? d / 100.0 : d;
            }
            return parseChanceText(el.getAsString());
        }
        if (val instanceof Number n) {
            double d = n.doubleValue();
            return d > 1.0 ? d / 100.0 : d;
        }
        return parseChanceText(String.valueOf(val));
    }

    private static double parseChanceText(String text) {
        String trimmed = text.trim();
        if (trimmed.endsWith("%")) {
            try {
                return Double.parseDouble(trimmed.substring(0, trimmed.length() - 1).trim()) / 100.0;
            } catch (NumberFormatException ignored) {
                return 1.0;
            }
        }
        try {
            double d = Double.parseDouble(trimmed);
            return d > 1.0 ? d / 100.0 : d;
        } catch (NumberFormatException ignored) {
            return 1.0;
        }
    }

    private static float clampChance(double value) {
        return (float) Mth.clamp(value, 0.0, 1.0);
    }

    @Override
    public boolean isOutput(RecipeJS recipe, ChancedOutput value, ReplacementMatch match) {
        return value != null && !value.ingredient().isEmpty() && match instanceof ItemMatch itemMatch && itemMatch.contains(value.ingredient());
    }

    @Override
    public ChancedOutput replaceOutput(RecipeJS recipe, ChancedOutput original, ReplacementMatch match, OutputReplacement with) {
        if (!isOutput(recipe, original, match)) {
            return original;
        }
        ChancedOutput wrapped = wrapChancedOutput(with);
        float chance = Math.abs(wrapped.chance() - 1.0f) > 1e-6f ? wrapped.chance() : original.chance();
        int min = wrapped.min() != 1 ? wrapped.min() : original.min();
        int max = wrapped.max() != 1 ? wrapped.max() : Math.max(min, original.max());
        return new ChancedOutput(wrapped.ingredient(), min, max, chance);
    }

    public boolean isEmpty(ChancedOutput value) {
        return value == null || value.ingredient().isEmpty();
    }
}
