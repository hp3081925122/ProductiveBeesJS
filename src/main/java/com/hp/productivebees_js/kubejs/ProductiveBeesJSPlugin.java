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
import com.hp.productivebees_js.kubejs.recipe.ProductiveBeesRecipeSchemas;
import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.client.LangEventJS;
import dev.latvian.mods.kubejs.generator.DataJsonGenerator;
import dev.latvian.mods.kubejs.recipe.schema.RegisterRecipeSchemasEvent;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.util.ClassFilter;

// ProductiveBeesJS 的 KubeJS 6 核心插件入口（1.20.1 Forge）：注册 11 大配方 Schema、事件组、全局绑定、语言生成与热重载管线。
public class ProductiveBeesJSPlugin extends KubeJSPlugin {
    @Override
    public void registerEvents() {
        ProductiveBeesEvents.GROUP.register();
    }

    @Override
    public void registerBindings(BindingsEvent event) {
        event.add("ProductiveBees", ProductiveBeesBinding.class);
    }

    @Override
    public void registerRecipeSchemas(RegisterRecipeSchemasEvent event) {
        ProductiveBeesRecipeSchemas.registerAll(event);
    }

    @Override
    public void registerClasses(ScriptType type, ClassFilter filter) {
        filter.allow("com.hp.productivebees_js.kubejs");
        filter.allow("com.hp.productivebees_js.core");
        filter.allow("com.hp.productivebees_js.recipe");
        filter.allow("cy.jdkdigital.productivebees.util");
        filter.allow("cy.jdkdigital.productivebees.common.recipe");
        filter.allow("cy.jdkdigital.productivelib.common.recipe");
    }

    private static volatile boolean startupBeesLoaded = false;

    // 幂等触发 startup_scripts 中的 registerBees 事件，确保无论 generateLang 还是 afterInit 先执行都能拿到完整声明式蜜蜂快照
    private static synchronized void ensureStartupBeesLoaded() {
        if (startupBeesLoaded) {
            return;
        }
        startupBeesLoaded = true;
        RegisterBeesEventJS startupBees = new RegisterBeesEventJS();
        if (ProductiveBeesEvents.REGISTER_BEES.hasListeners()) {
            try {
                ProductiveBeesEvents.REGISTER_BEES.post(ScriptType.STARTUP, startupBees);
            } catch (Exception ex) {
                ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] 执行 ProductiveBeesEvents.registerBees 启动脚本时出错", ex);
            }
        }
        BeeDefinitionRegistry.setStartupSnapshot(startupBees.toSnapshot());
    }

    @Override
    public void afterInit() {
        ensureStartupBeesLoaded();
    }

    @Override
    public void generateLang(LangEventJS event) {
        ensureStartupBeesLoaded();
        RegisterBeesEventJS.emitLang(event, BeeDefinitionRegistry.getStartupSnapshot());
    }

    @Override
    public void onServerReload() {
        reloadServerRegistries();
        ReloadCacheCleaner.clearAllStaticCaches();
    }

    @Override
    public void generateDataJsons(DataJsonGenerator generator) {
        reloadServerRegistries();
        ReloadCacheCleaner.clearAllStaticCaches();
        RegisterBeesEventJS.emitAutoRecipes(generator, BeeDefinitionRegistry.getEffectiveSnapshot());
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
