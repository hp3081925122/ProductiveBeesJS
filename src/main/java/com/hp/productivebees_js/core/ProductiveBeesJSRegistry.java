package com.hp.productivebees_js.core;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

// 服务端与客户端共享的热重载规则快照中心：管理蜂蜜发电机自定义燃料、方块破坏生蜂规则与额外花朵规则。
public final class ProductiveBeesJSRegistry {
    public record Snapshot(
            List<GeneratorFuelRule.FluidFuel> generatorFluidFuels,
            List<GeneratorFuelRule.ItemFuel> generatorItemFuels,
            boolean disableDefaultGeneratorHoney,
            boolean disableDefaultGeneratorItems,
            List<BlockBreakSpawnRule> blockBreakSpawns,
            boolean disableDefaultSugarbagBreakSpawn,
            boolean disableDefaultUthericBreakSpawn,
            List<CustomFlowerRule> customFlowers
    ) {
        public static final Snapshot EMPTY = new Snapshot(
                List.of(), List.of(), false, false,
                List.of(), false, false,
                List.of()
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, Snapshot> STREAM_CODEC =
                StreamCodec.of(Snapshot::encode, Snapshot::decode);

        private static void encode(RegistryFriendlyByteBuf buf, Snapshot s) {
            GeneratorFuelRule.FluidFuel.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, s.generatorFluidFuels);
            GeneratorFuelRule.ItemFuel.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, s.generatorItemFuels);
            ByteBufCodecs.BOOL.encode(buf, s.disableDefaultGeneratorHoney);
            ByteBufCodecs.BOOL.encode(buf, s.disableDefaultGeneratorItems);
            BlockBreakSpawnRule.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, s.blockBreakSpawns);
            ByteBufCodecs.BOOL.encode(buf, s.disableDefaultSugarbagBreakSpawn);
            ByteBufCodecs.BOOL.encode(buf, s.disableDefaultUthericBreakSpawn);
            CustomFlowerRule.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, s.customFlowers);
        }

        private static Snapshot decode(RegistryFriendlyByteBuf buf) {
            List<GeneratorFuelRule.FluidFuel> fluidFuels = GeneratorFuelRule.FluidFuel.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf);
            List<GeneratorFuelRule.ItemFuel> itemFuels = GeneratorFuelRule.ItemFuel.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf);
            boolean disableHoney = ByteBufCodecs.BOOL.decode(buf);
            boolean disableItems = ByteBufCodecs.BOOL.decode(buf);
            List<BlockBreakSpawnRule> breakSpawns = BlockBreakSpawnRule.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf);
            boolean disableSugarbag = ByteBufCodecs.BOOL.decode(buf);
            boolean disableUtheric = ByteBufCodecs.BOOL.decode(buf);
            List<CustomFlowerRule> flowers = CustomFlowerRule.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf);
            return new Snapshot(
                    List.copyOf(fluidFuels), List.copyOf(itemFuels), disableHoney, disableItems,
                    List.copyOf(breakSpawns), disableSugarbag, disableUtheric,
                    List.copyOf(flowers)
            );
        }
    }

    private static volatile Snapshot serverSnapshot = Snapshot.EMPTY;
    private static volatile Snapshot clientSnapshot = Snapshot.EMPTY;
    private static volatile List<Ingredient> clientBottlerInputIngredients = List.of();
    private static final List<Runnable> CLIENT_SYNC_LISTENERS = new CopyOnWriteArrayList<>();

    public static void setClientBottlerInputIngredients(List<Ingredient> ingredients) {
        clientBottlerInputIngredients = ingredients != null ? List.copyOf(ingredients) : List.of();
    }

    public static boolean matchesClientBottlerInput(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (Ingredient ingredient : clientBottlerInputIngredients) {
            if (ingredient.test(stack)) {
                return true;
            }
        }
        return false;
    }

    private ProductiveBeesJSRegistry() {
    }

    public static void setServerSnapshot(Snapshot snapshot) {
        serverSnapshot = snapshot != null ? snapshot : Snapshot.EMPTY;
    }

    public static Snapshot getServerSnapshot() {
        return serverSnapshot;
    }

    public static void applyClientSnapshot(Snapshot snapshot) {
        clientSnapshot = snapshot != null ? snapshot : Snapshot.EMPTY;
        for (Runnable listener : CLIENT_SYNC_LISTENERS) {
            listener.run();
        }
    }

    public static Snapshot getClientSnapshot() {
        return clientSnapshot;
    }

    public static Snapshot getEffectiveSnapshot(boolean isClientSide) {
        return isClientSide ? clientSnapshot : serverSnapshot;
    }

    public static void addClientSyncListener(Runnable listener) {
        CLIENT_SYNC_LISTENERS.add(listener);
    }

    // 匹配蜂蜜发电机自定义流体燃料（优先返回后注册的高优先级规则）
    public static GeneratorFuelRule.@Nullable FluidFuel matchGeneratorFluidFuel(boolean isClientSide, FluidStack stack) {
        List<GeneratorFuelRule.FluidFuel> rules = getEffectiveSnapshot(isClientSide).generatorFluidFuels();
        for (int i = rules.size() - 1; i >= 0; i--) {
            GeneratorFuelRule.FluidFuel rule = rules.get(i);
            if (rule.matches(stack)) {
                return rule;
            }
        }
        return null;
    }

    // 匹配蜂蜜发电机自定义物品转液体燃料
    public static GeneratorFuelRule.@Nullable ItemFuel matchGeneratorItemFuel(boolean isClientSide, ItemStack stack) {
        List<GeneratorFuelRule.ItemFuel> rules = getEffectiveSnapshot(isClientSide).generatorItemFuels();
        for (int i = rules.size() - 1; i >= 0; i--) {
            GeneratorFuelRule.ItemFuel rule = rules.get(i);
            if (rule.matches(stack)) {
                return rule;
            }
        }
        return null;
    }

    public static boolean hasGeneratorItemFuel(boolean isClientSide, Item item) {
        List<GeneratorFuelRule.ItemFuel> rules = getEffectiveSnapshot(isClientSide).generatorItemFuels();
        for (GeneratorFuelRule.ItemFuel rule : rules) {
            if (rule.matches(item)) {
                return true;
            }
        }
        return false;
    }

    // 检查是否存在匹配的额外花朵方块/流体规则
    public static boolean matchesCustomFlowerBlock(boolean isClientSide, String beeId, BlockState state) {
        List<CustomFlowerRule> rules = getEffectiveSnapshot(isClientSide).customFlowers();
        if (rules.isEmpty()) {
            return false;
        }
        for (CustomFlowerRule rule : rules) {
            if (rule.matchesBee(beeId) && rule.matchesBlock(state)) {
                return true;
            }
        }
        return false;
    }

    // 检查是否存在匹配的额外花朵物品规则
    public static boolean matchesCustomFlowerItem(boolean isClientSide, String beeId, ItemStack stack) {
        List<CustomFlowerRule> rules = getEffectiveSnapshot(isClientSide).customFlowers();
        if (rules.isEmpty()) {
            return false;
        }
        for (CustomFlowerRule rule : rules) {
            if (rule.matchesBee(beeId) && rule.matchesItem(stack)) {
                return true;
            }
        }
        return false;
    }

    // 检查是否存在匹配的额外花朵实体规则
    public static boolean matchesCustomFlowerEntity(boolean isClientSide, String beeId, Entity entity) {
        List<CustomFlowerRule> rules = getEffectiveSnapshot(isClientSide).customFlowers();
        if (rules.isEmpty()) {
            return false;
        }
        for (CustomFlowerRule rule : rules) {
            if (rule.matchesBee(beeId) && rule.matchesEntity(entity)) {
                return true;
            }
        }
        return false;
    }

    // 获取匹配指定方块状态的破坏生成蜜蜂规则列表
    public static List<BlockBreakSpawnRule> matchBlockBreakSpawns(BlockState state) {
        List<BlockBreakSpawnRule> all = serverSnapshot.blockBreakSpawns();
        if (all.isEmpty()) {
            return List.of();
        }
        List<BlockBreakSpawnRule> matched = new ArrayList<>();
        for (BlockBreakSpawnRule rule : all) {
            if (rule.matches(state)) {
                matched.add(rule);
            }
        }
        return matched;
    }
}
