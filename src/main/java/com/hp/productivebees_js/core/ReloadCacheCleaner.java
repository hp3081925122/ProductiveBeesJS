package com.hp.productivebees_js.core;

import com.hp.productivebees_js.ProductiveBeesJS;
import cy.jdkdigital.productivebees.common.block.entity.CentrifugeBlockEntity;
import cy.jdkdigital.productivebees.common.block.entity.HeatedCentrifugeBlockEntity;
import cy.jdkdigital.productivebees.common.crafting.ingredient.BeeIngredientFactory;
import cy.jdkdigital.productivebees.common.recipe.BeeFishingRecipe;
import cy.jdkdigital.productivebees.util.BeeHelper;

import java.lang.reflect.Field;
import java.util.Map;

// 清理 Productive Bees 本体未在 /reload 时重置的 6 处静态配方缓存，确保 KubeJS 热重载后配方与蜜蜂立即生效。
public final class ReloadCacheCleaner {
    private ReloadCacheCleaner() {
    }

    public static void clearAllStaticCaches() {
        clearMapField(BeeHelper.class, "blockConversionRecipeMap");
        clearMapField(BeeHelper.class, "itemConversionRecipeMap");
        clearMapField(BeeHelper.class, "nbtChangerRecipeMap");
        clearMapField(BeeFishingRecipe.class, "cachedBiomes");
        clearMapField(BeeFishingRecipe.class, "cachedRecipes");
        clearMapField(CentrifugeBlockEntity.class, "recipeMap");
        clearMapField(HeatedCentrifugeBlockEntity.class, "blockRecipeMap");
        BeeIngredientFactory.invalidate();
    }

    private static void clearMapField(Class<?> owner, String fieldName) {
        try {
            Field field = owner.getDeclaredField(fieldName);
            field.setAccessible(true);
            Object val = field.get(null);
            if (val instanceof Map<?, ?> map) {
                map.clear();
            }
        } catch (Throwable t) {
            ProductiveBeesJS.LOGGER.debug("[ProductiveBeesJS] 清理静态缓存字段 {}.{} 时跳过: {}", owner.getSimpleName(), fieldName, t.getMessage());
        }
    }
}
