package com.hp.productivebees_js.network;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

// 服务端向客户端同步 ProductiveBeesJS 热重载规则快照的数据包与 SimpleChannel 通道。
public final class SyncRulesPayload {
    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ProductiveBeesJS.MOD_ID, "sync_rules"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );
    private static boolean registered = false;

    private final ProductiveBeesJSRegistry.Snapshot snapshot;

    public SyncRulesPayload(ProductiveBeesJSRegistry.Snapshot snapshot) {
        this.snapshot = snapshot != null ? snapshot : ProductiveBeesJSRegistry.Snapshot.EMPTY;
    }

    public ProductiveBeesJSRegistry.Snapshot snapshot() {
        return snapshot;
    }

    public static synchronized void registerChannel() {
        if (registered) {
            return;
        }
        registered = true;
        CHANNEL.registerMessage(
                0,
                SyncRulesPayload.class,
                SyncRulesPayload::encode,
                SyncRulesPayload::decode,
                SyncRulesPayload::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    public static void sendToPlayer(ServerPlayer player, ProductiveBeesJSRegistry.Snapshot snapshot) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncRulesPayload(snapshot));
    }

    public static void sendToAll(ProductiveBeesJSRegistry.Snapshot snapshot) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), new SyncRulesPayload(snapshot));
    }

    private static void encode(SyncRulesPayload payload, FriendlyByteBuf buf) {
        ProductiveBeesJSRegistry.Snapshot.encode(buf, payload.snapshot);
    }

    private static SyncRulesPayload decode(FriendlyByteBuf buf) {
        return new SyncRulesPayload(ProductiveBeesJSRegistry.Snapshot.decode(buf));
    }

    private static void handle(SyncRulesPayload payload, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> ProductiveBeesJSRegistry.applyClientSnapshot(payload.snapshot));
        ctx.setPacketHandled(true);
    }
}
