package com.hp.productivebees_js.kubejs.event;

import cy.jdkdigital.productivelib.event.CollectValidUpgradesEvent;
import dev.latvian.mods.kubejs.event.KubeEvent;
import dev.latvian.mods.kubejs.typings.Info;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

// 桥接 ProductiveLib 原生 CollectValidUpgradesEvent：动态增删各可升级机器/蜂箱允许插入的升级卡。
@Info("修改 Productive Bees / ProductiveLib 可升级机器允许插入的升级卡列表")
public class ValidUpgradesEventJS implements KubeEvent {
    private final CollectValidUpgradesEvent nativeEvent;

    public ValidUpgradesEventJS(CollectValidUpgradesEvent nativeEvent) {
        this.nativeEvent = nativeEvent;
    }

    @Info("获取目标机器方块实体")
    public BlockEntity getBlockEntity() {
        return nativeEvent.getBlockEntity();
    }

    @Info("获取目标机器方块 ID 字符串（如 'productivebees:advanced_oak_beehive' 或 'productivebees:centrifuge'）")
    public String getBlockId() {
        BlockEntity be = nativeEvent.getBlockEntity();
        if (be == null) {
            return "";
        }
        return BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock()).toString();
    }

    @Info("获取目标机器方块实体类型 ID 字符串")
    public String getBlockEntityTypeId() {
        BlockEntity be = nativeEvent.getBlockEntity();
        if (be == null) {
            return "";
        }
        Identifier key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType());
        return key != null ? key.toString() : "";
    }

    @Info("获取当前允许的升级物品 ID 列表")
    public List<String> getValidUpgradeIds() {
        return nativeEvent.getValidUpgrades().stream()
                .map(item -> BuiltInRegistries.ITEM.getKey(item).toString())
                .toList();
    }

    @Info("向该机器追加一个允许插入的升级物品（传物品 ID，例如 'productivelib:upgrade_time_2'）")
    public void add(String itemId) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId.trim()));
        if (item != null && item != Items.AIR && !nativeEvent.getValidUpgrades().contains(item)) {
            nativeEvent.addValidUpgrade(item);
        }
    }

    @Info("从该机器的允许列表中移除一个升级物品")
    public void remove(String itemId) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId.trim()));
        if (item != null) {
            nativeEvent.getValidUpgrades().remove(item);
        }
    }

    @Info("清空该机器当前所有允许的升级物品")
    public void clear() {
        nativeEvent.getValidUpgrades().clear();
    }
}
