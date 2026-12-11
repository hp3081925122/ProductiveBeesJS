package com.hp.productivebees_js.kubejs.binding;

import com.hp.productivebees_js.core.BeeDefinitionRegistry;
import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.core.ReloadCacheCleaner;
import cy.jdkdigital.productivebees.common.block.entity.AdvancedBeehiveBlockEntity;
import cy.jdkdigital.productivebees.common.entity.bee.ConfigurableBee;
import cy.jdkdigital.productivebees.common.entity.bee.ProductiveBee;
import cy.jdkdigital.productivebees.common.item.BeeCage;
import cy.jdkdigital.productivebees.common.item.Gene;
import cy.jdkdigital.productivebees.common.item.HoneyTreat;
import cy.jdkdigital.productivebees.compat.jei.ingredients.BeeIngredient;
import cy.jdkdigital.productivebees.compat.jei.ingredients.BeeIngredientFactory;
import cy.jdkdigital.productivebees.init.ModItems;
import cy.jdkdigital.productivebees.setup.BeeReloadListener;
import cy.jdkdigital.productivebees.util.BeeAttribute;
import cy.jdkdigital.productivebees.util.BeeAttributes;
import cy.jdkdigital.productivebees.util.BeeCreator;
import dev.latvian.mods.kubejs.item.ingredient.IngredientJS;
import dev.latvian.mods.kubejs.typings.Info;
import dev.latvian.mods.kubejs.typings.Param;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// KubeJS 6 全局工具绑定（ProductiveBees.*）：覆盖蜜脾/刷怪蛋/基因/蜂蜜零食/蜂笼构造、实体基因读写、世界生成与蜜蜂注册查询。
@Info("ProductiveBeesJS 全局工具对象（ProductiveBees.*）：构造蜜脾/刷怪蛋/基因/蜂蜜零食/蜂笼，读写蜜蜂基因并查询已加载蜜蜂")
public final class ProductiveBeesBinding {
    private ProductiveBeesBinding() {
    }

    // ==================== 物品与配方原料构造 ====================

    @Info("构造指定可配置蜜蜂的蜜脾 ItemStack（数量默认 1；自动规范化 productivebees: 前缀）")
    public static ItemStack comb(String beeId) {
        return BeeIdUtil.createCombStack(beeId, 1);
    }

    @Info("构造指定数量的可配置蜜脾 ItemStack")
    public static ItemStack comb(String beeId, int count) {
        return BeeIdUtil.createCombStack(beeId, count);
    }

    @Info("构造指定可配置蜜蜂的蜜脾块 ItemStack（数量默认 1）")
    public static ItemStack combBlock(String beeId) {
        return BeeIdUtil.createCombBlockStack(beeId, 1);
    }

    @Info("构造指定数量的可配置蜜脾块 ItemStack")
    public static ItemStack combBlock(String beeId, int count) {
        return BeeIdUtil.createCombBlockStack(beeId, count);
    }

    @Info("构造带 EntityTag.type NBT 校验的蜜脾 Ingredient（可直接用于配方输入）")
    public static Ingredient combIngredient(String beeId) {
        return BeeIdUtil.createCombIngredient(beeId);
    }

    @Info("构造带 EntityTag.type NBT 校验的蜜脾块 Ingredient")
    public static Ingredient combBlockIngredient(String beeId) {
        return BeeIdUtil.createCombBlockIngredient(beeId);
    }

    @Info("构造指定蜜蜂的刷怪蛋 ItemStack（兼容可配置蜜蜂与本体独立蜜蜂）")
    public static ItemStack spawnEgg(String beeId) {
        return spawnEgg(beeId, 1);
    }

    @Info("构造指定数量的蜜蜂刷怪蛋 ItemStack")
    public static ItemStack spawnEgg(String beeId, int count) {
        ResourceLocation id = BeeIdUtil.normalizeBeeId(beeId);
        int clampedCount = Math.max(1, count);
        ItemStack stack = BeeCreator.getSpawnEgg(id.toString());
        if (stack.isEmpty()) {
            // 配方加载阶段 BeeReloadListener 尚未完成 apply，对声明式或可配置蜜蜂直接构造可配置刷怪蛋并写入 EntityTag.type
            ResourceLocation confId = BeeIdUtil.normalizeConfigurableBeeId(beeId);
            if (BeeDefinitionRegistry.getEffectiveSnapshot().createdBees().containsKey(confId)
                    || BeeIdUtil.PB_NAMESPACE.equals(id.getNamespace())) {
                stack = new ItemStack(ModItems.CONFIGURABLE_SPAWN_EGG.get(), clampedCount);
                BeeCreator.setTag(confId.toString(), stack);
            }
        } else {
            stack.setCount(clampedCount);
        }
        return stack;
    }

