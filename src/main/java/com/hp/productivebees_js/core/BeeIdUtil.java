package com.hp.productivebees_js.core;

import cy.jdkdigital.productivebees.common.crafting.ingredient.BeeIngredient;
import cy.jdkdigital.productivebees.common.crafting.ingredient.BeeIngredientFactory;
import cy.jdkdigital.productivebees.common.crafting.ingredient.ComponentIngredient;
import cy.jdkdigital.productivebees.common.entity.bee.ConfigurableBee;
import cy.jdkdigital.productivebees.common.entity.bee.ProductiveBee;
import cy.jdkdigital.productivebees.init.ModDataComponents;
import cy.jdkdigital.productivebees.init.ModItems;
import cy.jdkdigital.productivebees.util.BeeCreator;
import cy.jdkdigital.productivebees.util.GeneAttribute;
import cy.jdkdigital.productivebees.util.GeneValue;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

// 蜜蜂 ID 规范化、组件原料构造与基因枚举解析工具类（26.1.2）。
public final class BeeIdUtil {
    public static final String PB_NAMESPACE = "productivebees";

    private BeeIdUtil() {
    }

    // 规范化蜜蜂 ID：省略命名空间时默认补全为 productivebees:（保留原版 minecraft:bee 等带命名空间的实体 ID）
    public static Identifier normalizeBeeId(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("蜜蜂 ID 不能为空");
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("蜜蜂 ID 不能为空字符串");
        }
        if (trimmed.contains(":")) {
            return Identifier.parse(trimmed);
        }
        return Identifier.fromNamespaceAndPath(PB_NAMESPACE, trimmed);
    }

    // 强制规范化为可配置蜜蜂使用的 productivebees:<path> ID，匹配本体硬编码的翻译键与 JEI 扫描规则
    public static Identifier normalizeConfigurableBeeId(String raw) {
        Identifier parsed = normalizeBeeId(raw);
        if (!PB_NAMESPACE.equals(parsed.getNamespace())) {
            return Identifier.fromNamespaceAndPath(PB_NAMESPACE, parsed.getPath());
        }
        return parsed;
    }

    // 获取任意蜜蜂实体的规范化类型键（可配置蜜蜂返回其 beeType，普通蜜蜂返回实体注册 ID）
    public static String getEntityBeeId(Entity entity) {
        if (entity instanceof ConfigurableBee configurableBee) {
            Identifier type = configurableBee.getBeeType();
            if (type != null) {
                return type.toString();
            }
        }
        if (entity instanceof ProductiveBee productiveBee) {
            Identifier type = productiveBee.getBeeType();
            if (type != null) {
                return type.toString();
            }
        }
        if (entity instanceof Bee bee) {
            return BeeIngredientFactory.getIngredientKey(bee);
        }
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    // 构造带 bee_type 组件的可配置蜜脾 ItemStack
    public static ItemStack createCombStack(String beeId, int count) {
        Identifier type = normalizeConfigurableBeeId(beeId);
        ItemStack stack = new ItemStack(ModItems.CONFIGURABLE_HONEYCOMB.get(), Math.max(1, count));
        BeeCreator.setType(type, stack);
        return stack;
    }

    // 构造带 bee_type 组件的可配置蜜脾块 ItemStack
    public static ItemStack createCombBlockStack(String beeId, int count) {
        Identifier type = normalizeConfigurableBeeId(beeId);
        ItemStack stack = new ItemStack(ModItems.CONFIGURABLE_COMB_BLOCK.get(), Math.max(1, count));
        BeeCreator.setType(type, stack);
        return stack;
    }

    // 构造自动保留 productivebees:bee_type / minecraft:entity_data 组件的 Ingredient
    public static Ingredient toComponentAwareIngredient(ItemStack stack) {
        if (stack.isEmpty()) {
            return Ingredient.of();
        }
        if (stack.has(ModDataComponents.BEE_TYPE.get()) || stack.has(DataComponents.ENTITY_DATA)) {
            return ComponentIngredient.of(stack);
        }
        return Ingredient.of(stack.getItem());
    }

    // 构造可配置蜜脾的 ComponentIngredient
    public static Ingredient createCombIngredient(String beeId) {
        return ComponentIngredient.of(createCombStack(beeId, 1));
    }

    // 构造可配置蜜脾块的 ComponentIngredient
    public static Ingredient createCombBlockIngredient(String beeId) {
        return ComponentIngredient.of(createCombBlockStack(beeId, 1));
    }

    // 解析基因属性名（兼容大小写与简写）
    public static GeneAttribute parseGeneAttribute(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("基因属性名不能为空");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (GeneAttribute attr : GeneAttribute.values()) {
            if (attr.getSerializedName().equals(normalized) || attr.name().equalsIgnoreCase(normalized)) {
                return attr;
            }
        }
        if ("weather".equals(normalized) || "tolerance".equals(normalized)) {
            return GeneAttribute.WEATHER_TOLERANCE;
        }
        throw new IllegalArgumentException("未知的基因属性: " + raw + "（合法值: type, productivity, endurance, temper, behavior, weather_tolerance）");
    }

    // 解析基因值（支持完整名如 'productivity.very_high'、属性+简写如 ('productivity', 'very_high') 或枚举名）
    public static GeneValue parseGeneValue(@Nullable GeneAttribute attribute, String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("基因值不能为空");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        GeneValue direct = GeneValue.byName(normalized);
        if (direct != null) {
            return direct;
        }
        for (GeneValue value : GeneValue.values()) {
            if (value.name().equalsIgnoreCase(normalized)) {
                return value;
            }
        }
        if (attribute != null && attribute != GeneAttribute.TYPE) {
            String prefixed = attribute.getSerializedName() + "." + normalized;
            GeneValue byPrefix = GeneValue.byName(prefixed);
            if (byPrefix != null) {
                return byPrefix;
            }
        }
        throw new IllegalArgumentException("未知的基因值: " + raw + (attribute != null ? "（属性 " + attribute.getSerializedName() + "）" : ""));
    }

    // 按蜜蜂 ID 创建实体实例（自动处理可配置蜜蜂与非可配置实体）
    @Nullable
    public static Bee createBeeEntity(net.minecraft.world.level.Level level, String beeId) {
        Identifier id = normalizeBeeId(beeId);
        BeeIngredient ingredient = BeeIngredientFactory.getIngredient(id).get();
        Entity entity = null;
        if (ingredient != null) {
            entity = ingredient.getBeeEntity().create(level, EntitySpawnReason.EVENT);
            if (entity instanceof ConfigurableBee configurableBee && ingredient.isConfigurable()) {
                configurableBee.setBeeType(ingredient.getBeeType().toString());
                configurableBee.setDefaultAttributes();
            }
        } else if (BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(id);
            if (entityType != null) {
                entity = entityType.create(level, EntitySpawnReason.EVENT);
            }
        }
        return entity instanceof Bee bee ? bee : null;
    }

    // 规范化颜色字符串为 #RRGGBB
    public static String normalizeHexColor(Object colorObj) {
        if (colorObj instanceof Number num) {
            return String.format("#%06x", num.intValue() & 0xFFFFFF);
        }
        String s = String.valueOf(colorObj).trim();
        if (s.startsWith("0x") || s.startsWith("0X")) {
            s = s.substring(2);
        } else if (s.startsWith("#")) {
            s = s.substring(1);
        }
        if (s.length() == 8) {
            s = s.substring(2);
        }
        if (s.length() != 6) {
            throw new IllegalArgumentException("颜色值格式无效，应为 #RRGGBB 或 RGB 整数: " + colorObj);
        }
        Integer.parseInt(s, 16);
        return "#" + s.toLowerCase(Locale.ROOT);
    }
}
