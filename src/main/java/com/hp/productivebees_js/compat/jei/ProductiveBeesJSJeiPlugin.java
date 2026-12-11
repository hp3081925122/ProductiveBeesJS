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
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

// ProductiveBeesJS 可选 JEI 插件（26.1.2）：
// 1. 将服务端同步的自定义孵化器配方（productivebees_js:incubation）直接展示在原生孵化器分类中，支持 /reload 热刷新；
// 2. 提供蜂蜜发电机自定义燃料与方块破坏生蜂规则展示分类，支持 /reload 热刷新。
@JeiPlugin
public class ProductiveBeesJSJeiPlugin implements IModPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath(ProductiveBeesJS.MOD_ID, "jei_plugin");
    private static final AtomicBoolean LISTENER_REGISTERED = new AtomicBoolean(false);

    @Nullable
    private static volatile IJeiRuntime jeiRuntime;
    private static List<IncubationRecipe> lastCustomIncubations = List.of();
    private static List<GeneratorFuelJeiCategory.DisplayRecipe> lastGeneratorFuels = List.of();
    private static List<BlockBreakSpawnJeiCategory.DisplayRecipe> lastBlockBreakSpawns = List.of();

    public ProductiveBeesJSJeiPlugin() {
        if (LISTENER_REGISTERED.compareAndSet(false, true)) {
            ProductiveBeesJSRegistry.addClientSyncListener(ProductiveBeesJSJeiPlugin::scheduleRuntimeRefresh);
        }
    }

    @Override
    public Identifier getPluginUid() {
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
        registration.addCraftingStation(GeneratorFuelJeiCategory.TYPE, ModBlocks.HONEY_GENERATOR.get());
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        // 1. 将自定义孵化器配方合并展示到本体原生孵化器分类
        lastCustomIncubations = collectCustomIncubations();
        if (!lastCustomIncubations.isEmpty()) {
            registration.addRecipes(ProductiveBeesJeiPlugin.INCUBATION_TYPE, lastCustomIncubations);
        }

        // 2. 展示热重载自定义规则分类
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
        lastCustomIncubations = List.of();
        lastGeneratorFuels = List.of();
        lastBlockBreakSpawns = List.of();
    }

    private static List<IncubationRecipe> collectCustomIncubations() {
        List<CustomIncubationRecipe> synced = CustomIncubationRecipe.getClientSyncedRecipes();
        if (synced.isEmpty()) {
            return List.of();
        }
        List<IncubationRecipe> result = new ArrayList<>(synced.size());
        for (CustomIncubationRecipe r : synced) {
            if (r.output.isEmpty()) {
                continue;
            }
            Ingredient displayCatalyst = r.hasCatalyst() ? r.catalyst.get() : Ingredient.of();
            result.add(new IncubationRecipe(
                    r.input,
                    displayCatalyst,
                    ItemStackTemplate.fromNonEmptyStack(r.output),
                    r.getProcessingTime()
            ));
        }
        return result;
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

        List<IncubationRecipe> nextIncubations = collectCustomIncubations();
        if (!lastCustomIncubations.isEmpty()) {
            manager.hideRecipes(ProductiveBeesJeiPlugin.INCUBATION_TYPE, lastCustomIncubations);
        }
        if (!nextIncubations.isEmpty()) {
            manager.addRecipes(ProductiveBeesJeiPlugin.INCUBATION_TYPE, nextIncubations);
        }
        lastCustomIncubations = nextIncubations;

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
