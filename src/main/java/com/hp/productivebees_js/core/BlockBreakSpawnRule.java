package com.hp.productivebees_js.core;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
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
    private static final StreamCodec<RegistryFriendlyByteBuf, Map<String, String>> PROPS_CODEC =
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8);

    public static final StreamCodec<RegistryFriendlyByteBuf, BlockBreakSpawnRule> STREAM_CODEC =
            StreamCodec.of(BlockBreakSpawnRule::encode, BlockBreakSpawnRule::decode);

    private static void encode(RegistryFriendlyByteBuf buf, BlockBreakSpawnRule rule) {
        ByteBufCodecs.STRING_UTF8.encode(buf, rule.id);
        ByteBufCodecs.STRING_UTF8.encode(buf, rule.blockOrTag);
        PROPS_CODEC.encode(buf, new HashMap<>(rule.requiredProperties));
        ByteBufCodecs.STRING_UTF8.encode(buf, rule.beeId);
        ByteBufCodecs.VAR_INT.encode(buf, rule.minCount);
        ByteBufCodecs.VAR_INT.encode(buf, rule.maxCount);
        ByteBufCodecs.FLOAT.encode(buf, rule.chance);
        ByteBufCodecs.BOOL.encode(buf, rule.angry);
        ByteBufCodecs.BOOL.encode(buf, rule.ignoreCreative);
        ByteBufCodecs.BOOL.encode(buf, rule.requireNoSilkTouch);
    }

    private static BlockBreakSpawnRule decode(RegistryFriendlyByteBuf buf) {
        String id = ByteBufCodecs.STRING_UTF8.decode(buf);
        String blockOrTag = ByteBufCodecs.STRING_UTF8.decode(buf);
        Map<String, String> props = PROPS_CODEC.decode(buf);
        String beeId = ByteBufCodecs.STRING_UTF8.decode(buf);
        int minCount = ByteBufCodecs.VAR_INT.decode(buf);
        int maxCount = ByteBufCodecs.VAR_INT.decode(buf);
        float chance = ByteBufCodecs.FLOAT.decode(buf);
        boolean angry = ByteBufCodecs.BOOL.decode(buf);
        boolean ignoreCreative = ByteBufCodecs.BOOL.decode(buf);
        boolean requireNoSilkTouch = ByteBufCodecs.BOOL.decode(buf);
        return new BlockBreakSpawnRule(id, blockOrTag, Map.copyOf(props), beeId, minCount, maxCount, chance, angry, ignoreCreative, requireNoSilkTouch);
    }

    public boolean isTag() {
        return blockOrTag.startsWith("#");
    }

    public ResourceLocation targetId() {
        return ResourceLocation.parse(isTag() ? blockOrTag.substring(1) : blockOrTag);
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
