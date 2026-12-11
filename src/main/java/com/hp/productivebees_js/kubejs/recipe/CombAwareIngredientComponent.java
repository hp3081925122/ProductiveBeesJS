package com.hp.productivebees_js.kubejs.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hp.productivebees_js.core.BeeIdUtil;
import dev.latvian.mods.kubejs.item.InputItem;
import dev.latvian.mods.kubejs.recipe.InputReplacement;
import dev.latvian.mods.kubejs.recipe.ItemMatch;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.ReplacementMatch;
import dev.latvian.mods.kubejs.recipe.component.ComponentRole;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

// 保留蜜脾/刷怪蛋 NBT 的 Ingredient 配方组件（KubeJS 6）：支持 'comb:<bee>'、'comb_block:<bee>' 简写与 forge:nbt 序列化。
public final class CombAwareIngredientComponent implements RecipeComponent<Ingredient> {
    public static final CombAwareIngredientComponent REQUIRED = new CombAwareIngredientComponent(false);
    public static final CombAwareIngredientComponent OPTIONAL = new CombAwareIngredientComponent(true);

    private final boolean allowEmpty;

    private CombAwareIngredientComponent(boolean allowEmpty) {
        this.allowEmpty = allowEmpty;
    }

    @Override
    public ComponentRole role() {
        return ComponentRole.INPUT;
    }

    @Override
    public String componentType() {
        return allowEmpty ? "productivebees_js:optional_comb_ingredient" : "productivebees_js:comb_ingredient";
    }

    @Override
    public Class<?> componentClass() {
        return Ingredient.class;
    }

    @Override
    public JsonElement write(RecipeJS recipe, Ingredient value) {
        if (value == null || value.isEmpty()) {
            return new JsonObject();
        }
        return value.toJson();
    }

    @Override
    public Ingredient read(RecipeJS recipe, Object from) {
        return wrapIngredient(from, allowEmpty);
    }

    public static Ingredient wrapIngredient(Object from, boolean allowEmpty) {
        if (from == null) {
            if (allowEmpty) {
                return Ingredient.EMPTY;
            }
            throw new IllegalArgumentException("配方输入原料不能为空");
        }
        if (from instanceof Ingredient ing) {
            return ing;
        }
        if (from instanceof ItemStack stack) {
            return BeeIdUtil.toComponentAwareIngredient(stack);
        }
        if (from instanceof JsonElement je) {
            if (je.isJsonObject() && je.getAsJsonObject().size() == 0 && allowEmpty) {
                return Ingredient.EMPTY;
            }
            return Ingredient.fromJson(je);
        }
        if (from instanceof CharSequence cs) {
            String raw = cs.toString().trim();
            if (raw.isEmpty() && allowEmpty) {
                return Ingredient.EMPTY;
            }
            if (raw.startsWith("comb:")) {
                return BeeIdUtil.createCombIngredient(raw.substring("comb:".length()).trim());
            }
            if (raw.startsWith("comb_block:")) {
                return BeeIdUtil.createCombBlockIngredient(raw.substring("comb_block:".length()).trim());
            }
        }
        InputItem wrapped = InputItem.of(from);
        if (wrapped == null || wrapped.ingredient == null || wrapped.ingredient.isEmpty()) {
            if (allowEmpty) {
                return Ingredient.EMPTY;
            }
            throw new IllegalArgumentException("无效的配方输入原料: " + from);
        }
        return wrapped.ingredient;
    }

    public boolean isEmpty(Ingredient value) {
        return value == null || value.isEmpty();
    }

    @Override
    public boolean isInput(RecipeJS recipe, Ingredient value, ReplacementMatch match) {
        return value != null && !value.isEmpty() && match instanceof ItemMatch itemMatch && itemMatch.contains(value);
    }

    @Override
    public Ingredient replaceInput(RecipeJS recipe, Ingredient original, ReplacementMatch match, InputReplacement with) {
        if (!isInput(recipe, original, match)) {
            return original;
        }
        return wrapIngredient(with, allowEmpty);
    }
}
