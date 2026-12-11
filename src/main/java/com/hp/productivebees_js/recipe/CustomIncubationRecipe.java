package com.hp.productivebees_js.recipe;

import com.google.gson.JsonObject;
import com.hp.productivebees_js.ProductiveBeesJS;
import cy.jdkdigital.productivebees.ProductiveBeesConfig;
import cy.jdkdigital.productivebees.common.recipe.TimedRecipeInterface;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

// 真正由 IncubatorBlockEntity 读取并执行的自定义孵化器配方类型（productivebees_js:incubation）。
public final class CustomIncubationRecipe implements Recipe<Container>, TimedRecipeInterface {
    public final ResourceLocation id;
    public final Ingredient input;
    public final int inputCount;
    public final Ingredient catalyst;
    public final int catalystCount;
    public final ItemStack output;
    public final int processingTime;
    public final int energyPerTick;

    public CustomIncubationRecipe(
            ResourceLocation id,
            Ingredient input,
            int inputCount,
            Ingredient catalyst,
            int catalystCount,
            ItemStack output,
            int processingTime,
            int energyPerTick
    ) {
        this.id = id;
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
    public boolean matches(Container inv, Level level) {
        if (inv.getContainerSize() < 2) {
            return false;
        }
        return matchesSlots(inv.getItem(0), inv.getItem(1));
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack assemble(Container inv, RegistryAccess registries) {
        return this.output.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return this.output;
    }

    @Override
    public ResourceLocation getId() {
        return this.id;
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
    public static CustomIncubationRecipe findMatch(@Nullable Level level, ItemStack inputStack, ItemStack catalystStack) {
        if (level == null || inputStack.isEmpty()) {
            return null;
        }
        List<CustomIncubationRecipe> recipes = level.getRecipeManager()
                .getAllRecipesFor(ProductiveBeesJS.CUSTOM_INCUBATION_TYPE.get());
        for (CustomIncubationRecipe recipe : recipes) {
            if (recipe.matchesSlots(inputStack, catalystStack)) {
                return recipe;
            }
        }
        return null;
    }

    public static boolean isValidInputItem(@Nullable Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        List<CustomIncubationRecipe> recipes = level.getRecipeManager()
                .getAllRecipesFor(ProductiveBeesJS.CUSTOM_INCUBATION_TYPE.get());
        for (CustomIncubationRecipe recipe : recipes) {
            if (recipe.input.test(stack)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isValidCatalystItem(@Nullable Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        List<CustomIncubationRecipe> recipes = level.getRecipeManager()
                .getAllRecipesFor(ProductiveBeesJS.CUSTOM_INCUBATION_TYPE.get());
        for (CustomIncubationRecipe recipe : recipes) {
            if (!recipe.catalyst.isEmpty() && recipe.catalyst.test(stack)) {
                return true;
            }
        }
        return false;
    }

    public static final class Serializer implements RecipeSerializer<CustomIncubationRecipe> {
        @Override
        public CustomIncubationRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
            Ingredient input = Ingredient.fromJson(json.get("input"));
            int inputCount = GsonHelper.getAsInt(json, "inputCount", 1);
            Ingredient catalyst = json.has("catalyst") && !json.get("catalyst").isJsonNull()
                    ? Ingredient.fromJson(json.get("catalyst"))
                    : Ingredient.EMPTY;
            int catalystCount = GsonHelper.getAsInt(json, "catalystCount", 1);
            ItemStack output = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "output"));
            int processingTime = GsonHelper.getAsInt(json, "processingTime", 0);
            int energy = GsonHelper.getAsInt(json, "energy", -1);
            return new CustomIncubationRecipe(recipeId, input, inputCount, catalyst, catalystCount, output, processingTime, energy);
        }

        @Override
        public @Nullable CustomIncubationRecipe fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buf) {
            Ingredient input = Ingredient.fromNetwork(buf);
            int inputCount = buf.readVarInt();
            Ingredient catalyst = Ingredient.fromNetwork(buf);
            int catalystCount = buf.readVarInt();
            ItemStack output = buf.readItem();
            int processingTime = buf.readVarInt();
            int energy = buf.readVarInt();
            return new CustomIncubationRecipe(recipeId, input, inputCount, catalyst, catalystCount, output, processingTime, energy);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CustomIncubationRecipe recipe) {
            recipe.input.toNetwork(buf);
            buf.writeVarInt(recipe.inputCount);
            recipe.catalyst.toNetwork(buf);
            buf.writeVarInt(recipe.catalystCount);
            buf.writeItem(recipe.output);
            buf.writeVarInt(recipe.processingTime);
            buf.writeVarInt(recipe.energyPerTick);
        }
    }
}
