package com.hp.productivebees_js.compat.jei;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.BlockBreakSpawnRule;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import cy.jdkdigital.productivebees.common.crafting.ingredient.BeeIngredient;
import cy.jdkdigital.productivebees.common.crafting.ingredient.BeeIngredientFactory;
import cy.jdkdigital.productivebees.compat.jei.ProductiveBeesJeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// JEI 分类：展示 KubeJS 注册的破坏方块生成蜜蜂规则。
public class BlockBreakSpawnJeiCategory implements IRecipeCategory<BlockBreakSpawnJeiCategory.DisplayRecipe> {
    public static final IRecipeType<DisplayRecipe> TYPE =
            IRecipeType.create(ProductiveBeesJS.MOD_ID, "block_break_spawns", DisplayRecipe.class);

    public record DisplayRecipe(
            String ruleId,
            List<ItemStack> blockStacks,
            BeeIngredient bee,
            int minCount,
            int maxCount,
            float chance,
            boolean angry
    ) {
    }

    private static final int WIDTH = 160;
    private static final int HEIGHT = 36;

    private final Component title;
    private final IDrawable icon;

    public BlockBreakSpawnJeiCategory(IGuiHelper guiHelper) {
        this.title = Component.translatable("productivebees_js.jei.category.block_break_spawns");
        this.icon = guiHelper.createDrawableItemLike(Items.IRON_PICKAXE);
    }

    @Override
    public IRecipeType<DisplayRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, DisplayRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 4, 9)
                .setStandardSlotBackground()
                .addItemStacks(recipe.blockStacks());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 28, 9)
                .setStandardSlotBackground()
                .addIngredient(ProductiveBeesJeiPlugin.BEE_INGREDIENT, recipe.bee());
    }

    @Override
    public void draw(DisplayRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        String pct = String.format(Locale.ROOT, "%.1f%%", recipe.chance() * 100.0f);
        String countText = recipe.minCount() == recipe.maxCount()
                ? String.valueOf(recipe.minCount())
                : recipe.minCount() + "-" + recipe.maxCount();
        Component line1 = Component.translatable("productivebees_js.jei.block_break.chance", pct);
        Component line2 = recipe.angry()
                ? Component.translatable("productivebees_js.jei.block_break.count_angry", countText)
                : Component.translatable("productivebees_js.jei.block_break.count", countText);
        guiGraphics.text(font, line1, 52, 7, 0xFF404040, false);
        guiGraphics.text(font, line2, 52, 19, 0xFF404040, false);
    }

    public static List<DisplayRecipe> createRecipes() {
        ProductiveBeesJSRegistry.Snapshot snapshot = ProductiveBeesJSRegistry.getClientSnapshot();
        List<DisplayRecipe> list = new ArrayList<>();
        for (BlockBreakSpawnRule rule : snapshot.blockBreakSpawns()) {
            BeeIngredient bee = BeeIngredientFactory.getIngredient(rule.beeId()).get();
            List<ItemStack> blocks = expandBlocks(rule);
            if (bee != null && !blocks.isEmpty()) {
                list.add(new DisplayRecipe(
                        rule.id(),
                        blocks,
                        bee,
                        rule.minCount(),
                        rule.maxCount(),
                        rule.chance(),
                        rule.angry()
                ));
            }
        }
        return list;
    }

    private static List<ItemStack> expandBlocks(BlockBreakSpawnRule rule) {
        List<ItemStack> result = new ArrayList<>();
        if (rule.isTag()) {
            TagKey<Block> tag = TagKey.create(Registries.BLOCK, rule.targetId());
            for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) {
                Item item = holder.value().asItem();
                if (item != Items.AIR) {
                    result.add(new ItemStack(item));
                }
            }
        } else {
            Block block = BuiltInRegistries.BLOCK.getValue(rule.targetId());
            if (block != null && block != Blocks.AIR && block.asItem() != Items.AIR) {
                result.add(new ItemStack(block.asItem()));
            }
        }
        return result;
    }
}
