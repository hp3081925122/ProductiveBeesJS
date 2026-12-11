package com.hp.productivebees_js.event;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.BeeDefinitionRegistry;
import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.core.BlockBreakSpawnRule;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import com.hp.productivebees_js.kubejs.event.BeeBreedingEventJS;
import com.hp.productivebees_js.kubejs.event.BeeConversionEventJS;
import com.hp.productivebees_js.kubejs.event.BeePollinationEventJS;
import com.hp.productivebees_js.kubejs.event.BeeReleaseEventJS;
import com.hp.productivebees_js.kubejs.event.CentrifugeCompleteEventJS;
import com.hp.productivebees_js.kubejs.event.EntityFilterEventJS;
import com.hp.productivebees_js.kubejs.event.FlowerCheckEventJS;
import com.hp.productivebees_js.kubejs.event.GeneExtractEventJS;
import com.hp.productivebees_js.kubejs.event.HiveProduceEventJS;
import com.hp.productivebees_js.kubejs.event.ValidUpgradesEventJS;
import com.hp.productivebees_js.network.SyncRulesPayload;
import com.hp.productivebees_js.recipe.CustomIncubationRecipe;
import cy.jdkdigital.productivebees.common.block.entity.AdvancedBeehiveBlockEntity;
import cy.jdkdigital.productivebees.common.block.entity.CentrifugeBlockEntity;
import cy.jdkdigital.productivebees.common.recipe.BottlerRecipe;
import cy.jdkdigital.productivebees.init.ModRecipeTypes;
import cy.jdkdigital.productivebees.setup.BeeRegistries;
import cy.jdkdigital.productivelib.event.AddEntityToFilterEvent;
import cy.jdkdigital.productivelib.event.BeePollinationCompleteEvent;
import cy.jdkdigital.productivelib.event.BeeReleaseEvent;
import cy.jdkdigital.productivelib.event.CollectValidUpgradesEvent;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// 运行时事件桥接中心：负责数据包同步、桥接 ProductiveLib 原生事件、执行自定义破块生蜂规则及承载 Mixin 回调分发。
public final class ProductiveBeesRuntimeBridge {
    public ProductiveBeesRuntimeBridge() {
    }

    // ==================== 服务端启动与数据包同步 ====================

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onServerStarting(ServerStartingEvent event) {
        // 以最高优先级提前绑定 BeeRegistries，确保 KubeJS ServerEvents.loaded 阶段即可正常查询所有蜜蜂与自定义补丁
        var access = event.getServer().registryAccess();
        BeeRegistries.setRegistries(access);
        BeeRegistries.evaluateRuntimeGates(access);
    }

    @SubscribeEvent
    public void onDatapackSync(OnDatapackSyncEvent event) {
        MinecraftServer server = event.getPlayerList().getServer();
        List<CustomIncubationRecipe> customIncubations = new ArrayList<>();
        List<Ingredient> bottlerInputs = new ArrayList<>();
        if (server != null) {
            RecipeManager recipeManager = server.getRecipeManager();
            for (RecipeHolder<CustomIncubationRecipe> holder : recipeManager.recipeMap().byType(ProductiveBeesJS.CUSTOM_INCUBATION_TYPE.get())) {
                customIncubations.add(holder.value());
            }
            for (RecipeHolder<BottlerRecipe> holder : recipeManager.recipeMap().byType(ModRecipeTypes.BOTTLER_TYPE.get())) {
                bottlerInputs.add(holder.value().itemInput);
            }
        }
        SyncRulesPayload payload = new SyncRulesPayload(
                ProductiveBeesJSRegistry.getServerSnapshot(),
                BeeDefinitionRegistry.buildServerSyncData(),
                List.copyOf(customIncubations),
                List.copyOf(bottlerInputs)
        );
        if (event.getPlayer() != null) {
            PacketDistributor.sendToPlayer(event.getPlayer(), payload);
        } else {
            PacketDistributor.sendToAllPlayers(payload);
        }
    }

    // ==================== ProductiveLib 原生事件桥接 ====================

    @SubscribeEvent
    public void onBeePollinationComplete(BeePollinationCompleteEvent event) {
        if (!ProductiveBeesEvents.BEE_POLLINATION.hasListeners() || event.getLevel().isClientSide()) {
            return;
        }
        try {
            EventResult result = ProductiveBeesEvents.BEE_POLLINATION.post(ScriptType.SERVER, new BeePollinationEventJS(event));
            if (result.interruptFalse()) {
                event.setCanceled(true);
            }
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.beePollination", ex);
        }
    }

    @SubscribeEvent
    public void onBeeRelease(BeeReleaseEvent event) {
        if (!ProductiveBeesEvents.BEE_RELEASE.hasListeners() || event.getLevel().isClientSide()) {
            return;
        }
        try {
            EventResult result = ProductiveBeesEvents.BEE_RELEASE.post(ScriptType.SERVER, new BeeReleaseEventJS(event));
            if (result.interruptFalse()) {
                event.setCanceled(true);
            }
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.beeRelease", ex);
        }
    }

