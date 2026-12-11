package com.hp.productivebees_js.core;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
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
        public static void encode(FriendlyByteBuf buf, FluidFuel fuel) {
            buf.writeUtf(fuel.fluidOrTag);
            buf.writeVarInt(fuel.energyPerTick);
            buf.writeVarInt(fuel.fluidPerTick);
        }

        public static FluidFuel decode(FriendlyByteBuf buf) {
            return new FluidFuel(buf.readUtf(), buf.readVarInt(), buf.readVarInt());
        }

        public boolean isTag() {
            return fluidOrTag.startsWith("#");
        }

        public ResourceLocation targetId() {
            return new ResourceLocation(isTag() ? fluidOrTag.substring(1) : fluidOrTag);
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
        public static void encode(FriendlyByteBuf buf, ItemFuel fuel) {
            buf.writeUtf(fuel.itemOrTag);
            buf.writeUtf(fuel.fluidId);
            buf.writeVarInt(fuel.fluidAmount);
            buf.writeUtf(fuel.remainderItemId);
        }

        public static ItemFuel decode(FriendlyByteBuf buf) {
            return new ItemFuel(buf.readUtf(), buf.readUtf(), buf.readVarInt(), buf.readUtf());
        }

        public boolean isTag() {
            return itemOrTag.startsWith("#");
        }

        public ResourceLocation targetId() {
            return new ResourceLocation(isTag() ? itemOrTag.substring(1) : itemOrTag);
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