    @Info(value = "构造指定属性与纯度的蜜蜂基因物品", params = {
            @Param(name = "attribute", value = "基因属性（productivity / endurance / temper / behavior / weather_tolerance / type）"),
            @Param(name = "value", value = "基因值（如 very_high、strong、passive、metaturnal、any，type 时传蜜蜂 ID）"),
            @Param(name = "purity", value = "纯度（1 ~ 100）")
    })
    public static ItemStack gene(String attribute, String value, int purity) {
        return gene(attribute, value, purity, 1);
    }

    @Info("构造指定数量、属性与纯度的蜜蜂基因物品")
    public static ItemStack gene(String attribute, String value, int purity, int count) {
        BeeAttribute<Integer> attr = BeeIdUtil.parseBeeAttribute(attribute);
        int clampedPurity = Math.max(1, Math.min(100, purity));
        int clampedCount = Math.max(1, count);
        if (attr == null) {
            String normalizedBee = BeeIdUtil.normalizeBeeId(value).toString();
            return Gene.getStack(normalizedBee, 0, clampedCount, clampedPurity);
        }
        int levelInt = BeeIdUtil.parseGeneValueInt(attr, value);
        return Gene.getStack(attr, levelInt, clampedCount, clampedPurity);
    }

    @Info("快捷构造指定蜜蜂品种的品种基因物品（默认纯度 100）")
    public static ItemStack typeGene(String beeId) {
        return typeGene(beeId, 100);
    }

    @Info("快捷构造指定纯度的蜜蜂品种基因物品")
    public static ItemStack typeGene(String beeId, int purity) {
        return Gene.getStack(BeeIdUtil.normalizeBeeId(beeId).toString(), Math.max(1, Math.min(100, purity)));
    }

    @Info("构造携带指定品种基因的蜂蜜零食（可直接放入孵化器与鸡蛋孵化刷怪蛋）")
    public static ItemStack typeHoneyTreat(String beeId, int purity) {
        return HoneyTreat.getTypeStack(BeeIdUtil.normalizeBeeId(beeId).toString(), Math.max(1, Math.min(100, purity)));
    }

    @Info("构造注入多条属性基因的蜂蜜零食（参数示例：{ productivity: 'very_high', weather_tolerance: 'any' }，纯度默认 100）")
    public static ItemStack honeyTreat(Map<String, Object> geneMap) {
        return honeyTreat(geneMap, 100);
    }

    @Info("构造注入多条属性基因且指定统一纯度的蜂蜜零食")
    public static ItemStack honeyTreat(Map<String, Object> geneMap, int purity) {
        ItemStack treat = new ItemStack(ModItems.HONEY_TREAT.get());
        int clampedPurity = Math.max(1, Math.min(100, purity));
        if (geneMap != null) {
            for (Map.Entry<String, Object> entry : geneMap.entrySet()) {
                if (entry.getValue() == null) {
                    continue;
                }
                ItemStack g = gene(entry.getKey(), String.valueOf(entry.getValue()), clampedPurity, 1);
                HoneyTreat.addGene(treat, g);
            }
        }
        return treat;
    }

    @Info("构造装有指定蜜蜂的普通蜂笼（可选传入属性 Map，如 { productivity: 'very_high', behavior: 'metaturnal' }）")
    public static ItemStack beeCage(Level level, String beeId, @Nullable Map<String, Object> attributes) {
        return buildBeeCage(level, beeId, attributes, false);
    }

    @Info("构造装有指定蜜蜂的普通蜂笼（使用该蜜蜂默认基因）")
    public static ItemStack beeCage(Level level, String beeId) {
        return buildBeeCage(level, beeId, null, false);
    }

    @Info("构造装有指定蜜蜂的坚固蜂笼")
    public static ItemStack sturdyBeeCage(Level level, String beeId, @Nullable Map<String, Object> attributes) {
        return buildBeeCage(level, beeId, attributes, true);
    }

    @Info("构造装有指定蜜蜂的坚固蜂笼（使用该蜜蜂默认基因）")
    public static ItemStack sturdyBeeCage(Level level, String beeId) {
        return buildBeeCage(level, beeId, null, true);
    }

