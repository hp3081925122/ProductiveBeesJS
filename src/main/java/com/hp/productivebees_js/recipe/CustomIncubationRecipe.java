package com.hp.productivebees_js.recipe;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import cy.jdkdigital.productivebees.ProductiveBeesConfig;
import cy.jdkdigital.productivebees.common.recipe.TimedRecipeInterface;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// 真正由 IncubatorBlockEntity 读取并执行的自定义孵化器配方类型（productivebees_js:incubation）。
public final class CustomIncubationRecipe implements Recipe<RecipeInput>, TimedRecipeInterface {
    public final Ingredient input;
    public final int inputCount;
    public final Ingredient catalyst;
    public final int catalystCount;
    public final ItemStack output;
    public final int processingTime;
    public final int energyPerTick;

    public CustomIncubationRecipe(
            Ingredient input,
            int inputCount,
            Ingredient catalyst,
            int catalystCount,
            ItemStack output,
            int processingTime,
            int energyPerTick
    ) {
        this.input = input;
        this.inputCount = Math.max(1, inputCount);
        this.catalyst = catalyst;
        this.catalystCount = Math.max(0, catalystCount);
        this.output = output;
        this.processingTime = Math.max(0, processingTime);
        this.energyPerTick = energyPerTick;
    }

    public boolean matchesSlots(ItemStack inputStack, ItemStack catalystStack) {
        if (inputStack.isEmpty() || inputStack.getCount() < this.inputCount || !this.input.test(inputStack)) {
            return false;
        }
        if (this.catalyst.isEmpty() || this.catalystCount <= 0) {
            return true;
        }
        return !catalystStack.isEmpty() && catalystStack.getCount() >= this.catalystCount && this.catalyst.test(catalystStack);
    }

    @Override
    public int getProcessingTime() {
        return this.processingTime > 0
                ? this.processingTime
                : ProductiveBeesConfig.GENERAL.incubatorProcessingTime.get();
    }

    // 返回每 tick 耗能（若配方未指定，则沿用 Productive Bees 配置项 incubatorPowerUse）
    public int getEnergyPerTick() {
        return this.energyPerTick >= 0
                ? this.energyPerTick
                : ProductiveBeesConfig.GENERAL.incubatorPowerUse.get();
    }

    @Override
    public boolean matches(RecipeInput inv, Level level) {
        if (inv.size() < 2) {
            return false;
        }
        return matchesSlots(inv.getItem(0), inv.getItem(1));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack assemble(RecipeInput inv, HolderLookup.Provider registries) {
        return this.output.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.output;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ProductiveBeesJS.CUSTOM_INCUBATION_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ProductiveBeesJS.CUSTOM_INCUBATION_TYPE.get();
    }

    @Nullable
    public static RecipeHolder<CustomIncubationRecipe> findMatch(@Nullable Level level, ItemStack inputStack, ItemStack catalystStack) {
        if (level == null || inputStack.isEmpty()) {
            return null;
        }
        List<RecipeHolder<CustomIncubationRecipe>> recipes = level.getRecipeManager()
                .getAllRecipesFor(ProductiveBeesJS.CUSTOM_INCUBATION_TYPE.get());
        for (RecipeHolder<CustomIncubationRecipe> holder : recipes) {
            if (holder.value().matchesSlots(inputStack, catalystStack)) {
                return holder;
            }
        }
        return null;
    }

    public static boolean isValidInputItem(@Nullable Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        List<RecipeHolder<CustomIncubationRecipe>> recipes = level.getRecipeManager()
                .getAllRecipesFor(ProductiveBeesJS.CUSTOM_INCUBATION_TYPE.get());
        for (RecipeHolder<CustomIncubationRecipe> holder : recipes) {
            if (holder.value().input.test(stack)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isValidCatalystItem(@Nullable Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        List<RecipeHolder<CustomIncubationRecipe>> recipes = level.getRecipeManager()
                .getAllRecipesFor(ProductiveBeesJS.CUSTOM_INCUBATION_TYPE.get());
        for (RecipeHolder<CustomIncubationRecipe> holder : recipes) {
            CustomIncubationRecipe recipe = holder.value();
            if (!recipe.catalyst.isEmpty() && recipe.catalyst.test(stack)) {
                return true;
            }
        }
        return false;
    }

    public static final class Serializer implements RecipeSerializer<CustomIncubationRecipe> {
        public static final MapCodec<CustomIncubationRecipe> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
                Ingredient.CODEC.fieldOf("input").forGetter(r -> r.input),
                Codec.INT.optionalFieldOf("inputCount", 1).forGetter(r -> r.inputCount),
                Ingredient.CODEC.optionalFieldOf("catalyst", Ingredient.EMPTY).forGetter(r -> r.catalyst),
                Codec.INT.optionalFieldOf("catalystCount", 1).forGetter(r -> r.catalystCount),
                ItemStack.CODEC.fieldOf("output").forGetter(r -> r.output),
                Codec.INT.optionalFieldOf("processingTime", 0).forGetter(r -> r.processingTime),
                Codec.INT.optionalFieldOf("energy", -1).forGetter(r -> r.energyPerTick)
        ).apply(builder, CustomIncubationRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, CustomIncubationRecipe> STREAM_CODEC =
                StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

        @Override
        public MapCodec<CustomIncubationRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CustomIncubationRecipe> streamCodec() {
            return STREAM_CODEC;
        }

        private static void toNetwork(RegistryFriendlyByteBuf buf, CustomIncubationRecipe recipe) {
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.input);
            ByteBufCodecs.VAR_INT.encode(buf, recipe.inputCount);
            Ingredient.CONTENTS_STREAM_CODEC.encode(buf, recipe.catalyst);
            ByteBufCodecs.VAR_INT.encode(buf, recipe.catalystCount);
            ItemStack.STREAM_CODEC.encode(buf, recipe.output);
            ByteBufCodecs.VAR_INT.encode(buf, recipe.processingTime);
            ByteBufCodecs.VAR_INT.encode(buf, recipe.energyPerTick);
        }

        private static CustomIncubationRecipe fromNetwork(RegistryFriendlyByteBuf buf) {
            Ingredient input = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
            int inputCount = ByteBufCodecs.VAR_INT.decode(buf);
            Ingredient catalyst = Ingredient.CONTENTS_STREAM_CODEC.decode(buf);
            int catalystCount = ByteBufCodecs.VAR_INT.decode(buf);
            ItemStack output = ItemStack.STREAM_CODEC.decode(buf);
            int processingTime = ByteBufCodecs.VAR_INT.decode(buf);
            int energy = ByteBufCodecs.VAR_INT.decode(buf);
            return new CustomIncubationRecipe(input, inputCount, catalyst, catalystCount, output, processingTime, energy);
        }
    }
}
