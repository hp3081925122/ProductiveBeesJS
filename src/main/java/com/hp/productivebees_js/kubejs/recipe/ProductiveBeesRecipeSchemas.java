package com.hp.productivebees_js.kubejs.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.core.CustomBeeDefinition;
import dev.latvian.mods.kubejs.fluid.FluidStackJS;
import dev.latvian.mods.kubejs.fluid.InputFluid;
import dev.latvian.mods.kubejs.item.OutputItem;
import dev.latvian.mods.kubejs.recipe.RecipeJS;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.BooleanComponent;
import dev.latvian.mods.kubejs.recipe.component.ComponentRole;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RegisterRecipeSchemasEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;
import java.util.Map;

// 集中定义并注册 Productive Bees 1.20.1 全部 10 大本体配方 Schema 及 ProductiveBeesJS 自定义孵化器配方 Schema（KubeJS 6）。
public final class ProductiveBeesRecipeSchemas {
    private ProductiveBeesRecipeSchemas() {
    }

    // ==================== 1.20.1 专用辅助配方组件 ====================

    // 1.20.1 流体数量组件：序列化为 {"fluid"|"tag": "...", "amount": 250}
    public record FluidAmountSpec(String fluidOrTag, int amount) {
        public static final FluidAmountSpec EMPTY = new FluidAmountSpec("", 0);

        public boolean isEmpty() {
            return fluidOrTag == null || fluidOrTag.isBlank() || amount <= 0;
        }

        public JsonObject toFlatJson() {
            JsonObject obj = new JsonObject();
            if (isEmpty()) {
                return obj;
            }
            if (fluidOrTag.startsWith("#")) {
                obj.addProperty("tag", fluidOrTag.substring(1));
            } else {
                obj.addProperty("fluid", fluidOrTag);
            }
            obj.addProperty("amount", amount);
            return obj;
        }

        public JsonObject toCentrifugeOutputJson() {
            JsonObject wrapper = new JsonObject();
            JsonObject inner = new JsonObject();
            if (fluidOrTag.startsWith("#")) {
                inner.addProperty("tag", fluidOrTag.substring(1));
            } else {
                inner.addProperty("fluid", fluidOrTag);
            }
            wrapper.add("fluid", inner);
            wrapper.addProperty("amount", amount);
            return wrapper;
        }
    }

    public static final RecipeComponent<FluidAmountSpec> FLUID_AMOUNT = new RecipeComponent<>() {
        @Override
        public String componentType() {
            return "productivebees_js:fluid_amount";
        }

        @Override
        public Class<?> componentClass() {
            return FluidAmountSpec.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, FluidAmountSpec value) {
            return value == null ? new JsonObject() : value.toFlatJson();
        }

        @Override
        public FluidAmountSpec read(RecipeJS recipe, Object from) {
            if (from == null) {
                return FluidAmountSpec.EMPTY;
            }
            if (from instanceof FluidAmountSpec spec) {
                return spec;
            }
            if (from instanceof FluidStack fs) {
                if (fs.isEmpty()) {
                    return FluidAmountSpec.EMPTY;
                }
                return new FluidAmountSpec(BuiltInRegistries.FLUID.getKey(fs.getFluid()).toString(), fs.getAmount());
            }
            if (from instanceof FluidStackJS fsJs) {
                if (fsJs.getAmount() <= 0L) {
                    return FluidAmountSpec.EMPTY;
                }
                return new FluidAmountSpec(fsJs.getId(), (int) Math.max(1L, fsJs.getAmount()));
            }
            if (from instanceof InputFluid inFluid) {
                FluidStackJS fsJs = FluidStackJS.of(inFluid);
                return fsJs.getAmount() <= 0L ? FluidAmountSpec.EMPTY : new FluidAmountSpec(fsJs.getId(), (int) Math.max(1L, fsJs.getAmount()));
            }
            if (from instanceof JsonObject obj) {
                int amt = obj.has("amount") ? obj.get("amount").getAsInt() : 100;
                if (obj.has("tag")) {
                    return new FluidAmountSpec("#" + obj.get("tag").getAsString(), amt);
                }
                if (obj.has("fluid")) {
                    JsonElement f = obj.get("fluid");
                    if (f.isJsonPrimitive()) {
                        return new FluidAmountSpec(f.getAsString(), amt);
                    }
                    if (f.isJsonObject()) {
                        JsonObject fo = f.getAsJsonObject();
                        if (fo.has("tag")) {
                            return new FluidAmountSpec("#" + fo.get("tag").getAsString(), amt);
                        }
                        if (fo.has("fluid")) {
                            return new FluidAmountSpec(fo.get("fluid").getAsString(), amt);
                        }
                    }
                }
                return FluidAmountSpec.EMPTY;
            }
            if (from instanceof Map<?, ?> map) {
                int amt = map.containsKey("amount") ? ((Number) map.get("amount")).intValue() : 100;
                if (map.containsKey("tag")) {
                    String tag = String.valueOf(map.get("tag")).trim();
                    return new FluidAmountSpec(tag.startsWith("#") ? tag : "#" + tag, amt);
                }
                if (map.containsKey("fluid")) {
                    return new FluidAmountSpec(String.valueOf(map.get("fluid")).trim(), amt);
                }
                return FluidAmountSpec.EMPTY;
            }
            String s = String.valueOf(from).trim();
            if (s.isEmpty()) {
                return FluidAmountSpec.EMPTY;
            }
            return new FluidAmountSpec(s, 100);
        }
    };

