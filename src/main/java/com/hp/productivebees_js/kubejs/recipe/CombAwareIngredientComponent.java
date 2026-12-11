package com.hp.productivebees_js.kubejs.recipe;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.BeeIdUtil;
import dev.latvian.mods.kubejs.plugin.builtin.wrapper.IngredientWrapper;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.SimpleRecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.UniqueIdBuilder;
import dev.latvian.mods.kubejs.recipe.filter.RecipeMatchContext;
import dev.latvian.mods.kubejs.recipe.match.ItemMatch;
import dev.latvian.mods.kubejs.recipe.match.ReplacementMatchInfo;
import dev.latvian.mods.rhino.Context;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

// 保留蜜脾/刷怪蛋组件的 Ingredient 配方组件：支持 'comb:<bee>'、'comb_block:<bee>' 简写，并自动将带 bee_type 组件的 ItemStack 包装为 ComponentIngredient。
public final class CombAwareIngredientComponent extends SimpleRecipeComponent<Ingredient> {
    public static final RecipeComponentType<Ingredient> TYPE = RecipeComponentType.unit(
            ResourceLocation.fromNamespaceAndPath(ProductiveBeesJS.MOD_ID, "comb_ingredient"),
            type -> new CombAwareIngredientComponent(type, false)
    );

    public static final RecipeComponentType<Ingredient> OPTIONAL_TYPE = RecipeComponentType.unit(
            ResourceLocation.fromNamespaceAndPath(ProductiveBeesJS.MOD_ID, "optional_comb_ingredient"),
            type -> new CombAwareIngredientComponent(type, true)
    );

    private final boolean allowEmpty;

    public CombAwareIngredientComponent(RecipeComponentType<?> type, boolean allowEmpty) {
        super(type, allowEmpty ? Ingredient.CODEC : Ingredient.CODEC_NONEMPTY, TypeInfo.of(Ingredient.class));
        this.allowEmpty = allowEmpty;
    }

    @Override
    public boolean allowEmpty() {
        return allowEmpty;
    }

    @Override
    public boolean hasPriority(RecipeMatchContext cx, Object from) {
        return from instanceof Ingredient || from instanceof ItemStack || IngredientWrapper.isIngredientLike(from);
    }

    @Override
    public Ingredient wrap(RecipeScriptContext cx, Object from) {
        return wrapIngredient(cx.cx(), from, allowEmpty);
    }

    public static Ingredient wrapIngredient(Context cx, Object from, boolean allowEmpty) {
        if (from == null) {
            if (allowEmpty) {
                return Ingredient.EMPTY;
            }
            throw new IllegalArgumentException("配方输入原料不能为空");
        }
        if (from instanceof Ingredient ingredient) {
            return ingredient;
        }
        if (from instanceof ItemStack stack) {
            return BeeIdUtil.toComponentAwareIngredient(stack);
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
        return IngredientWrapper.wrap(cx, from);
    }

    @Override
    public boolean isEmpty(Ingredient value) {
        return value == null || value.isEmpty();
    }

    @Override
    public boolean matches(RecipeMatchContext cx, Ingredient value, ReplacementMatchInfo match) {
        if (value == null || value.isEmpty()) {
            return false;
        }
        return match.match() instanceof ItemMatch itemMatch && itemMatch.matches(cx, value, match.exact());
    }

    @Override
    public Ingredient replace(RecipeScriptContext cx, Ingredient original, ReplacementMatchInfo match, Object with) {
        if (!matches(cx, original, match)) {
            return original;
        }
        return wrap(cx, with);
    }

    @Override
    public void buildUniqueId(UniqueIdBuilder builder, Ingredient value) {
        if (value == null || value.isEmpty()) {
            return;
        }
        ItemStack[] items = value.getItems();
        if (items.length > 0 && !items[0].isEmpty()) {
            builder.append(items[0].kjs$getIdLocation());
        }
    }
}
