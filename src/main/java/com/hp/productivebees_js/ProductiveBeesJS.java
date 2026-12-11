package com.hp.productivebees_js;

import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.network.SyncRulesPayload;
import com.hp.productivebees_js.recipe.CustomIncubationRecipe;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

// ProductiveBeesJS 模组主入口（26.1.2）：注册自定义孵化器配方类型、网络同步包及运行时事件桥接。
@net.neoforged.fml.common.Mod(ProductiveBeesJS.MOD_ID)
public class ProductiveBeesJS {
    public static final String MOD_ID = "productivebees_js";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<CustomIncubationRecipe>> CUSTOM_INCUBATION_TYPE =
            RECIPE_TYPES.register("incubation", () -> new RecipeType<>() {
                @Override
                public String toString() {
                    return MOD_ID + ":incubation";
                }
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CustomIncubationRecipe>> CUSTOM_INCUBATION_SERIALIZER =
            RECIPE_SERIALIZERS.register("incubation", () -> CustomIncubationRecipe.SERIALIZER);

    public ProductiveBeesJS(IEventBus modEventBus) {
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        modEventBus.addListener(this::registerPayloads);

        NeoForge.EVENT_BUS.register(new ProductiveBeesRuntimeBridge());
        LOGGER.info("[ProductiveBeesJS] 初始化完成，已注册自定义孵化器配方、网络同步与运行时钩子。");
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(MOD_ID).versioned("1");
        registrar.playToClient(
                SyncRulesPayload.TYPE,
                SyncRulesPayload.STREAM_CODEC,
                SyncRulesPayload::handleClient
        );
    }
}
