package com.hp.productivebees_js.kubejs.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.hp.productivebees_js.core.BeeIdUtil;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;

// 蜜蜂 ID 配方组件（KubeJS 6）：自动把简写（如 'diamond'）规范化为 'productivebees:diamond'。
public final class BeeIdRecipeComponent implements RecipeComponent<String> {
    public static final BeeIdRecipeComponent INSTANCE = new BeeIdRecipeComponent();

    private BeeIdRecipeComponent() {
    }

    @Override
    public String componentType() {
        return "productivebees_js:bee_id";
    }

    @Override
    public Class<?> componentClass() {
        return String.class;
    }

    @Override
    public JsonElement write(RecipeJS recipe, String value) {
        return new JsonPrimitive(value == null ? "" : value);
    }

    @Override
    public String read(RecipeJS recipe, Object from) {
        if (from == null) {
            throw new IllegalArgumentException("蜜蜂 ID 不能为空");
        }
        if (from instanceof JsonElement je) {
            if (je.isJsonPrimitive()) {
                return BeeIdUtil.normalizeBeeId(je.getAsString()).toString();
            }
            if (je.isJsonObject() && je.getAsJsonObject().has("bee")) {
                return BeeIdUtil.normalizeBeeId(je.getAsJsonObject().get("bee").getAsString()).toString();
            }
        }
        if (from instanceof java.util.Map<?, ?> map && map.containsKey("bee")) {
            return BeeIdUtil.normalizeBeeId(String.valueOf(map.get("bee"))).toString();
        }
        return BeeIdUtil.normalizeBeeId(String.valueOf(from)).toString();
    }

    public boolean isEmpty(String value) {
        return value == null || value.isBlank();
    }
}
