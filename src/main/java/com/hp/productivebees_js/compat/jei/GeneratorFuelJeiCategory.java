package com.hp.productivebees_js.compat.jei;

import com.hp.productivebees_js.ProductiveBeesJS;
import com.hp.productivebees_js.core.GeneratorFuelRule;
import com.hp.productivebees_js.core.ProductiveBeesJSRegistry;
import cy.jdkdigital.productivebees.ProductiveBeesConfig;
import cy.jdkdigital.productivebees.init.ModBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

// JEI 分类：展示 KubeJS 为蜂蜜发电机注册的自定义流体燃料与物品转液体燃料（使用 JEI 原生槽位材质，兼容界面缩放）。
public class GeneratorFuelJeiCategory implements IRecipeCategory<GeneratorFuelJeiCategory.DisplayRecipe> {
    public static final IRecipeType<DisplayRecipe> TYPE =
            IRecipeType.create(ProductiveBeesJS.MOD_ID, "generator_fuels", DisplayRecipe.class);

    public enum Kind {
        FLUID_FUEL,
        ITEM_TO_FLUID
    }

    public record DisplayRecipe(
            Kind kind,
            List<ItemStack> inputItems,
            List<FluidStack> fluids,
            ItemStack remainder,
            int energyPerTick,
            int fluidPerTick
    ) {
    }

    private static final int WIDTH = 160;
    private static final int HEIGHT = 36;

    private final Component title;
    private final IDrawable icon;

    public GeneratorFuelJeiCategory(IGuiHelper guiHelper) {
        this.title = Component.translatable("productivebees_js.jei.category.generator_fuels");
        this.icon = guiHelper.createDrawableItemLike(ModBlocks.HONEY_GENERATOR.get());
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
        if (recipe.kind() == Kind.FLUID_FUEL) {
            builder.addSlot(RecipeIngredientRole.INPUT, 4, 9)
                    .setStandardSlotBackground()
                    .setFluidRenderer(1000, false, 16, 16)
                    .addIngredients(NeoForgeTypes.FLUID_STACK, recipe.fluids());
        } else {
            builder.addSlot(RecipeIngredientRole.INPUT, 4, 9)
                    .setStandardSlotBackground()
                    .addItemStacks(recipe.inputItems());
            builder.addSlot(RecipeIngredientRole.OUTPUT, 26, 9)
                    .setStandardSlotBackground()
                    .setFluidRenderer(Math.max(1000, recipe.fluidPerTick()), false, 16, 16)
                    .addIngredients(NeoForgeTypes.FLUID_STACK, recipe.fluids());
            if (!recipe.remainder().isEmpty()) {
                builder.addSlot(RecipeIngredientRole.OUTPUT, 48, 9)
                        .setStandardSlotBackground()
                        .addItemStack(recipe.remainder());
            }
        }
    }

    @Override
    public void draw(DisplayRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphicsExtractor guiGraphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        if (recipe.kind() == Kind.FLUID_FUEL) {
            Component powerText = Component.translatable("productivebees_js.jei.generator.power", recipe.energyPerTick());
            Component rateText = Component.translatable("productivebees_js.jei.generator.consume", recipe.fluidPerTick());
            guiGraphics.text(font, powerText, 28, 7, 0xFF404040, false);
            guiGraphics.text(font, rateText, 28, 19, 0xFF404040, false);
        } else {
            int x = recipe.remainder().isEmpty() ? 48 : 70;
            Component typeText = Component.translatable("productivebees_js.jei.generator.item_convert");
            Component amountText = Component.translatable("productivebees_js.jei.generator.amount", recipe.fluidPerTick());
            guiGraphics.text(font, typeText, x, 7, 0xFF404040, false);
            guiGraphics.text(font, amountText, x, 19, 0xFF404040, false);
        }
    }

    public static List<DisplayRecipe> createRecipes() {
        ProductiveBeesJSRegistry.Snapshot snapshot = ProductiveBeesJSRegistry.getClientSnapshot();
        List<DisplayRecipe> list = new ArrayList<>();

        int defaultPower = ProductiveBeesConfig.GENERAL.generatorPowerGen.get();
        int defaultConsume = ProductiveBeesConfig.GENERAL.generatorHoneyUse.get();

        for (GeneratorFuelRule.FluidFuel rule : snapshot.generatorFluidFuels()) {
            List<FluidStack> fluids = expandFluids(rule, 1000);
            if (!fluids.isEmpty()) {
                int fe = rule.energyPerTick() > 0 ? rule.energyPerTick() : defaultPower;
                int mb = rule.fluidPerTick() > 0 ? rule.fluidPerTick() : defaultConsume;
                list.add(new DisplayRecipe(Kind.FLUID_FUEL, List.of(), fluids, ItemStack.EMPTY, fe, mb));
            }
        }

        for (GeneratorFuelRule.ItemFuel rule : snapshot.generatorItemFuels()) {
            List<ItemStack> items = expandItems(rule);
            Fluid fluid = rule.resolveFluid();
            if (!items.isEmpty() && fluid != null) {
                list.add(new DisplayRecipe(
                        Kind.ITEM_TO_FLUID,
                        items,
                        List.of(new FluidStack(fluid, rule.fluidAmount())),
                        rule.createRemainderStack(),
                        0,
                        rule.fluidAmount()
                ));
            }
        }
        return list;
    }

    private static List<FluidStack> expandFluids(GeneratorFuelRule.FluidFuel rule, int amount) {
        List<FluidStack> result = new ArrayList<>();
        if (rule.isTag()) {
            TagKey<Fluid> tag = TagKey.create(Registries.FLUID, rule.targetId());
            for (Holder<Fluid> holder : BuiltInRegistries.FLUID.getTagOrEmpty(tag)) {
                Fluid fluid = holder.value();
                if (fluid != Fluids.EMPTY && fluid.isSource(fluid.defaultFluidState())) {
                    result.add(new FluidStack(fluid, amount));
                }
            }
        } else {
            Fluid fluid = BuiltInRegistries.FLUID.getValue(rule.targetId());
            if (fluid != null && fluid != Fluids.EMPTY) {
                result.add(new FluidStack(fluid, amount));
            }
        }
        return result;
    }

    private static List<ItemStack> expandItems(GeneratorFuelRule.ItemFuel rule) {
        List<ItemStack> result = new ArrayList<>();
        if (rule.isTag()) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, rule.targetId());
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
                Item item = holder.value();
                if (item != Items.AIR) {
                    result.add(new ItemStack(item));
                }
            }
        } else {
            Item item = BuiltInRegistries.ITEM.getValue(rule.targetId());
            if (item != null && item != Items.AIR) {
                result.add(new ItemStack(item));
            }
        }
        return result;
    }
}
