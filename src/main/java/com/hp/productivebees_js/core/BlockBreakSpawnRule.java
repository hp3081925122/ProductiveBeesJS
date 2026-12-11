package com.hp.productivebees_js.core;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.HashMap;
import java.util.Map;

// 破坏指定方块（或标签 + 方块状态属性）时按概率生成指定蜜蜂的热重载规则。
public record BlockBreakSpawnRule(
        String id,
        String blockOrTag,
        Map<String, String> requiredProperties,
        String beeId,
        int minCount,
        int maxCount,
        float chance,
        boolean angry,
        boolean ignoreCreative,
        boolean requireNoSilkTouch
) {
    public static void encode(FriendlyByteBuf buf, BlockBreakSpawnRule rule) {
        buf.writeUtf(rule.id);
        buf.writeUtf(rule.blockOrTag);
        buf.writeMap(rule.requiredProperties, FriendlyByteBuf::writeUtf, FriendlyByteBuf::writeUtf);
        buf.writeUtf(rule.beeId);
        buf.writeVarInt(rule.minCount);
        buf.writeVarInt(rule.maxCount);
        buf.writeFloat(rule.chance);
        buf.writeBoolean(rule.angry);
        buf.writeBoolean(rule.ignoreCreative);
        buf.writeBoolean(rule.requireNoSilkTouch);
    }

    public static BlockBreakSpawnRule decode(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        String blockOrTag = buf.readUtf();
        Map<String, String> props = buf.readMap(HashMap::new, FriendlyByteBuf::readUtf, FriendlyByteBuf::readUtf);
        String beeId = buf.readUtf();
        int minCount = buf.readVarInt();
        int maxCount = buf.readVarInt();
        float chance = buf.readFloat();
        boolean angry = buf.readBoolean();
        boolean ignoreCreative = buf.readBoolean();
        boolean requireNoSilkTouch = buf.readBoolean();
        return new BlockBreakSpawnRule(id, blockOrTag, Map.copyOf(props), beeId, minCount, maxCount, chance, angry, ignoreCreative, requireNoSilkTouch);
    }

    public boolean isTag() {
        return blockOrTag.startsWith("#");
    }

    public ResourceLocation targetId() {
        return new ResourceLocation(isTag() ? blockOrTag.substring(1) : blockOrTag);
    }

    public boolean matches(BlockState state) {
        if (state == null || state.isAir()) {
            return false;
        }
        boolean blockMatch;
        if (isTag()) {
            blockMatch = state.is(TagKey.create(Registries.BLOCK, targetId()));
        } else {
            blockMatch = BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(targetId());
        }
        if (!blockMatch) {
            return false;
        }
        if (!requiredProperties.isEmpty()) {
            for (Map.Entry<String, String> entry : requiredProperties.entrySet()) {
                Property<?> prop = state.getBlock().getStateDefinition().getProperty(entry.getKey());
                if (prop == null) {
                    return false;
                }
                String actual = getPropertyName(state, prop);
                if (!entry.getValue().equals(actual)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static <T extends Comparable<T>> String getPropertyName(BlockState state, Property<T> prop) {
        return prop.getName(state.getValue(prop));
    }
}