    // 1.20.1 ItemStack 输出组件（保留 NBT，如 spawnEgg / comb）
    public static final RecipeComponent<ItemStack> NBT_ITEM_OUTPUT = new RecipeComponent<>() {
        @Override
        public ComponentRole role() {
            return ComponentRole.OUTPUT;
        }

        @Override
        public String componentType() {
            return "productivebees_js:nbt_item_output";
        }

        @Override
        public Class<?> componentClass() {
            return ItemStack.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, ItemStack value) {
            JsonObject obj = new JsonObject();
            if (value == null || value.isEmpty()) {
                return obj;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(value.getItem());
            obj.addProperty("item", id.toString());
            if (value.getCount() > 1) {
                obj.addProperty("count", value.getCount());
            }
            CompoundTag tag = value.getTag();
            if (tag != null && !tag.isEmpty()) {
                obj.addProperty("nbt", tag.toString());
            }
            return obj;
        }

        @Override
        public ItemStack read(RecipeJS recipe, Object from) {
            if (from instanceof ItemStack stack) {
                return stack.copy();
            }
            if (from instanceof JsonObject obj) {
                return net.minecraft.world.item.crafting.ShapedRecipe.itemStackFromJson(obj);
            }
            OutputItem out = OutputItem.of(from);
            return out != null && out.item != null ? out.item.copy() : ItemStack.EMPTY;
        }
    };

    // 1.20.1 方块状态名组件：序列化为 {"Name": "minecraft:amethyst_block"}
    public static final RecipeComponent<String> BLOCK_STATE_NAME = new RecipeComponent<>() {
        @Override
        public String componentType() {
            return "productivebees_js:block_state_name";
        }

        @Override
        public Class<?> componentClass() {
            return String.class;
        }

        @Override
        public JsonElement write(RecipeJS recipe, String value) {
            JsonObject obj = new JsonObject();
            if (value != null && !value.isBlank()) {
                obj.addProperty("Name", value);
            }
            return obj;
        }

        @Override
        public String read(RecipeJS recipe, Object from) {
            if (from == null) {
                return "";
            }
            if (from instanceof JsonObject obj && obj.has("Name")) {
                return obj.get("Name").getAsString();
            }
            return String.valueOf(from).trim();
        }
    };

    // ==================== 1. 离心机（productivebees:centrifuge） ====================
    public static final RecipeKey<ChancedOutputRecipeComponent.ChancedOutput[]> CENTRIFUGE_OUTPUTS =
            ChancedOutputRecipeComponent.INSTANCE.asArray().key("outputs");
    public static final RecipeKey<Ingredient> CENTRIFUGE_INGREDIENT =
            CombAwareIngredientComponent.REQUIRED.key("ingredient");
    public static final RecipeKey<FluidAmountSpec> CENTRIFUGE_FLUID =
            FLUID_AMOUNT.key("fluid").optional(FluidAmountSpec.EMPTY).exclude();
    public static final RecipeKey<Integer> CENTRIFUGE_TIME =
            NumberComponent.INT.key("processingTime").optional(0);

    public static class CentrifugeRecipeJS extends RecipeJS {
        @Override
        public void deserialize(boolean merge) {
            // 1.20.1 本体离心机配方的 outputs 数组可能混入 {"fluid": {...}, "amount": ...}，解析前先剥离到 fluid 字段
            if (json.has("outputs") && json.get("outputs").isJsonArray()) {
                JsonArray rawOutputs = json.getAsJsonArray("outputs");
                JsonArray itemOnly = new JsonArray();
                JsonObject extractedFluid = null;
                for (JsonElement el : rawOutputs) {
                    if (el.isJsonObject() && el.getAsJsonObject().has("fluid") && !el.getAsJsonObject().has("item")) {
                        if (extractedFluid == null) {
                            extractedFluid = el.getAsJsonObject();
                        }
                    } else {
                        itemOnly.add(el);
                    }
                }
                if (extractedFluid != null) {
                    json.add("outputs", itemOnly);
                    if (!json.has("fluid")) {
                        json.add("fluid", extractedFluid);
                    }
                }
            }
            super.deserialize(merge);
        }

        @Override
        public void serialize() {
            super.serialize();
            FluidAmountSpec fluid = getValue(CENTRIFUGE_FLUID);
            if (fluid != null && !fluid.isEmpty()) {
                JsonArray outputs = json.has("outputs") && json.get("outputs").isJsonArray()
                        ? json.getAsJsonArray("outputs")
                        : new JsonArray();
                outputs.add(fluid.toCentrifugeOutputJson());
                json.add("outputs", outputs);
            }
            if (json.has("processingTime") && json.get("processingTime").getAsInt() <= 0) {
                json.remove("processingTime");
            }
        }
    }

    public static final RecipeSchema CENTRIFUGE = new RecipeSchema(
            CentrifugeRecipeJS.class,
            CentrifugeRecipeJS::new,
            CENTRIFUGE_OUTPUTS,
            CENTRIFUGE_INGREDIENT,
            CENTRIFUGE_FLUID,
            CENTRIFUGE_TIME
    ).constructor(CENTRIFUGE_OUTPUTS, CENTRIFUGE_INGREDIENT)
            .constructor(CENTRIFUGE_OUTPUTS, CENTRIFUGE_INGREDIENT, CENTRIFUGE_FLUID)
            .constructor(CENTRIFUGE_OUTPUTS, CENTRIFUGE_INGREDIENT, CENTRIFUGE_FLUID, CENTRIFUGE_TIME);

    // ==================== 2. 高级蜂箱产出（productivebees:advanced_beehive） ====================
    public static final RecipeKey<ChancedOutputRecipeComponent.ChancedOutput[]> HIVE_RESULTS =
            ChancedOutputRecipeComponent.INSTANCE.asArray().key("results");
    public static final RecipeKey<String> HIVE_BEE =
            BeeIdRecipeComponent.INSTANCE.key("ingredient");

    public static final RecipeSchema ADVANCED_BEEHIVE = new RecipeSchema(HIVE_RESULTS, HIVE_BEE);

    // ==================== 3. 蜜蜂繁殖（productivebees:bee_breeding） ====================
    public static final RecipeKey<String[]> BREEDING_OFFSPRING =
            BeeIdRecipeComponent.INSTANCE.asArray().key("offspring");
    public static final RecipeKey<String> BREEDING_PARENT1 =
            BeeIdRecipeComponent.INSTANCE.key("parent1");
    public static final RecipeKey<String> BREEDING_PARENT2 =
            BeeIdRecipeComponent.INSTANCE.key("parent2");
    public static final RecipeKey<Float> BREEDING_CHANCE =
            NumberComponent.FLOAT.key("offspring_chance").optional(1.0f);

    public static final RecipeSchema BEE_BREEDING = new RecipeSchema(
            BREEDING_OFFSPRING,
            BREEDING_PARENT1,
            BREEDING_PARENT2,
            BREEDING_CHANCE
    ).constructor(BREEDING_OFFSPRING, BREEDING_PARENT1, BREEDING_PARENT2)
            .constructor(BREEDING_OFFSPRING, BREEDING_PARENT1, BREEDING_PARENT2, BREEDING_CHANCE);

    // ==================== 4. 物品右键转化蜜蜂（productivebees:bee_conversion） ====================
    public static final RecipeKey<String> CONVERSION_RESULT =
            BeeIdRecipeComponent.INSTANCE.key("result");
    public static final RecipeKey<String> CONVERSION_SOURCE =
            BeeIdRecipeComponent.INSTANCE.key("source");
    public static final RecipeKey<Ingredient> CONVERSION_ITEM =
            CombAwareIngredientComponent.REQUIRED.key("item");
    public static final RecipeKey<Float> CONVERSION_CHANCE =
            NumberComponent.FLOAT.key("chance").optional(1.0f);

    public static class PercentChanceRecipeJS extends RecipeJS {
        @Override
        public void serialize() {
            super.serialize();
            if (json.has("chance") && json.get("chance").isJsonPrimitive()) {
                float raw = json.get("chance").getAsFloat();
                json.addProperty("chance", CustomBeeDefinition.toPercentChance(raw));
            }
        }
    }

    public static final RecipeSchema BEE_CONVERSION = new RecipeSchema(
            PercentChanceRecipeJS.class,
            PercentChanceRecipeJS::new,
            CONVERSION_RESULT,
            CONVERSION_SOURCE,
            CONVERSION_ITEM,
            CONVERSION_CHANCE
    ).constructor(CONVERSION_RESULT, CONVERSION_SOURCE, CONVERSION_ITEM)
            .constructor(CONVERSION_RESULT, CONVERSION_SOURCE, CONVERSION_ITEM, CONVERSION_CHANCE);

    // ==================== 5. 独居蜂巢诱捕生成（productivebees:bee_spawning） ====================
    public static final RecipeKey<String[]> SPAWNING_RESULTS =
            BeeIdRecipeComponent.INSTANCE.asArray().key("results");
    public static final RecipeKey<Ingredient> SPAWNING_NEST =
            CombAwareIngredientComponent.REQUIRED.key("ingredient");
    public static final RecipeKey<List<String>> SPAWNING_BIOMES =
            BiomeListRecipeComponent.INSTANCE.key("biomes").optional(List.of());
    public static final RecipeKey<Ingredient> SPAWNING_ITEM =
            CombAwareIngredientComponent.OPTIONAL.key("spawn_item").optional(Ingredient.EMPTY);

    public static class BeeSpawningRecipeJS extends RecipeJS {
        @Override
        public void serialize() {
            super.serialize();
            // 1.20.1 bee_spawning 要求 results 为 [{"bee": "..."}] 数组
            if (json.has("results") && json.get("results").isJsonArray()) {
                JsonArray rawArr = json.getAsJsonArray("results");
                JsonArray wrapped = new JsonArray();
                for (JsonElement el : rawArr) {
                    if (el.isJsonPrimitive()) {
                        JsonObject obj = new JsonObject();
                        obj.addProperty("bee", el.getAsString());
                        wrapped.add(obj);
                    } else if (el.isJsonObject()) {
                        wrapped.add(el);
                    }
                }
                json.add("results", wrapped);
            }
            if (json.has("biomes") && json.get("biomes").isJsonArray()) {
                JsonArray biomesArr = json.getAsJsonArray("biomes");
                if (biomesArr.isEmpty()) {
                    json.remove("biomes");
                } else {
                    // 1.20.1 BeeSpawningRecipe.Serializer 使用 GsonHelper.getAsString(json, "biomes")，须落盘为单个字符串
                    json.addProperty("biomes", biomesArr.get(0).getAsString());
                }
            }
            if (json.has("spawn_item") && json.get("spawn_item").isJsonObject() && json.getAsJsonObject("spawn_item").size() == 0) {
                json.remove("spawn_item");
            }
        }
    }

    public static final RecipeSchema BEE_SPAWNING = new RecipeSchema(
            BeeSpawningRecipeJS.class,
            BeeSpawningRecipeJS::new,
            SPAWNING_RESULTS,
            SPAWNING_NEST,
            SPAWNING_BIOMES,
            SPAWNING_ITEM
    ).constructor(SPAWNING_RESULTS, SPAWNING_NEST)
            .constructor(SPAWNING_RESULTS, SPAWNING_NEST, SPAWNING_BIOMES)
            .constructor(SPAWNING_RESULTS, SPAWNING_NEST, SPAWNING_BIOMES, SPAWNING_ITEM);

    // ==================== 6. 钓鱼钓蜂（productivebees:bee_fishing） ====================
    public static final RecipeKey<String> FISHING_BEE =
            BeeIdRecipeComponent.INSTANCE.key("bee");
    public static final RecipeKey<List<String>> FISHING_BIOMES =
            BiomeListRecipeComponent.INSTANCE.key("biomes").optional(List.of());
    public static final RecipeKey<Float> FISHING_CHANCE =
            NumberComponent.FLOAT.key("chance").optional(0.05f);

    public static final RecipeSchema BEE_FISHING = new RecipeSchema(
            FISHING_BEE,
            FISHING_BIOMES,
            FISHING_CHANCE
    ).constructor(FISHING_BEE, FISHING_BIOMES)
            .constructor(FISHING_BEE, FISHING_BIOMES, FISHING_CHANCE);

    // ==================== 7. 采蜜方块转化（productivebees:block_conversion） ====================
    public static final RecipeKey<String[]> BLOCK_CONV_BEES =
            BeeIdRecipeComponent.INSTANCE.asArray().key("bees").optional(new String[0]);
    public static final RecipeKey<String> BLOCK_CONV_BEE =
            BeeIdRecipeComponent.INSTANCE.key("bee").optional("").exclude();
    public static final RecipeKey<String> BLOCK_CONV_FROM =
            BLOCK_STATE_NAME.key("from");
    public static final RecipeKey<String> BLOCK_CONV_TO =
            BLOCK_STATE_NAME.key("to");
    public static final RecipeKey<Float> BLOCK_CONV_CHANCE =
            NumberComponent.FLOAT.key("chance").optional(1.0f);
    public static final RecipeKey<Boolean> BLOCK_CONV_POLLINATES =
            BooleanComponent.BOOLEAN.key("pollinates").optional(false);

    public static final RecipeSchema BLOCK_CONVERSION = new RecipeSchema(
            PercentChanceRecipeJS.class,
            PercentChanceRecipeJS::new,
            BLOCK_CONV_BEES,
            BLOCK_CONV_FROM,
            BLOCK_CONV_TO,
            BLOCK_CONV_CHANCE,
            BLOCK_CONV_POLLINATES,
            BLOCK_CONV_BEE
    ).constructor(BLOCK_CONV_BEES, BLOCK_CONV_FROM, BLOCK_CONV_TO)
            .constructor(BLOCK_CONV_BEES, BLOCK_CONV_FROM, BLOCK_CONV_TO, BLOCK_CONV_CHANCE);

    // ==================== 8. 喂食槽物品转化（productivebees:item_conversion） ====================
    public static final RecipeKey<ItemStack> ITEM_CONV_RESULT =
            NBT_ITEM_OUTPUT.key("result");
    public static final RecipeKey<String[]> ITEM_CONV_BEES =
            BeeIdRecipeComponent.INSTANCE.asArray().key("bees");
    public static final RecipeKey<Ingredient> ITEM_CONV_INGREDIENTS =
            CombAwareIngredientComponent.REQUIRED.key("ingredients");
    public static final RecipeKey<Float> ITEM_CONV_CHANCE =
            NumberComponent.FLOAT.key("chance").optional(1.0f);
    public static final RecipeKey<Boolean> ITEM_CONV_POLLINATES =
            BooleanComponent.BOOLEAN.key("pollinates").optional(false);

    public static final RecipeSchema ITEM_CONVERSION = new RecipeSchema(
            PercentChanceRecipeJS.class,
            PercentChanceRecipeJS::new,
            ITEM_CONV_RESULT,
            ITEM_CONV_BEES,
            ITEM_CONV_INGREDIENTS,
            ITEM_CONV_CHANCE,
            ITEM_CONV_POLLINATES
    ).constructor(ITEM_CONV_RESULT, ITEM_CONV_BEES, ITEM_CONV_INGREDIENTS)
            .constructor(ITEM_CONV_RESULT, ITEM_CONV_BEES, ITEM_CONV_INGREDIENTS, ITEM_CONV_CHANCE);

    // ==================== 9. 装瓶机（productivebees:bottler，1.20.1 字段为 output / fluid / input） ====================
    public static final RecipeKey<ItemStack> BOTTLER_OUTPUT =
            NBT_ITEM_OUTPUT.key("output");
    public static final RecipeKey<FluidAmountSpec> BOTTLER_FLUID =
            FLUID_AMOUNT.key("fluid");
    public static final RecipeKey<Ingredient> BOTTLER_INPUT =
            CombAwareIngredientComponent.REQUIRED.key("input");

    public static final RecipeSchema BOTTLER = new RecipeSchema(
            BOTTLER_OUTPUT,
            BOTTLER_FLUID,
            BOTTLER_INPUT
    );

    // ==================== 10. 蜜蜂修改 NBT（productivebees:bee_nbt_changer） ====================
    public static final RecipeKey<String> NBT_BEE =
            BeeIdRecipeComponent.INSTANCE.key("bee");
    public static final RecipeKey<Ingredient> NBT_ITEM =
            CombAwareIngredientComponent.REQUIRED.key("item");
    public static final RecipeKey<String> NBT_ATTRIBUTE =
            StringComponent.ANY.key("attribute");
    public static final RecipeKey<String> NBT_METHOD =
            StringComponent.ANY.key("method");
    public static final RecipeKey<Integer> NBT_VALUE =
            NumberComponent.INT.key("value").optional(0);
    public static final RecipeKey<Integer> NBT_MIN =
            NumberComponent.INT.key("min").optional(0);
    public static final RecipeKey<Integer> NBT_MAX =
            NumberComponent.INT.key("max").optional(100);

    public static final RecipeSchema BEE_NBT_CHANGER = new RecipeSchema(
            NBT_BEE,
            NBT_ITEM,
            NBT_ATTRIBUTE,
            NBT_METHOD,
            NBT_VALUE,
            NBT_MIN,
            NBT_MAX
    ).constructor(NBT_BEE, NBT_ITEM, NBT_ATTRIBUTE, NBT_METHOD, NBT_VALUE)
            .constructor(NBT_BEE, NBT_ITEM, NBT_ATTRIBUTE, NBT_METHOD, NBT_VALUE, NBT_MIN, NBT_MAX);

    // ==================== 11. 真正可运行的自定义孵化器配方（productivebees_js:incubation + productivebees:incubation 别名） ====================
    public static final RecipeKey<ItemStack> INCUBATION_OUTPUT =
            NBT_ITEM_OUTPUT.key("output");
    public static final RecipeKey<Ingredient> INCUBATION_INPUT =
            CombAwareIngredientComponent.REQUIRED.key("input");
    public static final RecipeKey<Ingredient> INCUBATION_CATALYST =
            CombAwareIngredientComponent.OPTIONAL.key("catalyst").optional(Ingredient.EMPTY);
    public static final RecipeKey<Integer> INCUBATION_INPUT_COUNT =
            NumberComponent.INT.key("inputCount").optional(1);
    public static final RecipeKey<Integer> INCUBATION_CATALYST_COUNT =
            NumberComponent.INT.key("catalystCount").optional(1);
    public static final RecipeKey<Integer> INCUBATION_TIME =
            NumberComponent.INT.key("processingTime").optional(0);
    public static final RecipeKey<Integer> INCUBATION_ENERGY =
            NumberComponent.INT.key("energy").optional(-1);

    public static class CustomIncubationRecipeJS extends RecipeJS {
        @Override
        public void serialize() {
            super.serialize();
            // 无论通过 productivebees.incubation 还是 productivebees_js.incubation 注册，统一落盘为 productivebees_js:incubation
            json.addProperty("type", ProductiveBeesJS.MOD_ID + ":incubation");
            if (json.has("catalyst") && json.get("catalyst").isJsonObject() && json.getAsJsonObject("catalyst").size() == 0) {
                json.remove("catalyst");
            }
        }
    }

    public static final RecipeSchema CUSTOM_INCUBATION = new RecipeSchema(
            CustomIncubationRecipeJS.class,
            CustomIncubationRecipeJS::new,
            INCUBATION_OUTPUT,
            INCUBATION_INPUT,
            INCUBATION_CATALYST,
            INCUBATION_INPUT_COUNT,
            INCUBATION_CATALYST_COUNT,
            INCUBATION_TIME,
            INCUBATION_ENERGY
    ).constructor(INCUBATION_OUTPUT, INCUBATION_INPUT)
            .constructor(INCUBATION_OUTPUT, INCUBATION_INPUT, INCUBATION_CATALYST)
            .constructor(INCUBATION_OUTPUT, INCUBATION_INPUT, INCUBATION_CATALYST, INCUBATION_TIME);

    public static void registerAll(RegisterRecipeSchemasEvent event) {
        var pb = event.namespace("productivebees");
        pb.register("centrifuge", CENTRIFUGE);
        pb.register("advanced_beehive", ADVANCED_BEEHIVE);
        pb.register("bee_breeding", BEE_BREEDING);
        pb.register("bee_conversion", BEE_CONVERSION);
        pb.register("bee_spawning", BEE_SPAWNING);
        pb.register("bee_fishing", BEE_FISHING);
        pb.register("block_conversion", BLOCK_CONVERSION);
        pb.register("item_conversion", ITEM_CONVERSION);
        pb.register("bottler", BOTTLER);
        pb.register("bee_nbt_changer", BEE_NBT_CHANGER);
        var pbjs = event.namespace(ProductiveBeesJS.MOD_ID);
        pbjs.register("incubation", CUSTOM_INCUBATION);
        // 让 event.recipes.productivebees.incubation(...) 直接复用 productivebees_js:incubation 序列化器与类型
        pb.put("incubation", pbjs.get("incubation"));
    }
}
