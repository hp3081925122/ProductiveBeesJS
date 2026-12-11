package com.hp.productivebees_js.kubejs.recipe;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.mojang.datafixers.util.Either;
import cy.jdkdigital.productivelib.common.recipe.TagOutputRecipe;
import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.BlockStateComponent;
import dev.latvian.mods.kubejs.recipe.component.BooleanComponent;
import dev.latvian.mods.kubejs.recipe.component.ComponentRole;
import dev.latvian.mods.kubejs.recipe.component.ItemStackComponent;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.component.SizedFluidIngredientComponent;
import dev.latvian.mods.kubejs.recipe.component.StringComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.List;

// 集中定义并注册 Productive Bees 全部 10 大本体配方 Schema 及 ProductiveBeesJS 自定义孵化器配方 Schema。
public final class ProductiveBeesRecipeSchemas {
    private ProductiveBeesRecipeSchemas() {
    }

    // 1. 离心机配方（productivebees:centrifuge）
    public static final RecipeKey<List<TagOutputRecipe.ChancedOutput>> CENTRIFUGE_OUTPUTS =
            ChancedOutputRecipeComponent.TYPE.instance().asListOrSelf().key("outputs", ComponentRole.OUTPUT);
    public static final RecipeKey<Ingredient> CENTRIFUGE_INGREDIENT =
            CombAwareIngredientComponent.TYPE.instance().key("ingredient", ComponentRole.INPUT);
    public static final RecipeKey<SizedFluidIngredient> CENTRIFUGE_FLUID =
            SizedFluidIngredientComponent.OPTIONAL_FLAT.instance().key("fluid", ComponentRole.OUTPUT).defaultOptional();
    public static final RecipeKey<Integer> CENTRIFUGE_TIME =
            NumberComponent.INT.key("processingTime", ComponentRole.OTHER).optional(0);

    public static final RecipeSchema CENTRIFUGE = new RecipeSchema(
            CENTRIFUGE_OUTPUTS,
            CENTRIFUGE_INGREDIENT,
            CENTRIFUGE_FLUID,
            CENTRIFUGE_TIME
    ).constructor(CENTRIFUGE_OUTPUTS, CENTRIFUGE_INGREDIENT)
            .constructor(CENTRIFUGE_OUTPUTS, CENTRIFUGE_INGREDIENT, CENTRIFUGE_FLUID)
            .constructor(CENTRIFUGE_OUTPUTS, CENTRIFUGE_INGREDIENT, CENTRIFUGE_FLUID, CENTRIFUGE_TIME);

    // 2. 高级蜂箱蜜蜂产出配方（productivebees:advanced_beehive）
    public static final RecipeKey<List<TagOutputRecipe.ChancedOutput>> HIVE_RESULTS =
            ChancedOutputRecipeComponent.TYPE.instance().asListOrSelf().key("results", ComponentRole.OUTPUT);
    public static final RecipeKey<String> HIVE_BEE =
            BeeIdRecipeComponent.TYPE.instance().key("ingredient", ComponentRole.INPUT);

    public static final RecipeSchema ADVANCED_BEEHIVE = new RecipeSchema(HIVE_RESULTS, HIVE_BEE);

    // 3. 蜜蜂交配/繁殖室配方（productivebees:bee_breeding）
    public static final RecipeKey<String> BREEDING_OFFSPRING =
            BeeIdRecipeComponent.TYPE.instance().key("offspring", ComponentRole.OUTPUT);
    public static final RecipeKey<String> BREEDING_PARENT1 =
            BeeIdRecipeComponent.TYPE.instance().key("parent1", ComponentRole.INPUT);
    public static final RecipeKey<String> BREEDING_PARENT2 =
            BeeIdRecipeComponent.TYPE.instance().key("parent2", ComponentRole.INPUT);
    public static final RecipeKey<Float> BREEDING_DEATH_CHANCE =
            NumberComponent.FLOAT.key("parentDeathChance", ComponentRole.OTHER).optional(0.0f);

    public static final RecipeSchema BEE_BREEDING = new RecipeSchema(
            BREEDING_OFFSPRING,
            BREEDING_PARENT1,
            BREEDING_PARENT2,
            BREEDING_DEATH_CHANCE
    ).constructor(BREEDING_OFFSPRING, BREEDING_PARENT1, BREEDING_PARENT2)
            .constructor(BREEDING_OFFSPRING, BREEDING_PARENT1, BREEDING_PARENT2, BREEDING_DEATH_CHANCE);

