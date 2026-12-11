package com.hp.productivebees_js.kubejs.recipe;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.BeeIdUtil;
import com.mojang.serialization.Codec;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.SimpleRecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.UniqueIdBuilder;
import dev.latvian.mods.kubejs.recipe.filter.RecipeMatchContext;
import dev.latvian.mods.kubejs.recipe.match.ReplacementMatchInfo;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

// 蜜蜂 ID 配方组件：自动把简写（如 'diamond'）规范化为 'productivebees:diamond'，并兼容完整实体 ID（如 'minecraft:bee'）。
public final class BeeIdRecipeComponent extends SimpleRecipeComponent<String> {
    public static final ResourceKey<RecipeComponentType<?>> TYPE = RecipeComponentType.key(
            Identifier.fromNamespaceAndPath(ProductiveBeesJS.MOD_ID, "bee_id")
    );
    public static final BeeIdRecipeComponent INSTANCE = new BeeIdRecipeComponent(TYPE);

    public BeeIdRecipeComponent(ResourceKey<RecipeComponentType<?>> type) {
        super(type, Codec.STRING, TypeInfo.STRING);
    }

    @Override
    public boolean hasPriority(RecipeMatchContext cx, Object from) {
        return from instanceof CharSequence || from instanceof Identifier;
    }

    @Override
    public String wrap(RecipeScriptContext cx, Object from) {
        if (from == null) {
            throw new IllegalArgumentException("蜜蜂 ID 不能为空");
        }
        return BeeIdUtil.normalizeBeeId(String.valueOf(from)).toString();
    }

    @Override
    public boolean isEmpty(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public boolean matches(RecipeMatchContext cx, String value, ReplacementMatchInfo match) {
        if (value == null) {
            return false;
        }
        String raw = String.valueOf(match.match());
        return value.equals(raw) || value.equals(tryNormalize(raw));
    }

    @Override
    public String replace(RecipeScriptContext cx, String original, ReplacementMatchInfo match, Object with) {
        if (!matches(cx, original, match)) {
            return original;
        }
        return wrap(cx, with);
    }

    @Override
    public void buildUniqueId(UniqueIdBuilder builder, String value) {
        if (value != null && !value.isBlank()) {
            Identifier rl = Identifier.tryParse(value);
            if (rl != null) {
                builder.append(rl);
            } else {
                builder.append(value.replace(':', '_'));
            }
        }
    }

    private static String tryNormalize(String raw) {
        try {
            return BeeIdUtil.normalizeBeeId(raw).toString();
        } catch (Exception ignored) {
            return raw;
        }
    }
}