    private static ItemStack buildBeeCage(Level level, String beeId, @Nullable Map<String, Object> attributes, boolean sturdy) {
        Bee bee = BeeIdUtil.createBeeEntity(level, beeId);
        if (bee == null) {
            throw new IllegalArgumentException("无法创建蜜蜂实体: " + beeId);
        }
        if (attributes != null && !attributes.isEmpty()) {
            setBeeGenes(bee, attributes);
        }
        ItemStack cage = new ItemStack(sturdy ? ModItems.STURDY_BEE_CAGE.get() : ModItems.BEE_CAGE.get());
        BeeCage.captureEntity(bee, cage);
        return cage;
    }

    @Info("显式构造离心机/蜂箱产出使用的概率区间输出对象（Map 格式，供 KubeJS 6 配方 Schema 解析）")
    public static Map<String, Object> chancedOutput(Object itemOrTag, int min, int max, float chance) {
        Ingredient ing = itemOrTag instanceof ItemStack stack
                ? BeeIdUtil.toComponentAwareIngredient(stack)
                : IngredientJS.of(itemOrTag);
        int clampedMin = Math.max(1, min);
        int clampedMax = Math.max(clampedMin, max);
        float clampedChance = Math.max(0.0f, Math.min(1.0f, chance));
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("item", ing);
        map.put("min", clampedMin);
        map.put("max", clampedMax);
        map.put("chance", clampedChance);
        return map;
    }

    // ==================== 蜜蜂实体基因与世界操作 ====================

    @Info("读取任意蜜蜂实体上的规范化蜜蜂类型 ID")
    public static String getBeeId(Entity entity) {
        return BeeIdUtil.getEntityBeeId(entity);
    }

    @Info("判断实体是否为可配置蜜蜂（ConfigurableBee）")
    public static boolean isConfigurableBee(Entity entity) {
        return entity instanceof ConfigurableBee;
    }

    @Info("修改可配置蜜蜂实体的蜜蜂品种并可选重置为该品种默认基因")
    public static boolean setConfigurableBeeType(Entity entity, String beeId, boolean resetAttributes) {
        if (entity instanceof ConfigurableBee configurableBee) {
            configurableBee.setBeeType(BeeIdUtil.normalizeConfigurableBeeId(beeId).toString());
            if (resetAttributes) {
                configurableBee.setDefaultAttributes();
            }
            return true;
        }
        return false;
    }

    @Info("读取蜜蜂实体的单条基因属性值（返回序列化名，如 'productivity.very_high'）")
    @Nullable
    public static String getBeeGene(Entity entity, String attribute) {
        if (!(entity instanceof Bee bee)) {
            return null;
        }
        BeeAttribute<Integer> attr = BeeIdUtil.parseBeeAttribute(attribute);
        if (attr == null) {
            return BeeIdUtil.getEntityBeeId(bee);
        }
        if (bee instanceof ProductiveBee pb) {
            Integer val = pb.getAttributeValue(attr);
            return val != null ? BeeIdUtil.formatGeneValue(attr, val) : null;
        }
        return null;
    }

    @Info("读取蜜蜂实体的全部 5 项基因属性 Map")
    public static Map<String, String> getBeeGenes(Entity entity) {
        Map<String, String> result = new LinkedHashMap<>();
        if (!(entity instanceof Bee bee)) {
            return result;
        }
        result.put("type", BeeIdUtil.getEntityBeeId(bee));
        if (bee instanceof ProductiveBee pb) {
            for (BeeAttribute<Integer> attr : BeeAttributes.map.values()) {
                Integer val = pb.getAttributeValue(attr);
                if (val != null) {
                    result.put(attr.toString(), BeeIdUtil.formatGeneValue(attr, val));
                }
            }
        }
        return result;
    }

    @Info("设置蜜蜂实体的单条基因属性（支持简写如 ('productivity', 'very_high')）")
    public static boolean setBeeGene(Entity entity, String attribute, String value) {
        if (!(entity instanceof Bee bee)) {
            return false;
        }
        BeeAttribute<Integer> attr = BeeIdUtil.parseBeeAttribute(attribute);
        if (attr == null) {
            return setConfigurableBeeType(bee, value, false);
        }
        if (bee instanceof ProductiveBee pb) {
            int levelInt = BeeIdUtil.parseGeneValueInt(attr, value);
            pb.setAttributeValue(attr, levelInt);
            return true;
        }
        return false;
    }

    @Info("批量设置蜜蜂实体的多项基因属性")
    public static boolean setBeeGenes(Entity entity, Map<String, Object> geneMap) {
        if (!(entity instanceof Bee) || geneMap == null) {
            return false;
        }
        boolean any = false;
        for (Map.Entry<String, Object> entry : geneMap.entrySet()) {
            if (entry.getValue() != null) {
                any |= setBeeGene(entity, entry.getKey(), String.valueOf(entry.getValue()));
            }
        }
        return any;
    }

