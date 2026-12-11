package com.hp.productivebees_js.kubejs;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.BeeDefinitionRegistry;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import com.hp.productivebees_js.core.ReloadCacheCleaner;
import com.hp.productivebees_js.kubejs.binding.ProductiveBeesBinding;
import com.hp.productivebees_js.kubejs.event.RegisterBeesEventJS;
import com.hp.productivebees_js.kubejs.event.RegisterBlockBreakSpawnsEventJS;
import com.hp.productivebees_js.kubejs.event.RegisterCustomFlowersEventJS;
import com.hp.productivebees_js.kubejs.event.RegisterGeneratorFuelsEventJS;
import com.hp.productivebees_js.kubejs.recipe.BeeIdRecipeComponent;
import com.hp.productivebees_js.kubejs.recipe.BiomeListRecipeComponent;
import com.hp.productivebees_js.kubejs.recipe.ChancedOutputRecipeComponent;
import com.hp.productivebees_js.kubejs.recipe.CombAwareIngredientComponent;
import com.hp.productivebees_js.kubejs.recipe.ProductiveBeesRecipeSchemas;
import cy.jdkdigital.productivebees.init.ModDataComponents;
import cy.jdkdigital.productivebees.util.GeneGroup;
import dev.latvian.mods.kubejs.client.LangKubeEvent;
import dev.latvian.mods.kubejs.event.EventGroupRegistry;
import dev.latvian.mods.kubejs.generator.KubeDataGenerator;
import dev.latvian.mods.kubejs.plugin.ClassFilter;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.plugin.builtin.event.ServerEvents;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentTypeRegistry;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.latvian.mods.kubejs.script.DataComponentTypeInfoRegistry;
import dev.latvian.mods.kubejs.script.ScriptManager;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.script.data.GeneratedDataStage;
import dev.latvian.mods.rhino.type.TypeInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

// ProductiveBeesJS 的 KubeJS 7 核心插件入口：注册 11 大配方 Schema、自定义配方组件、事件组、全局绑定、语言生成与热重载管线。
public class ProductiveBeesJSPlugin implements KubeJSPlugin {
    @Override
    public void registerRecipeComponents(RecipeComponentTypeRegistry registry) {
        registry.register(BeeIdRecipeComponent.TYPE);
        registry.register(CombAwareIngredientComponent.TYPE);
        registry.register(CombAwareIngredientComponent.OPTIONAL_TYPE);
        registry.register(ChancedOutputRecipeComponent.TYPE);
        registry.register(BiomeListRecipeComponent.TYPE);
    }

    @Override
    public void registerRecipeSchemas(RecipeSchemaRegistry registry) {
        ProductiveBeesRecipeSchemas.registerAll(registry);
    }

    @Override
    public void registerEvents(EventGroupRegistry registry) {
        registry.register(ProductiveBeesEvents.GROUP);
    }

    @Override
    public void registerBindings(BindingRegistry bindings) {
        bindings.add("ProductiveBees", ProductiveBeesBinding.class);
    }

    @Override
    public void registerDataComponentTypeDescriptions(DataComponentTypeInfoRegistry registry) {
        registry.register(ModDataComponents.BEE_TYPE.get(), TypeInfo.of(ResourceLocation.class));
        registry.register(ModDataComponents.BEE_TYPE_LIST.get(), TypeInfo.RAW_LIST.withParams(TypeInfo.of(ResourceLocation.class)));
        registry.register(ModDataComponents.NEST_BLOCK.get(), TypeInfo.of(ResourceLocation.class));
        registry.register(ModDataComponents.BEE_NAME.get(), TypeInfo.STRING);
        registry.register(ModDataComponents.POSITION.get(), TypeInfo.of(BlockPos.class));
        registry.register(ModDataComponents.GENE_GROUP.get(), TypeInfo.of(GeneGroup.class));
        registry.register(ModDataComponents.GENE_GROUP_LIST.get(), TypeInfo.RAW_LIST.withParams(TypeInfo.of(GeneGroup.class)));
    }

    @Override
    public void registerClasses(ClassFilter filter) {
        filter.allow("com.hp.productivebees_js.kubejs");
        filter.allow("com.hp.productivebees_js.core");
        filter.allow("com.hp.productivebees_js.recipe");
        filter.allow("cy.jdkdigital.productivebees.util");
        filter.allow("cy.jdkdigital.productivebees.common.recipe");
        filter.allow("cy.jdkdigital.productivelib.common.recipe");
    }

