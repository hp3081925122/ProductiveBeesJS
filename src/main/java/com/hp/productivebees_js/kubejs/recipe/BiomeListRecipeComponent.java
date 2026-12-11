package com.hp.productivebees_js.kubejs.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.hp.productivebees_js.ProductiveBeesJS;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.SimpleRecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.UniqueIdBuilder;
import dev.latvian.mods.kubejs.recipe.filter.RecipeMatchContext;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

// 群系列表配方组件：支持单个群系标签 '#c:is_overworld'、单个群系 ID、群系 ID 列表或空列表（任意群系）。
// 直接序列化为 Minecraft HolderSetCodec 兼容的 JSON 字符串或字符串数组，避免动态注册表在脚本期不可用时报错。
public final class BiomeListRecipeComponent extends SimpleRecipeComponent<Either<String, List<String>>> {
    public static final Codec<Either<String, List<String>>> CODEC = Codec.either(Codec.STRING, Codec.STRING.listOf());
    public static final Either<String, List<String>> EMPTY = Either.right(List.of());

    public static final ResourceKey<RecipeComponentType<?>> TYPE = RecipeComponentType.key(
            Identifier.fromNamespaceAndPath(ProductiveBeesJS.MOD_ID, "biome_list")
    );
    public static final BiomeListRecipeComponent INSTANCE = new BiomeListRecipeComponent(TYPE);

    public BiomeListRecipeComponent(ResourceKey<RecipeComponentType<?>> type) {
        super(type, CODEC, TypeInfo.OBJECT);
    }

    @Override
    public boolean allowEmpty() {
        return true;
    }

    @Override
    public boolean hasPriority(RecipeMatchContext cx, Object from) {
        return from instanceof CharSequence || from instanceof Collection<?> || from instanceof JsonArray;
    }

    @Override
    public Either<String, List<String>> wrap(RecipeScriptContext cx, Object from) {
        if (from == null) {
            return EMPTY;
        }
        if (from instanceof Either<?, ?> either) {
            @SuppressWarnings("unchecked")
            Either<String, List<String>> cast = (Either<String, List<String>>) either;
            return cast;
        }
        if (from instanceof CharSequence cs) {
            String raw = cs.toString().trim();
            if (raw.isEmpty()) {
                return EMPTY;
            }
            return Either.left(raw);
        }
        if (from instanceof JsonElement el) {
            if (el.isJsonPrimitive()) {
                String raw = el.getAsString().trim();
                return raw.isEmpty() ? EMPTY : Either.left(raw);
            }
            if (el.isJsonArray()) {
                List<String> list = new ArrayList<>();
                for (JsonElement item : el.getAsJsonArray()) {
                    if (item.isJsonPrimitive()) {
                        String s = item.getAsString().trim();
                        if (!s.isEmpty()) {
                            list.add(s);
                        }
                    }
                }
                return wrapList(list);
            }
        }
        if (from instanceof Collection<?> col) {
            List<String> list = new ArrayList<>(col.size());
            for (Object o : col) {
                if (o != null) {
                    String s = String.valueOf(o).trim();
                    if (!s.isEmpty()) {
                        list.add(s);
                    }
                }
            }
            return wrapList(list);
        }
        if (from.getClass().isArray()) {
            int len = java.lang.reflect.Array.getLength(from);
            List<String> list = new ArrayList<>(len);
            for (int i = 0; i < len; i++) {
                Object o = java.lang.reflect.Array.get(from, i);
                if (o != null) {
                    String s = String.valueOf(o).trim();
                    if (!s.isEmpty()) {
                        list.add(s);
                    }
                }
            }
            return wrapList(list);
        }
        return Either.left(String.valueOf(from).trim());
    }

    private static Either<String, List<String>> wrapList(List<String> list) {
        if (list.isEmpty()) {
            return EMPTY;
        }
        if (list.size() == 1 && list.get(0).startsWith("#")) {
            return Either.left(list.get(0));
        }
        return Either.right(List.copyOf(list));
    }

    @Override
    public boolean isEmpty(Either<String, List<String>> value) {
        if (value == null) {
            return true;
        }
        return value.map(String::isBlank, List::isEmpty);
    }

    @Override
    public void buildUniqueId(UniqueIdBuilder builder, Either<String, List<String>> value) {
        if (value == null) {
            return;
        }
        value.ifLeft(s -> builder.append(s.replace("#", "tag_").replace(':', '_')));
        value.ifRight(list -> {
            if (!list.isEmpty()) {
                builder.append(list.get(0).replace(':', '_'));
            }
        });
    }
}