    @Info("将蜂蜜零食或基因物品上的基因信息读取为可读列表（每项包含 attribute、value、purity）")
    public static List<Map<String, Object>> readItemGenes(ItemStack stack) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (stack == null || stack.isEmpty()) {
            return result;
        }
        if (stack.getItem() instanceof Gene) {
            Map<String, Object> entry = geneStackToMap(stack);
            if (entry != null) {
                result.add(entry);
            }
        } else if (stack.getItem() instanceof HoneyTreat) {
            ListTag genes = HoneyTreat.getGenes(stack);
            for (Tag tag : genes) {
                if (tag instanceof CompoundTag compound) {
                    ItemStack geneStack = ItemStack.of(compound);
                    Map<String, Object> entry = geneStackToMap(geneStack);
                    if (entry != null) {
                        result.add(entry);
                    }
                }
            }
        }
        return result;
    }

    @Info("在服务端世界指定位置生成一只自定义蜜蜂（可选传入基因属性 Map）")
    @Nullable
    public static Bee spawnBee(ServerLevel level, String beeId, double x, double y, double z, @Nullable Map<String, Object> attributes) {
        Bee bee = BeeIdUtil.createBeeEntity(level, beeId);
        if (bee == null) {
            return null;
        }
        if (attributes != null && !attributes.isEmpty()) {
            setBeeGenes(bee, attributes);
        }
        bee.moveTo(x, y, z, level.random.nextFloat() * 360.0f, 0.0f);
        level.addFreshEntity(bee);
        return bee;
    }

    @Info("在服务端世界指定位置生成一只默认基因的蜜蜂")
    @Nullable
    public static Bee spawnBee(ServerLevel level, String beeId, double x, double y, double z) {
        return spawnBee(level, beeId, x, y, z, null);
    }

    // ==================== 注册表与蜂箱查询 ====================

    @Info("获取当前全部已加载的可配置蜜蜂 ID 列表")
    public static List<String> getConfigurableBeeIds() {
        return BeeReloadListener.INSTANCE.getData().keySet().stream()
                .sorted()
                .toList();
    }

    @Info("获取当前全部可用蜜蜂 ID 列表（包含原版蜂、本体独立蜂与全部可配置蜜蜂）")
    public static List<String> getAllBeeIds() {
        return BeeIngredientFactory.getOrCreateList(true).keySet().stream()
                .sorted()
                .toList();
    }

    @Info("检查指定蜜蜂 ID 是否已加载（兼容简写如 'diamond'）")
    public static boolean beeExists(String beeId) {
        String id = BeeIdUtil.normalizeBeeId(beeId).toString();
        if (BeeReloadListener.INSTANCE.getData(id) != null) {
            return true;
        }
        BeeIngredient ing = BeeIngredientFactory.getIngredient(id).get();
        return ing != null;
    }

    @Info("获取指定可配置蜜蜂的原始 NBT 数据副本（不存在则返回 null）")
    @Nullable
    public static CompoundTag getBeeData(String beeId) {
        CompoundTag tag = BeeReloadListener.INSTANCE.getData(BeeIdUtil.normalizeConfigurableBeeId(beeId).toString());
        return tag != null ? tag.copy() : null;
    }

    @Info("查询高级蜂箱当前存储的蜜蜂数量（非高级蜂箱返回 -1）")
    public static int getHiveBeeCount(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof AdvancedBeehiveBlockEntity hive) {
            return hive.getOccupantCount();
        }
        return -1;
    }

    @Info("手动清理 Productive Bees 本体的所有静态配方缓存（通常在 /reload 时已自动清理）")
    public static void clearRecipeCaches() {
        ReloadCacheCleaner.clearAllStaticCaches();
    }

    @Nullable
    private static Map<String, Object> geneStackToMap(ItemStack geneStack) {
        if (geneStack == null || geneStack.isEmpty()) {
            return null;
        }
        String attrName = Gene.getAttributeName(geneStack);
        if (attrName == null || attrName.isBlank()) {
            return null;
        }
        BeeAttribute<Integer> attr = BeeAttributes.getAttributeByName(attrName);
        int purity = Gene.getPurity(geneStack);
        Map<String, Object> map = new LinkedHashMap<>();
        if (attr != null) {
            map.put("attribute", attr.toString());
            map.put("value", BeeIdUtil.formatGeneValue(attr, Gene.getValue(geneStack)));
        } else {
            map.put("attribute", "type");
            map.put("value", attrName);
        }
        map.put("purity", purity);
        return map;
    }
}