    // 4. 物品右键转化蜜蜂配方（productivebees:bee_conversion）
    public static final RecipeKey<String> CONVERSION_RESULT =
            BeeIdRecipeComponent.TYPE.instance().key("result", ComponentRole.OUTPUT);
    public static final RecipeKey<String> CONVERSION_SOURCE =
            BeeIdRecipeComponent.TYPE.instance().key("source", ComponentRole.INPUT);
    public static final RecipeKey<Ingredient> CONVERSION_ITEM =
            CombAwareIngredientComponent.TYPE.instance().key("item", ComponentRole.INPUT);
    public static final RecipeKey<Float> CONVERSION_CHANCE =
            NumberComponent.FLOAT.key("chance", ComponentRole.OTHER).optional(1.0f);

    public static final RecipeSchema BEE_CONVERSION = new RecipeSchema(
            CONVERSION_RESULT,
            CONVERSION_SOURCE,
            CONVERSION_ITEM,
            CONVERSION_CHANCE
    ).constructor(CONVERSION_RESULT, CONVERSION_SOURCE, CONVERSION_ITEM)
            .constructor(CONVERSION_RESULT, CONVERSION_SOURCE, CONVERSION_ITEM, CONVERSION_CHANCE);

    // 5. 独居蜂巢诱捕生成配方（productivebees:bee_spawning）
    public static final RecipeKey<List<String>> SPAWNING_RESULTS =
            BeeIdRecipeComponent.TYPE.instance().asListOrSelf().key("results", ComponentRole.OUTPUT);
    public static final RecipeKey<Ingredient> SPAWNING_NEST =
            CombAwareIngredientComponent.TYPE.instance().key("ingredient", ComponentRole.INPUT);
    public static final RecipeKey<Either<String, List<String>>> SPAWNING_BIOMES =
            BiomeListRecipeComponent.TYPE.instance().key("biomes", ComponentRole.OTHER).optional(BiomeListRecipeComponent.EMPTY);
    public static final RecipeKey<Ingredient> SPAWNING_ITEM =
            CombAwareIngredientComponent.OPTIONAL_TYPE.instance().key("spawn_item", ComponentRole.INPUT).defaultOptional();

    public static final RecipeSchema BEE_SPAWNING = new RecipeSchema(
            SPAWNING_RESULTS,
            SPAWNING_NEST,
            SPAWNING_BIOMES,
            SPAWNING_ITEM
    ).constructor(SPAWNING_RESULTS, SPAWNING_NEST)
            .constructor(SPAWNING_RESULTS, SPAWNING_NEST, SPAWNING_BIOMES)
            .constructor(SPAWNING_RESULTS, SPAWNING_NEST, SPAWNING_BIOMES, SPAWNING_ITEM);

    // 6. 钓鱼钓出蜜蜂配方（productivebees:bee_fishing）
    public static final RecipeKey<String> FISHING_BEE =
            BeeIdRecipeComponent.TYPE.instance().key("bee", ComponentRole.OUTPUT);
    public static final RecipeKey<Either<String, List<String>>> FISHING_BIOMES =
            BiomeListRecipeComponent.TYPE.instance().key("biomes", ComponentRole.OTHER).optional(BiomeListRecipeComponent.EMPTY);
    public static final RecipeKey<Float> FISHING_CHANCE =
            NumberComponent.FLOAT.key("chance", ComponentRole.OTHER).optional(1.0f);

    public static final RecipeSchema BEE_FISHING = new RecipeSchema(
            FISHING_BEE,
            FISHING_BIOMES,
            FISHING_CHANCE
    ).constructor(FISHING_BEE, FISHING_BIOMES)
            .constructor(FISHING_BEE, FISHING_BIOMES, FISHING_CHANCE);

