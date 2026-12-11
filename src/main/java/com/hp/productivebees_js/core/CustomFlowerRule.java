package com.hp.productivebees_js.core;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

// 为任意蜜蜂声明式追加额外合法花朵（方块/方块标签、物品/物品标签、流体/流体标签、实体/实体标签）的热重载规则。
public record CustomFlowerRule(
        String beeId,
        Kind kind,
        String target
) {
    public enum Kind {
        BLOCK,
        ITEM,
        FLUID,
        ENTITY
    }

    public static void encode(FriendlyByteBuf buf, CustomFlowerRule rule) {
        buf.writeUtf(rule.beeId);
        buf.writeVarInt(rule.kind.ordinal());
        buf.writeUtf(rule.target);
    }

    public static CustomFlowerRule decode(FriendlyByteBuf buf) {
        String beeId = buf.readUtf();
        int ordinal = buf.readVarInt();
        Kind kind = Kind.values()[Math.max(0, Math.min(ordinal, Kind.values().length - 1))];
        String target = buf.readUtf();
        return new CustomFlowerRule(beeId, kind, target);
    }

    public boolean matchesBee(String actualBeeId) {
        return "*".equals(beeId) || beeId.equals(actualBeeId);
    }

    public boolean isTag() {
        return target.startsWith("#");
    }

    public ResourceLocation targetId() {
        return new ResourceLocation(isTag() ? target.substring(1) : target);
    }

    public boolean matchesBlock(BlockState state) {
        if (state == null || state.isAir()) {
            return false;
        }
        if (kind == Kind.BLOCK) {
            if (isTag()) {
                return state.is(TagKey.create(Registries.BLOCK, targetId()));
            }
            return BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(targetId());
        }
        if (kind == Kind.FLUID && !state.getFluidState().isEmpty()) {
            if (isTag()) {
                return state.getFluidState().is(TagKey.create(Registries.FLUID, targetId()));
            }
            return BuiltInRegistries.FLUID.getKey(state.getFluidState().getType()).equals(targetId());
        }
        return false;
    }

    public boolean matchesItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (kind == Kind.ITEM) {
            if (isTag()) {
                return stack.is(TagKey.create(Registries.ITEM, targetId()));
            }
            return BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(targetId());
        }
        if (kind == Kind.BLOCK && stack.getItem() instanceof BlockItem blockItem) {
            return matchesBlock(blockItem.getBlock().defaultBlockState());
        }
        return false;
    }

    public boolean matchesEntity(Entity entity) {
        if (entity == null || kind != Kind.ENTITY) {
            return false;
        }
        if (isTag()) {
            return entity.getType().is(TagKey.create(Registries.ENTITY_TYPE, targetId()));
        }
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(targetId());
    }
}
