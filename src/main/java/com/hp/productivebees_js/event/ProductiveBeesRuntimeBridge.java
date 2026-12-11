package com.hp.productivebees_js.event;

import com.hp.productivebees_js.ProductiveBeesJS;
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
import cy.jdkdigital.productivebees.common.block.entity.AdvancedBeehiveBlockEntity;
import cy.jdkdigital.productivebees.common.block.entity.CentrifugeBlockEntity;
import cy.jdkdigital.productivelib.event.BeeReleaseEvent;
import dev.latvian.mods.kubejs.event.EventResult;
import dev.latvian.mods.kubejs.script.ScriptType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

// 运行时事件桥接中心（1.20.1 Forge）：数据包同步、原生 BeeReleaseEvent 桥接、自定义破块生蜂与全部 Mixin 回调分发。
public final class ProductiveBeesRuntimeBridge {
    public ProductiveBeesRuntimeBridge() {
    }

    // ==================== 数据包同步 ====================

    @SubscribeEvent
    public void onDatapackSync(OnDatapackSyncEvent event) {
        ProductiveBeesJSRegistry.Snapshot snapshot = ProductiveBeesJSRegistry.getServerSnapshot();
        if (event.getPlayer() != null) {
            SyncRulesPayload.sendToPlayer(event.getPlayer(), snapshot);
        } else {
            SyncRulesPayload.sendToAll(snapshot);
        }
    }

    // ==================== ProductiveLib 1.20.1 原生事件桥接 ====================

    @SubscribeEvent
    public void onBeeRelease(BeeReleaseEvent event) {
        if (!ProductiveBeesEvents.BEE_RELEASE.hasListeners() || event.getLevel().isClientSide()) {
            return;
        }
        try {
            EventResult result = ProductiveBeesEvents.BEE_RELEASE.post(ScriptType.SERVER, new BeeReleaseEventJS(event));
            if (result.interruptFalse() && event.isCancelable()) {
                event.setCanceled(true);
            }
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.beeRelease", ex);
        }
    }

    // ==================== 自定义破坏方块生成蜜蜂 ====================

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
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
        boolean hasSilkTouch = EnchantmentHelper.getTagEnchantmentLevel(Enchantments.SILK_TOUCH, heldTool) > 0;

        for (BlockBreakSpawnRule rule : matched) {
            if (rule.ignoreCreative() && serverPlayer.isCreative()) {
                continue;
            }
            if (rule.requireNoSilkTouch() && hasSilkTouch) {
                continue;
            }
            if (serverLevel.random.nextFloat() >= rule.chance()) {
                continue;
            }
            int spawnCount = Mth.nextInt(serverLevel.random, rule.minCount(), rule.maxCount());
            for (int i = 0; i < spawnCount; i++) {
                Bee bee = BeeIdUtil.createBeeEntity(serverLevel, rule.beeId());
                if (bee == null) {
                    break;
                }
                bee.moveTo(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, serverLevel.random.nextFloat() * 360.0f, 0.0f);
                serverLevel.addFreshEntity(bee);
                if (rule.angry()) {
                    bee.setTarget(serverPlayer);
                }
            }
            serverLevel.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.02);
            serverLevel.playSound(null, pos, SoundEvents.BEEHIVE_WORK, SoundSource.NEUTRAL, 1.0f, 1.0f);
        }
    }

    // ==================== Mixin 回调辅助方法（零监听器快速短路） ====================

    public static boolean fireBeePollination(Level level, Bee bee, @Nullable BlockPos flowerPos) {
        if (level == null || level.isClientSide() || !ProductiveBeesEvents.BEE_POLLINATION.hasListeners()) {
            return false;
        }
        try {
            EventResult result = ProductiveBeesEvents.BEE_POLLINATION.post(ScriptType.SERVER, new BeePollinationEventJS(level, bee, flowerPos));
            return result.interruptFalse();
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.beePollination", ex);
            return false;
        }
    }

    public static Set<Item> fireValidUpgrades(BlockEntity blockEntity, List<Item> initialUpgrades) {
        ValidUpgradesEventJS jsEvent = new ValidUpgradesEventJS(blockEntity, initialUpgrades);
        if (!ProductiveBeesEvents.VALID_UPGRADES.hasListeners()) {
            return jsEvent.getResolvedUpgrades();
        }
        try {
            ProductiveBeesEvents.VALID_UPGRADES.post(ScriptType.SERVER, jsEvent);
            return jsEvent.getResolvedUpgrades();
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.validUpgrades", ex);
            return Set.copyOf(initialUpgrades);
        }
    }

    public record EntityFilterHookResult(boolean canceled, String key) {
    }

    public static EntityFilterHookResult fireEntityFilter(Level level, LivingEntity entity, String initialKey) {
        if (level == null || level.isClientSide() || !ProductiveBeesEvents.ENTITY_FILTER.hasListeners()) {
            return new EntityFilterHookResult(false, initialKey);
        }
        EntityFilterEventJS jsEvent = new EntityFilterEventJS(level, entity, initialKey);
        try {
            EventResult result = ProductiveBeesEvents.ENTITY_FILTER.post(ScriptType.SERVER, jsEvent);
            if (result.interruptFalse()) {
                return new EntityFilterHookResult(true, initialKey);
            }
            return new EntityFilterHookResult(false, jsEvent.getKey());
        } catch (Exception ex) {
            ProductiveBeesJS.LOGGER.error("[ProductiveBeesJS] Error running ProductiveBeesEvents.entityFilter", ex);
            return new EntityFilterHookResult(false, initialKey);
        }
    }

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
            ResourceLocation recipeId,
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
