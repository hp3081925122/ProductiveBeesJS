package com.hp.productivebees_js.core;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

// 蜂蜜发电机自定义流体燃料与物品转液体燃料规则（支持单 ID 与 #标签，并可网络同步与 JEI 展示）。
public final class GeneratorFuelRule {
    private GeneratorFuelRule() {
    }

    // 流体燃料规则：energyPerTick / fluidPerTick 传 <= 0 表示沿用 Productive Bees 配置项
    public record FluidFuel(
            String fluidOrTag,
            int energyPerTick,
            int fluidPerTick
    ) {
        public static final StreamCodec<RegistryFriendlyByteBuf, FluidFuel> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, FluidFuel::fluidOrTag,
                ByteBufCodecs.VAR_INT, FluidFuel::energyPerTick,
                ByteBufCodecs.VAR_INT, FluidFuel::fluidPerTick,
                FluidFuel::new
        );

        public boolean isTag() {
            return fluidOrTag.startsWith("#");
        }

        public ResourceLocation targetId() {
            return ResourceLocation.parse(isTag() ? fluidOrTag.substring(1) : fluidOrTag);
        }

        public boolean matches(FluidStack stack) {
            if (stack == null || stack.isEmpty()) {
                return false;
            }
            return matches(stack.getFluid());
        }

        public boolean matches(Fluid fluid) {
            if (fluid == null || fluid == Fluids.EMPTY) {
                return false;
            }
            if (isTag()) {
                return fluid.builtInRegistryHolder().is(TagKey.create(Registries.FLUID, targetId()));
            }
            return BuiltInRegistries.FLUID.getKey(fluid).equals(targetId());
        }
    }

    // 物品转流体规则：放入蜂蜜发电机 0 号槽，消耗 1 个物品并注入指定液体，同时可选返还容器到 1 号槽
    public record ItemFuel(
            String itemOrTag,
            String fluidId,
            int fluidAmount,
            String remainderItemId
    ) {
        public static final StreamCodec<RegistryFriendlyByteBuf, ItemFuel> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, ItemFuel::itemOrTag,
                ByteBufCodecs.STRING_UTF8, ItemFuel::fluidId,
                ByteBufCodecs.VAR_INT, ItemFuel::fluidAmount,
                ByteBufCodecs.STRING_UTF8, ItemFuel::remainderItemId,
                ItemFuel::new
        );

        public boolean isTag() {
            return itemOrTag.startsWith("#");
        }

        public ResourceLocation targetId() {
            return ResourceLocation.parse(isTag() ? itemOrTag.substring(1) : itemOrTag);
        }

        public boolean matches(Item item) {
            if (item == null || item == Items.AIR) {
                return false;
            }
            if (isTag()) {
                return item.builtInRegistryHolder().is(TagKey.create(Registries.ITEM, targetId()));
            }
            return BuiltInRegistries.ITEM.getKey(item).equals(targetId());
        }

        public boolean matches(ItemStack stack) {
            return stack != null && !stack.isEmpty() && matches(stack.getItem());
        }

        @Nullable
        public Fluid resolveFluid() {
            ResourceLocation id = ResourceLocation.tryParse(fluidId);
            if (id == null || !BuiltInRegistries.FLUID.containsKey(id)) {
                return null;
            }
            Fluid fluid = BuiltInRegistries.FLUID.get(id);
            return fluid == Fluids.EMPTY ? null : fluid;
        }

        public ItemStack createRemainderStack() {
            if (remainderItemId == null || remainderItemId.isBlank()) {
                return ItemStack.EMPTY;
            }
            ResourceLocation id = ResourceLocation.tryParse(remainderItemId);
            if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
                return ItemStack.EMPTY;
            }
            Item item = BuiltInRegistries.ITEM.get(id);
            return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
        }
    }
}
