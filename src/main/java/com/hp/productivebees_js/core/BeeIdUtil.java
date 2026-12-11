package com.hp.productivebees_js.core;

import cy.jdkdigital.productivebees.common.entity.bee.ConfigurableBee;
import cy.jdkdigital.productivebees.common.entity.bee.ProductiveBee;
import cy.jdkdigital.productivebees.compat.jei.ingredients.BeeIngredient;
import cy.jdkdigital.productivebees.compat.jei.ingredients.BeeIngredientFactory;
import cy.jdkdigital.productivebees.init.ModItems;
import cy.jdkdigital.productivebees.util.BeeAttribute;
import cy.jdkdigital.productivebees.util.BeeAttributes;
import cy.jdkdigital.productivebees.util.BeeCreator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.crafting.StrictNBTIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;

// 蜜蜂 ID 规范化、NBT 原料构造与 1.20.1 基因枚举解析工具类。
public final class BeeIdUtil {
    public static final String PB_NAMESPACE = "productivebees";

    private BeeIdUtil() {
    }

    // 规范化蜜蜂 ID：省略命名空间时默认补全为 productivebees:（保留原版 minecraft:bee 等带命名空间的实体 ID）
    public static ResourceLocation normalizeBeeId(String raw) {
        if (raw == null) {
            throw new IllegalArgumentException("蜜蜂 ID 不能为空");
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("蜜蜂 ID 不能为空字符串");
        }
        if (trimmed.contains(":")) {
            return new ResourceLocation(trimmed);
        }
        return new ResourceLocation(PB_NAMESPACE, trimmed);
    }

    // 强制规范化为可配置蜜蜂使用的 productivebees:<path> ID
    public static ResourceLocation normalizeConfigurableBeeId(String raw) {
        ResourceLocation parsed = normalizeBeeId(raw);
        if (!PB_NAMESPACE.equals(parsed.getNamespace())) {
            return new ResourceLocation(PB_NAMESPACE, parsed.getPath());
        }
        return parsed;
    }

    // 获取任意蜜蜂实体的规范化类型键（可配置蜜蜂返回其 beeType，普通蜜蜂返回实体注册 ID）
    public static String getEntityBeeId(Entity entity) {
        if (entity instanceof ConfigurableBee configurableBee) {
            String type = configurableBee.getBeeType();
            if (type != null && !type.isBlank()) {
                return type;
            }
        }
        if (entity instanceof ProductiveBee productiveBee) {
            String type = productiveBee.getBeeType();
            if (type != null && !type.isBlank()) {
                return type;
            }
        }
        if (entity instanceof Bee bee) {
            return BeeIngredientFactory.getIngredientKey(bee);
        }
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
    }

    // 构造带 EntityTag.type NBT 的可配置蜜脾 ItemStack
    public static ItemStack createCombStack(String beeId, int count) {
        ResourceLocation type = normalizeConfigurableBeeId(beeId);
        ItemStack stack = new ItemStack(ModItems.CONFIGURABLE_HONEYCOMB.get(), Math.max(1, count));
        BeeCreator.setTag(type.toString(), stack);
        return stack;
    }

    // 构造带 EntityTag.type NBT 的可配置蜜脾块 ItemStack
    public static ItemStack createCombBlockStack(String beeId, int count) {
        ResourceLocation type = normalizeConfigurableBeeId(beeId);
        ItemStack stack = new ItemStack(ModItems.CONFIGURABLE_COMB_BLOCK.get(), Math.max(1, count));
        BeeCreator.setTag(type.toString(), stack);
        return stack;
    }

    // 构造自动保留 EntityTag NBT 的 Ingredient
    public static Ingredient toComponentAwareIngredient(ItemStack stack) {
        if (stack.isEmpty()) {
            return Ingredient.EMPTY;
        }
        if (stack.hasTag() && stack.getTag() != null && !stack.getTag().isEmpty()) {
            return StrictNBTIngredient.of(stack.copy());
        }
        return Ingredient.of(stack);
    }

    // 构造可配置蜜脾的 StrictNBTIngredient
    public static Ingredient createCombIngredient(String beeId) {
        return StrictNBTIngredient.of(createCombStack(beeId, 1));
    }

    // 构造可配置蜜脾块的 StrictNBTIngredient
    public static Ingredient createCombBlockIngredient(String beeId) {
        return StrictNBTIngredient.of(createCombBlockStack(beeId, 1));
    }

    // 解析 1.20.1 基因属性（兼容大小写与简写；type 属性返回 null 由调用方特殊处理）
    @Nullable
    public static BeeAttribute<Integer> parseBeeAttribute(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("基因属性名不能为空");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        if ("type".equals(normalized)) {
            return null;
        }
        if ("weather".equals(normalized) || "tolerance".equals(normalized)) {
            return BeeAttributes.WEATHER_TOLERANCE;
        }
        BeeAttribute<Integer> attr = BeeAttributes.getAttributeByName(normalized);
        if (attr != null) {
            return attr;
        }
        throw new IllegalArgumentException("未知的基因属性: " + raw + "（合法值: type, productivity, endurance, temper, behavior, weather_tolerance）");
    }

    // 解析基因值为 1.20.1 内部整型等级（兼容数字字符串、简写如 'high'、前缀简写如 'productivity.high' 及完整翻译键）
    public static int parseGeneValueInt(BeeAttribute<Integer> attribute, String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("基因值不能为空");
        }
        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        try {
            return Integer.parseInt(normalized);
        } catch (NumberFormatException ignored) {
        }
        Map<Integer, String> keys = BeeAttributes.keyMap.get(attribute);
        if (keys != null) {
            String attrPrefix = attribute.toString().toLowerCase(Locale.ROOT) + ".";
            for (Map.Entry<Integer, String> entry : keys.entrySet()) {
                String fullKey = entry.getValue().toLowerCase(Locale.ROOT);
                int lastDot = fullKey.lastIndexOf('.');
                String shortVal = lastDot >= 0 ? fullKey.substring(lastDot + 1) : fullKey;
                String canonical = attrPrefix + shortVal;
                if (fullKey.equals(normalized) || canonical.equals(normalized) || shortVal.equals(normalized)) {
                    return entry.getKey();
                }
            }
        }
        throw new IllegalArgumentException("未知的基因值: " + raw + "（属性 " + attribute + "）");
    }

    // 将 1.20.1 整型基因等级格式化为统一标准名称（如 'productivity.high'）
    public static String formatGeneValue(BeeAttribute<Integer> attribute, int value) {
        Map<Integer, String> keys = BeeAttributes.keyMap.get(attribute);
        if (keys != null && keys.containsKey(value)) {
            String fullKey = keys.get(value);
            int lastDot = fullKey.lastIndexOf('.');
            String shortVal = lastDot >= 0 ? fullKey.substring(lastDot + 1) : fullKey;
            return attribute + "." + shortVal;
        }
        return String.valueOf(value);
    }

    // 按蜜蜂 ID 创建实体实例（自动处理可配置蜜蜂与非可配置实体）
    @Nullable
    public static Bee createBeeEntity(Level level, String beeId) {
        ResourceLocation id = normalizeBeeId(beeId);
        BeeIngredient ingredient = BeeIngredientFactory.getIngredient(id.toString()).get();
        Entity entity = null;
        if (ingredient != null) {
            entity = ingredient.getBeeEntity().create(level);
            if (entity instanceof ConfigurableBee configurableBee && ingredient.isConfigurable()) {
                configurableBee.setBeeType(ingredient.getBeeType().toString());
                configurableBee.setDefaultAttributes();
            }
        } else if (BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.get(id);
            entity = entityType.create(level);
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
