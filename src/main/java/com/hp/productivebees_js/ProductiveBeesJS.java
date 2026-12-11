package com.hp.productivebees_js;

import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.network.SyncRulesPayload;
import com.hp.productivebees_js.recipe.CustomIncubationRecipe;
import com.mojang.logging.LogUtils;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

// ProductiveBeesJS 模组主入口：注册自定义孵化器配方类型、SimpleChannel 网络同步及运行时事件桥接。
@Mod(ProductiveBeesJS.MOD_ID)
public class ProductiveBeesJS {
    public static final String MOD_ID = "productivebees_js";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, MOD_ID);

    public static final RegistryObject<RecipeType<CustomIncubationRecipe>> CUSTOM_INCUBATION_TYPE =
            RECIPE_TYPES.register("incubation", () -> new RecipeType<>() {
                @Override
                public String toString() {
                    return MOD_ID + ":incubation";
                }
            });

    public static final RegistryObject<RecipeSerializer<CustomIncubationRecipe>> CUSTOM_INCUBATION_SERIALIZER =
            RECIPE_SERIALIZERS.register("incubation", CustomIncubationRecipe.Serializer::new);

    public ProductiveBeesJS() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);

        SyncRulesPayload.registerChannel();
        MinecraftForge.EVENT_BUS.register(new ProductiveBeesRuntimeBridge());
        LOGGER.info("[ProductiveBeesJS] 初始化完成，已注册自定义孵化器配方、网络同步与运行时钩子。");
    }
}