    // 7. 蜜蜂采蜜转化方块配方（productivebees:block_conversion）
    public static final RecipeKey<List<String>> BLOCK_CONV_BEES =
            BeeIdRecipeComponent.TYPE.instance().asListOrSelf().key("bees", ComponentRole.INPUT);
    public static final RecipeKey<BlockState> BLOCK_CONV_FROM =
            BlockStateComponent.OPTIONAL_BLOCK.instance().key("from", ComponentRole.INPUT).defaultOptional();
    public static final RecipeKey<BlockState> BLOCK_CONV_TO =
            BlockStateComponent.OPTIONAL_BLOCK.instance().key("to", ComponentRole.OUTPUT);
    public static final RecipeKey<Ingredient> BLOCK_CONV_INPUT =
            CombAwareIngredientComponent.OPTIONAL_TYPE.instance().key("input", ComponentRole.INPUT).defaultOptional();
    public static final RecipeKey<Float> BLOCK_CONV_CHANCE =
            NumberComponent.FLOAT.key("chance", ComponentRole.OTHER).optional(1.0f);
    public static final RecipeKey<Ingredient> BLOCK_CONV_FROM_DISPLAY =
            CombAwareIngredientComponent.OPTIONAL_TYPE.instance().key("from_display", ComponentRole.OTHER).defaultOptional();
    public static final RecipeKey<Ingredient> BLOCK_CONV_TO_DISPLAY =
            CombAwareIngredientComponent.OPTIONAL_TYPE.instance().key("to_display", ComponentRole.OTHER).defaultOptional();
    public static final RecipeKey<Boolean> BLOCK_CONV_POLLINATES =
            BooleanComponent.BOOLEAN.instance().key("pollinates", ComponentRole.OTHER).optional(false);

    public static final RecipeSchema BLOCK_CONVERSION = new RecipeSchema(
            BLOCK_CONV_BEES,
            BLOCK_CONV_TO,
            BLOCK_CONV_FROM,
            BLOCK_CONV_INPUT,
            BLOCK_CONV_CHANCE,
            BLOCK_CONV_FROM_DISPLAY,
            BLOCK_CONV_TO_DISPLAY,
            BLOCK_CONV_POLLINATES
    ).constructor(BLOCK_CONV_BEES, BLOCK_CONV_FROM, BLOCK_CONV_TO)
            .constructor(BLOCK_CONV_BEES, BLOCK_CONV_FROM, BLOCK_CONV_TO, BLOCK_CONV_CHANCE);

    // 8. 蜜蜂喂食槽物品转化配方（productivebees:item_conversion）
    public static final RecipeKey<ItemStack> ITEM_CONV_RESULT =
            ItemStackComponent.ITEM_STACK.instance().key("result", ComponentRole.OUTPUT);
    public static final RecipeKey<List<String>> ITEM_CONV_BEES =
            BeeIdRecipeComponent.TYPE.instance().asListOrSelf().key("bees", ComponentRole.INPUT);
    public static final RecipeKey<Ingredient> ITEM_CONV_INGREDIENTS =
            CombAwareIngredientComponent.TYPE.instance().key("ingredients", ComponentRole.INPUT);
    public static final RecipeKey<Float> ITEM_CONV_CHANCE =
            NumberComponent.FLOAT.key("chance", ComponentRole.OTHER).optional(1.0f);
    public static final RecipeKey<Boolean> ITEM_CONV_POLLINATES =
            BooleanComponent.BOOLEAN.instance().key("pollinates", ComponentRole.OTHER).optional(false);

    public static final RecipeSchema ITEM_CONVERSION = new RecipeSchema(
            ITEM_CONV_RESULT,
            ITEM_CONV_BEES,
            ITEM_CONV_INGREDIENTS,
            ITEM_CONV_CHANCE,
            ITEM_CONV_POLLINATES
    ).constructor(ITEM_CONV_RESULT, ITEM_CONV_BEES, ITEM_CONV_INGREDIENTS)
            .constructor(ITEM_CONV_RESULT, ITEM_CONV_BEES, ITEM_CONV_INGREDIENTS, ITEM_CONV_CHANCE);

    // 9. 装瓶机流体灌装配方（productivebees:bottler）
    public static final RecipeKey<ItemStack> BOTTLER_RESULT =
            ItemStackComponent.ITEM_STACK.instance().key("result", ComponentRole.OUTPUT);
    public static final RecipeKey<SizedFluidIngredient> BOTTLER_FLUID =
            SizedFluidIngredientComponent.FLAT.instance().key("fluid", ComponentRole.INPUT);
    public static final RecipeKey<Ingredient> BOTTLER_INGREDIENT =
            CombAwareIngredientComponent.TYPE.instance().key("ingredient", ComponentRole.INPUT);

