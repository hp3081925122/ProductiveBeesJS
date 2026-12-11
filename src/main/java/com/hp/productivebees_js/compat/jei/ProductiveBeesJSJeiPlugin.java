package com.hp.productivebees_js.compat.jei;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import com.hp.productivebees_js.recipe.CustomIncubationRecipe;
import cy.jdkdigital.productivebees.common.recipe.IncubationRecipe;
import cy.jdkdigital.productivebees.compat.jei.ProductiveBeesJeiPlugin;
import cy.jdkdigital.productivebees.init.ModBlocks;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

// ProductiveBeesJS 可选 JEI 15 插件：合并自定义孵化器配方到原生培育分类，并提供蜂蜜发电机燃料与破坏方块生蜂分类。
@JeiPlugin
public class ProductiveBeesJSJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = new ResourceLocation(ProductiveBeesJS.MOD_ID, "jei_plugin");
    private static final AtomicBoolean LISTENER_REGISTERED = new AtomicBoolean(false);

    @Nullable
    private static volatile IJeiRuntime jeiRuntime;
    private static List<GeneratorFuelJeiCategory.DisplayRecipe> lastGeneratorFuels = List.of();
    private static List<BlockBreakSpawnJeiCategory.DisplayRecipe> lastBlockBreakSpawns = List.of();

    public ProductiveBeesJSJeiPlugin() {
        if (LISTENER_REGISTERED.compareAndSet(false, true)) {
            ProductiveBeesJSRegistry.addClientSyncListener(ProductiveBeesJSJeiPlugin::scheduleRuntimeRefresh);
        }
    }

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new GeneratorFuelJeiCategory(guiHelper),
                new BlockBreakSpawnJeiCategory(guiHelper)
        );
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.HONEY_GENERATOR.get()), GeneratorFuelJeiCategory.TYPE);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<IncubationRecipe> customIncubations = collectCustomIncubations();
        if (!customIncubations.isEmpty()) {
            registration.addRecipes(ProductiveBeesJeiPlugin.INCUBATION_TYPE, customIncubations);
        }

        lastGeneratorFuels = GeneratorFuelJeiCategory.createRecipes();
        lastBlockBreakSpawns = BlockBreakSpawnJeiCategory.createRecipes();
        if (!lastGeneratorFuels.isEmpty()) {
            registration.addRecipes(GeneratorFuelJeiCategory.TYPE, lastGeneratorFuels);
        }
        if (!lastBlockBreakSpawns.isEmpty()) {
            registration.addRecipes(BlockBreakSpawnJeiCategory.TYPE, lastBlockBreakSpawns);
        }
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        jeiRuntime = runtime;
        refreshRuntimeRecipes();
    }

    @Override
    public void onRuntimeUnavailable() {
        jeiRuntime = null;
        lastGeneratorFuels = List.of();
        lastBlockBreakSpawns = List.of();
    }

    private static List<IncubationRecipe> collectCustomIncubations() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.level == null) {
            return List.of();
        }
        List<CustomIncubationRecipe> customRecipes = mc.level.getRecipeManager()
                .getAllRecipesFor(ProductiveBeesJS.CUSTOM_INCUBATION_TYPE.get());
        List<IncubationRecipe> result = new ArrayList<>(customRecipes.size());
        for (CustomIncubationRecipe r : customRecipes) {
            Ingredient displayInput = withDisplayCount(r.input, r.inputCount);
            Ingredient displayCatalyst = r.catalyst.isEmpty() || r.catalystCount <= 0
                    ? Ingredient.EMPTY
                    : withDisplayCount(r.catalyst, r.catalystCount);
            result.add(new IncubationRecipe(r.id, displayInput, displayCatalyst, Ingredient.of(r.output.copy())));
        }
        return result;
    }

    private static Ingredient withDisplayCount(Ingredient ingredient, int count) {
        if (count <= 1 || ingredient.isEmpty()) {
            return ingredient;
        }
        ItemStack[] stacks = Arrays.stream(ingredient.getItems())
                .map(s -> s.copyWithCount(count))
                .toArray(ItemStack[]::new);
        return stacks.length > 0 ? Ingredient.of(stacks) : ingredient;
    }

    private static void scheduleRuntimeRefresh() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null) {
            mc.execute(ProductiveBeesJSJeiPlugin::refreshRuntimeRecipes);
        }
    }

    private static void refreshRuntimeRecipes() {
        IJeiRuntime runtime = jeiRuntime;
        if (runtime == null) {
            return;
        }
        IRecipeManager manager = runtime.getRecipeManager();

        List<GeneratorFuelJeiCategory.DisplayRecipe> nextFuels = GeneratorFuelJeiCategory.createRecipes();
        if (!nextFuels.equals(lastGeneratorFuels)) {
            if (!lastGeneratorFuels.isEmpty()) {
                manager.hideRecipes(GeneratorFuelJeiCategory.TYPE, lastGeneratorFuels);
            }
            if (!nextFuels.isEmpty()) {
                manager.addRecipes(GeneratorFuelJeiCategory.TYPE, nextFuels);
            }
            lastGeneratorFuels = nextFuels;
        }

        List<BlockBreakSpawnJeiCategory.DisplayRecipe> nextSpawns = BlockBreakSpawnJeiCategory.createRecipes();
        if (!nextSpawns.equals(lastBlockBreakSpawns)) {
            if (!lastBlockBreakSpawns.isEmpty()) {
                manager.hideRecipes(BlockBreakSpawnJeiCategory.TYPE, lastBlockBreakSpawns);
            }
            if (!nextSpawns.isEmpty()) {
                manager.addRecipes(BlockBreakSpawnJeiCategory.TYPE, nextSpawns);
            }
            lastBlockBreakSpawns = nextSpawns;
        }
    }
}
