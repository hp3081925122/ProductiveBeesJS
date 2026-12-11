package com.hp.productivebees_js.network;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.BeeDefinitionRegistry;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import com.hp.productivebees_js.core.ReloadCacheCleaner;
import com.hp.productivebees_js.recipe.CustomIncubationRecipe;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

// 服务端向客户端同步 ProductiveBeesJS 热重载规则、蜜蜂覆写快照、自定义孵化器配方与装瓶机输入原料的数据包（26.1.2）。
public record SyncRulesPayload(
        ProductiveBeesJSRegistry.Snapshot snapshot,
        BeeDefinitionRegistry.ClientSyncData beeSyncData,
        List<CustomIncubationRecipe> customIncubations,
        List<Ingredient> bottlerInputIngredients
) implements CustomPacketPayload {
    public static final Type<SyncRulesPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(ProductiveBeesJS.MOD_ID, "sync_rules"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncRulesPayload> STREAM_CODEC = StreamCodec.composite(
            ProductiveBeesJSRegistry.Snapshot.STREAM_CODEC, SyncRulesPayload::snapshot,
            BeeDefinitionRegistry.ClientSyncData.STREAM_CODEC, SyncRulesPayload::beeSyncData,
            CustomIncubationRecipe.STREAM_CODEC.apply(ByteBufCodecs.list()), SyncRulesPayload::customIncubations,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), SyncRulesPayload::bottlerInputIngredients,
            SyncRulesPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(SyncRulesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            BeeDefinitionRegistry.applyClientSyncData(payload.beeSyncData());
            CustomIncubationRecipe.setClientSyncedRecipes(payload.customIncubations());
            ProductiveBeesJSRegistry.setClientBottlerInputIngredients(payload.bottlerInputIngredients());
            ReloadCacheCleaner.clearAllStaticCaches();
            ProductiveBeesJSRegistry.applyClientSnapshot(payload.snapshot());
        });
    }
}
