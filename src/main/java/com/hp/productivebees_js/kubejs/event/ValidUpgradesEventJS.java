package com.hp.productivebees_js.kubejs.event;

import dev.latvian.mods.kubejs.event.EventJS;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.rhino.util.HideFromJS;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// 动态增删各可升级机器/蜂箱允许插入的升级卡（1.20.1 由 UpgradeHandlerMixin 精准补齐）。
@Info("修改 Productive Bees / ProductiveLib 可升级机器允许插入的升级卡列表")
public class ValidUpgradesEventJS extends EventJS {
    private final BlockEntity blockEntity;
    private final Set<Item> validUpgrades;

    public ValidUpgradesEventJS(BlockEntity blockEntity, List<Item> initialUpgrades) {
        this.blockEntity = blockEntity;
        this.validUpgrades = new LinkedHashSet<>(initialUpgrades);
    }

    @Info("获取目标机器方块实体")
    public BlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Info("获取目标机器方块 ID 字符串（如 'productivebees:advanced_oak_beehive' 或 'productivebees:centrifuge'）")
    public String getBlockId() {
        if (blockEntity == null) {
            return "";
        }
        return BuiltInRegistries.BLOCK.getKey(blockEntity.getBlockState().getBlock()).toString();
    }

    @Info("获取目标机器方块实体类型 ID 字符串")
    public String getBlockEntityTypeId() {
        if (blockEntity == null) {
            return "";
        }
        ResourceLocation key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(blockEntity.getType());
        return key != null ? key.toString() : "";
    }

    @Info("获取当前允许的升级物品 ID 列表")
    public List<String> getValidUpgradeIds() {
        List<String> ids = new ArrayList<>(validUpgrades.size());
        for (Item item : validUpgrades) {
            ids.add(BuiltInRegistries.ITEM.getKey(item).toString());
        }
        return ids;
    }

    @Info("向该机器追加一个允许插入的升级物品（传物品 ID，例如 'productivebees:upgrade_productivity'）")
    public void add(String itemId) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(itemId.trim()));
        if (item != Items.AIR) {
            validUpgrades.add(item);
        }
    }

    @Info("从该机器的允许列表中移除一个升级物品")
    public void remove(String itemId) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(itemId.trim()));
        validUpgrades.remove(item);
    }

    @Info("清空该机器当前所有允许的升级物品")
    public void clear() {
        validUpgrades.clear();
    }

    @HideFromJS
    public Set<Item> getResolvedUpgrades() {
        return validUpgrades;
    }
}