    public static final RecipeSchema BOTTLER = new RecipeSchema(
            BOTTLER_RESULT,
            BOTTLER_FLUID,
            BOTTLER_INGREDIENT
    );

    // 10. 蜜蜂修改喂食槽物品 NBT 数值配方（productivebees:bee_nbt_changer）
    public static final RecipeKey<String> NBT_BEE =
            BeeIdRecipeComponent.TYPE.instance().key("bee", ComponentRole.INPUT);
    public static final RecipeKey<Ingredient> NBT_ITEM =
            CombAwareIngredientComponent.TYPE.instance().key("item", ComponentRole.INPUT);
    public static final RecipeKey<String> NBT_ATTRIBUTE =
            StringComponent.STRING.instance().key("attribute", ComponentRole.OTHER);
    public static final RecipeKey<String> NBT_METHOD =
            StringComponent.STRING.instance().key("method", ComponentRole.OTHER);
    public static final RecipeKey<Integer> NBT_VALUE =
            NumberComponent.INT.key("value", ComponentRole.OTHER).optional(0);
    public static final RecipeKey<Integer> NBT_MIN =
            NumberComponent.INT.key("min", ComponentRole.OTHER).optional(0);
    public static final RecipeKey<Integer> NBT_MAX =
            NumberComponent.INT.key("max", ComponentRole.OTHER).optional(100);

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

    // 11. 真正可执行的自定义孵化器配方（productivebees_js:incubation，同时提供 productivebees:incubation 便捷别名）
    public static final RecipeKey<ItemStack> INCUBATION_OUTPUT =
            ItemStackComponent.ITEM_STACK.instance().key("output", ComponentRole.OUTPUT);
    public static final RecipeKey<Ingredient> INCUBATION_INPUT =
            CombAwareIngredientComponent.TYPE.instance().key("input", ComponentRole.INPUT);
    public static final RecipeKey<Ingredient> INCUBATION_CATALYST =
            CombAwareIngredientComponent.OPTIONAL_TYPE.instance().key("catalyst", ComponentRole.INPUT).optional(Ingredient.EMPTY);
    public static final RecipeKey<Integer> INCUBATION_INPUT_COUNT =
            NumberComponent.INT.key("inputCount", ComponentRole.OTHER).optional(1);
    public static final RecipeKey<Integer> INCUBATION_CATALYST_COUNT =
            NumberComponent.INT.key("catalystCount", ComponentRole.OTHER).optional(1);
    public static final RecipeKey<Integer> INCUBATION_TIME =
            NumberComponent.INT.key("processingTime", ComponentRole.OTHER).optional(0);
    public static final RecipeKey<Integer> INCUBATION_ENERGY =
            NumberComponent.INT.key("energy", ComponentRole.OTHER).optional(-1);

    private static final ResourceLocation CUSTOM_INCUBATION_ID =
            ResourceLocation.fromNamespaceAndPath(ProductiveBeesJS.MOD_ID, "incubation");

    public static final RecipeSchema CUSTOM_INCUBATION = new RecipeSchema(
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

    // 映射到 productivebees:incubation 命名空间的别名 Schema，最终序列化为 productivebees_js:incubation 以免触碰本体有缺陷的 Codec
    public static final RecipeSchema PB_INCUBATION_ALIAS = new RecipeSchema(
            INCUBATION_OUTPUT,
            INCUBATION_INPUT,
            INCUBATION_CATALYST,
            INCUBATION_INPUT_COUNT,
            INCUBATION_CATALYST_COUNT,
            INCUBATION_TIME,
            INCUBATION_ENERGY
    ).typeOverride(CUSTOM_INCUBATION_ID)
            .constructor(INCUBATION_OUTPUT, INCUBATION_INPUT)
            .constructor(INCUBATION_OUTPUT, INCUBATION_INPUT, INCUBATION_CATALYST)
            .constructor(INCUBATION_OUTPUT, INCUBATION_INPUT, INCUBATION_CATALYST, INCUBATION_TIME);

    public static void registerAll(RecipeSchemaRegistry registry) {
        var pb = registry.namespace("productivebees");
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
        pb.register("incubation", PB_INCUBATION_ALIAS);

        registry.register(CUSTOM_INCUBATION_ID, CUSTOM_INCUBATION);
    }
}
