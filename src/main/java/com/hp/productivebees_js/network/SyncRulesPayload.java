package com.hp.productivebees_js.network;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

// 服务端向客户端同步 ProductiveBeesJS 热重载规则快照的数据包。
public record SyncRulesPayload(ProductiveBeesJSRegistry.Snapshot snapshot) implements CustomPacketPayload {
    public static final Type<SyncRulesPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ProductiveBeesJS.MOD_ID, "sync_rules"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SyncRulesPayload> STREAM_CODEC = StreamCodec.composite(
            ProductiveBeesJSRegistry.Snapshot.STREAM_CODEC, SyncRulesPayload::snapshot,
            SyncRulesPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(SyncRulesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ProductiveBeesJSRegistry.applyClientSnapshot(payload.snapshot()));
    }
}