    @Override
    public void afterScriptsLoaded(ScriptManager manager) {
        if (manager.scriptType == ScriptType.STARTUP) {
            RegisterBeesEventJS startupBees = new RegisterBeesEventJS();
            if (ProductiveBeesEvents.REGISTER_BEES.hasListeners()) {
                try {
                    ProductiveBeesEvents.REGISTER_BEES.post(ScriptType.STARTUP, startupBees);
                } catch (Exception ex) {
                    ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] 执行 ProductiveBeesEvents.registerBees 启动脚本时出错", ex);
                }
            }
            BeeDefinitionRegistry.setStartupSnapshot(startupBees.toSnapshot());
        } else if (manager.scriptType == ScriptType.SERVER) {
            reloadServerRegistries();
            ReloadCacheCleaner.clearAllStaticCaches();

            ServerEvents.GENERATE_DATA.listenJava(ScriptType.SERVER, GeneratedDataStage.LAST, event -> {
                if (event instanceof KubeDataGenerator generator) {
                    RegisterBeesEventJS.emitAutoRecipes(generator, BeeDefinitionRegistry.getEffectiveSnapshot());
                }
                return null;
            });
        }
    }

    @Override
    public void generateLang(LangKubeEvent event) {
        RegisterBeesEventJS.emitLang(event, BeeDefinitionRegistry.getStartupSnapshot());
    }

    // 每次服务端脚本加载/重载后刷新蜜蜂热重载覆写、蜂蜜发电机燃料、方块破坏生蜂与额外花朵规则
    private static void reloadServerRegistries() {
        RegisterBeesEventJS serverBees = new RegisterBeesEventJS();
        if (ProductiveBeesEvents.SERVER_BEES.hasListeners()) {
            try {
                ProductiveBeesEvents.SERVER_BEES.post(ScriptType.SERVER, serverBees);
            } catch (Exception ex) {
                ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] 执行 ProductiveBeesEvents.serverBees 时出错", ex);
            }
        }
        BeeDefinitionRegistry.setServerSnapshot(serverBees.toSnapshot());

        RegisterGeneratorFuelsEventJS fuels = new RegisterGeneratorFuelsEventJS();
        if (ProductiveBeesEvents.GENERATOR_FUELS.hasListeners()) {
            try {
                ProductiveBeesEvents.GENERATOR_FUELS.post(ScriptType.SERVER, fuels);
            } catch (Exception ex) {
                ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] 执行 ProductiveBeesEvents.registerGeneratorFuels 时出错", ex);
            }
        }

        RegisterBlockBreakSpawnsEventJS breakSpawns = new RegisterBlockBreakSpawnsEventJS();
        if (ProductiveBeesEvents.BLOCK_BREAK_SPAWNS.hasListeners()) {
            try {
                ProductiveBeesEvents.BLOCK_BREAK_SPAWNS.post(ScriptType.SERVER, breakSpawns);
            } catch (Exception ex) {
                ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] 执行 ProductiveBeesEvents.registerBlockBreakSpawns 时出错", ex);
            }
        }

        RegisterCustomFlowersEventJS flowers = new RegisterCustomFlowersEventJS();
        if (ProductiveBeesEvents.CUSTOM_FLOWERS.hasListeners()) {
            try {
                ProductiveBeesEvents.CUSTOM_FLOWERS.post(ScriptType.SERVER, flowers);
            } catch (Exception ex) {
                ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] 执行 ProductiveBeesEvents.registerCustomFlowers 时出错", ex);
            }
        }

        ProductiveBeesJSRegistry.Snapshot snapshot = new ProductiveBeesJSRegistry.Snapshot(
                fuels.getFluidFuels(),
                fuels.getItemFuels(),
                fuels.isDisableDefaultHoney(),
                fuels.isDisableDefaultItems(),
                breakSpawns.buildRules(),
                breakSpawns.isDisableDefaultSugarbag(),
                breakSpawns.isDisableDefaultUtheric(),
                flowers.getRules()
        );
        ProductiveBeesJSRegistry.setServerSnapshot(snapshot);
    }
}
