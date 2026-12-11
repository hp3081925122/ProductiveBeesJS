package com.hp.productivebees_js.kubejs.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

// 群系列表配方组件（KubeJS 6）：支持单个群系标签、单个群系 ID、群系 ID 数组或空列表。
public final class BiomeListRecipeComponent implements RecipeComponent<List<String>> {
    public static final BiomeListRecipeComponent INSTANCE = new BiomeListRecipeComponent();

    private BiomeListRecipeComponent() {
    }

    @Override
    public String componentType() {
        return "productivebees_js:biome_list";
    }

    @Override
    public Class<?> componentClass() {
        return List.class;
    }

    @Override
    public JsonElement write(RecipeJS recipe, List<String> value) {
        JsonArray arr = new JsonArray();
        if (value != null) {
            for (String s : value) {
                if (s != null && !s.isBlank()) {
                    arr.add(new JsonPrimitive(s));
                }
            }
        }
        return arr;
    }

    @Override
    public List<String> read(RecipeJS recipe, Object from) {
        if (from == null) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        if (from instanceof CharSequence cs) {
            String s = cs.toString().trim();
            if (!s.isEmpty()) {
                out.add(s);
            }
            return List.copyOf(out);
        }
        if (from instanceof JsonElement el) {
            if (el.isJsonPrimitive()) {
                String s = el.getAsString().trim();
                if (!s.isEmpty()) {
                    out.add(s);
                }
            } else if (el.isJsonArray()) {
                for (JsonElement item : el.getAsJsonArray()) {
                    if (item.isJsonPrimitive()) {
                        String s = item.getAsString().trim();
                        if (!s.isEmpty()) {
                            out.add(s);
                        }
                    }
                }
            }
            return List.copyOf(out);
        }
        if (from instanceof Collection<?> col) {
            for (Object o : col) {
                if (o != null) {
                    String s = String.valueOf(o).trim();
                    if (!s.isEmpty()) {
                        out.add(s);
                    }
                }
            }
            return List.copyOf(out);
        }
        if (from.getClass().isArray()) {
            int len = Array.getLength(from);
            for (int i = 0; i < len; i++) {
                Object o = Array.get(from, i);
                if (o != null) {
                    String s = String.valueOf(o).trim();
                    if (!s.isEmpty()) {
                        out.add(s);
                    }
                }
            }
            return List.copyOf(out);
        }
        String s = String.valueOf(from).trim();
        if (!s.isEmpty()) {
            out.add(s);
        }
        return List.copyOf(out);
    }

    public boolean isEmpty(List<String> value) {
        return value == null || value.isEmpty();
    }
}