    @SubscribeEvent
    public void onCollectValidUpgrades(CollectValidUpgradesEvent event) {
        if (!ProductiveBeesEvents.VALID_UPGRADES.hasListeners()) {
            return;
        }
        try {
            ProductiveBeesEvents.VALID_UPGRADES.post(ScriptType.SERVER, new ValidUpgradesEventJS(event));
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.validUpgrades", ex);
        }
    }

    @SubscribeEvent
    public void onAddEntityToFilter(AddEntityToFilterEvent event) {
        if (!ProductiveBeesEvents.ENTITY_FILTER.hasListeners() || event.getLevel().isClientSide()) {
            return;
        }
        try {
            EventResult result = ProductiveBeesEvents.ENTITY_FILTER.post(ScriptType.SERVER, new EntityFilterEventJS(event));
            if (result.interruptFalse()) {
                event.setCanceled(true);
            }
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.entityFilter", ex);
        }
    }

    // ==================== 自定义破坏方块生成蜜蜂 ====================

    @SubscribeEvent
    public void onBlockBreak(BreakBlockEvent event) {
        Player player = event.getPlayer();
        if (!(player instanceof ServerPlayer serverPlayer) || !(player.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        List<BlockBreakSpawnRule> matched = ProductiveBeesJSRegistry.matchBlockBreakSpawns(event.getState());
        if (matched.isEmpty()) {
            return;
        }
        BlockPos pos = event.getPos();
        ItemStack heldTool = serverPlayer.getMainHandItem();
        boolean hasSilkTouch = hasSilkTouch(serverLevel, heldTool);

        for (BlockBreakSpawnRule rule : matched) {
            if (rule.ignoreCreative() && serverPlayer.isCreative()) {
                continue;
            }
            if (rule.requireNoSilkTouch() && hasSilkTouch) {
                continue;
            }
            if (serverLevel.getRandom().nextFloat() >= rule.chance()) {
                continue;
            }
            int spawnCount = Mth.nextInt(serverLevel.getRandom(), rule.minCount(), rule.maxCount());
            for (int i = 0; i < spawnCount; i++) {
                Bee bee = BeeIdUtil.createBeeEntity(serverLevel, rule.beeId());
                if (bee == null) {
                    break;
                }
                bee.snapTo(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, serverLevel.getRandom().nextFloat() * 360.0f, 0.0f);
                serverLevel.addFreshEntity(bee);
                if (rule.angry()) {
                    bee.setTarget(serverPlayer);
                }
            }
            serverLevel.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.02);
            serverLevel.playSound(null, pos, SoundEvents.BEEHIVE_WORK, SoundSource.NEUTRAL, 1.0f, 1.0f);
        }
    }

    private static boolean hasSilkTouch(ServerLevel level, ItemStack tool) {
        if (tool.isEmpty()) {
            return false;
        }
        Optional<Holder.Reference<Enchantment>> silk = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .get(Enchantments.SILK_TOUCH);
        return silk.isPresent() && EnchantmentHelper.getItemEnchantmentLevel(silk.get(), tool) > 0;
    }

    // ==================== Mixin 回调辅助方法（集中放在普通包中，零监听器快速短路） ====================

    @Nullable
    public static List<ItemStack> fireHiveProduce(
            Level level,
            AdvancedBeehiveBlockEntity hive,
            BlockState state,
            Bee bee,
            boolean combBlockUpgrade,
            double upgradeMod,
            List<ItemStack> defaultOutputs
    ) {
        if (level.isClientSide() || !ProductiveBeesEvents.HIVE_PRODUCE.hasListeners()) {
            return defaultOutputs;
        }
        HiveProduceEventJS jsEvent = new HiveProduceEventJS(level, hive, state, bee, combBlockUpgrade, upgradeMod, defaultOutputs);
        try {
            EventResult result = ProductiveBeesEvents.HIVE_PRODUCE.post(ScriptType.SERVER, jsEvent);
            if (result.interruptFalse()) {
                return List.of();
            }
            return jsEvent.getOutputs();
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.hiveProduce", ex);
            return defaultOutputs;
        }
    }

    public record CentrifugeHookResult(boolean canceled, List<ItemStack> items, FluidStack fluid) {
    }

    public static CentrifugeHookResult fireCentrifugeComplete(
            Level level,
            CentrifugeBlockEntity centrifuge,
            Identifier recipeId,
            ItemStack inputSnapshot,
            int batchMultiplier,
            boolean stripWax,
            List<ItemStack> itemOutputs,
            FluidStack fluidOutput
    ) {
        if (level.isClientSide() || !ProductiveBeesEvents.CENTRIFUGE_COMPLETE.hasListeners()) {
            return new CentrifugeHookResult(false, itemOutputs, fluidOutput);
        }
        CentrifugeCompleteEventJS jsEvent = new CentrifugeCompleteEventJS(
                level, centrifuge, recipeId, inputSnapshot, batchMultiplier, stripWax, itemOutputs, fluidOutput
        );
        try {
            EventResult result = ProductiveBeesEvents.CENTRIFUGE_COMPLETE.post(ScriptType.SERVER, jsEvent);
            if (result.interruptFalse()) {
                return new CentrifugeHookResult(true, List.of(), FluidStack.EMPTY);
            }
            return new CentrifugeHookResult(false, jsEvent.getItemOutputs(), jsEvent.getFluidOutput());
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.centrifugeComplete", ex);
            return new CentrifugeHookResult(false, itemOutputs, fluidOutput);
        }
    }

    public record ConversionHookResult(boolean handled, boolean canceled, @Nullable String resultBeeId, boolean consumeItem) {
    }

    public static ConversionHookResult fireBeeConversion(
            ServerLevel level,
            Player player,
            Bee sourceBee,
            ItemStack heldItem,
            @Nullable String defaultResultBeeId,
            boolean defaultConsumeItem
    ) {
        if (!ProductiveBeesEvents.BEE_CONVERSION.hasListeners()) {
            return new ConversionHookResult(false, false, defaultResultBeeId, defaultConsumeItem);
        }
        BeeConversionEventJS jsEvent = new BeeConversionEventJS(level, player, sourceBee, heldItem, defaultResultBeeId, defaultConsumeItem);
        try {
            EventResult result = ProductiveBeesEvents.BEE_CONVERSION.post(ScriptType.SERVER, jsEvent);
            if (result.interruptFalse()) {
                return new ConversionHookResult(true, true, null, false);
            }
            return new ConversionHookResult(true, false, jsEvent.getResultBeeId(), jsEvent.isConsumeItem());
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.beeConversion", ex);
            return new ConversionHookResult(false, false, defaultResultBeeId, defaultConsumeItem);
        }
    }

    @Nullable
    public static Entity fireBeeBreeding(
            ServerLevel level,
            Bee parent1,
            AgeableMob parent2,
            @Nullable Entity defaultOffspring
    ) {
        if (!ProductiveBeesEvents.BEE_BREEDING.hasListeners()) {
            return defaultOffspring;
        }
        BeeBreedingEventJS jsEvent = new BeeBreedingEventJS(level, parent1, parent2, defaultOffspring);
        try {
            EventResult result = ProductiveBeesEvents.BEE_BREEDING.post(ScriptType.SERVER, jsEvent);
            if (result.interruptFalse()) {
                return null;
            }
            if (!jsEvent.isOverridden()) {
                return defaultOffspring;
            }
            String overrideId = jsEvent.getOffspringBeeId();
            if (overrideId == null || overrideId.isBlank()) {
                return null;
            }
            return BeeIdUtil.createBeeEntity(level, overrideId);
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.beeBreeding", ex);
            return defaultOffspring;
        }
    }

    public record GeneExtractHookResult(boolean canceled, List<ItemStack> outputs) {
    }

    public static GeneExtractHookResult fireGeneExtract(
            Level level,
            BlockPos pos,
            String source,
            @Nullable Bee bee,
            List<ItemStack> defaultOutputs
    ) {
        if (level.isClientSide() || !ProductiveBeesEvents.GENE_EXTRACT.hasListeners()) {
            return new GeneExtractHookResult(false, defaultOutputs);
        }
        GeneExtractEventJS jsEvent = new GeneExtractEventJS(level, pos, source, bee, defaultOutputs);
        try {
            EventResult result = ProductiveBeesEvents.GENE_EXTRACT.post(ScriptType.SERVER, jsEvent);
            if (result.interruptFalse()) {
                return new GeneExtractHookResult(true, List.of());
            }
            return new GeneExtractHookResult(false, jsEvent.getOutputs());
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.geneExtract", ex);
            return new GeneExtractHookResult(false, defaultOutputs);
        }
    }

    public static boolean fireFlowerCheck(Level level, Bee bee, BlockPos flowerPos, boolean defaultResult) {
        if (level == null || level.isClientSide() || !ProductiveBeesEvents.FLOWER_CHECK.hasListeners()) {
            return defaultResult;
        }
        FlowerCheckEventJS jsEvent = new FlowerCheckEventJS(level, bee, flowerPos, defaultResult);
        try {
            ProductiveBeesEvents.FLOWER_CHECK.post(ScriptType.SERVER, jsEvent);
            return jsEvent.resolveResult();
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.flowerCheck", ex);
            return defaultResult;
        }
    }
}
