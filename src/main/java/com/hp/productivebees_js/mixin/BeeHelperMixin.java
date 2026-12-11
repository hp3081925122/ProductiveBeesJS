package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.core.BeeIdUtil;
import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import cy.jdkdigital.productivebees.common.recipe.BeeConversionRecipe;
import cy.jdkdigital.productivebees.init.ModRecipeTypes;
import cy.jdkdigital.productivebees.util.BeeHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

// 挂接蜜蜂物品右键转化钩子（beeConversion）与交配繁殖后代钩子（beeBreeding）。
@Mixin(BeeHelper.class)
public abstract class BeeHelperMixin {
    @Inject(method = "itemInteract", at = @At("HEAD"), cancellable = true)
    private static void productiveBeesJS$hookBeeConversion(
            Bee entity,
            ItemStack itemStack,
            ServerLevel level,
            Player player,
            CallbackInfoReturnable<Entity> cir
    ) {
        if (!ProductiveBeesEvents.BEE_CONVERSION.hasListeners()) {
            return;
        }
        BeeHelper.IdentifierInventory beeInv = new BeeHelper.IdentifierInventory(
                entity,
                String.valueOf(BuiltInRegistries.ITEM.getKey(itemStack.getItem()))
        );
        List<BeeConversionRecipe> matched = new ArrayList<>();
        Collection<RecipeHolder<BeeConversionRecipe>> allRecipes = level.recipeAccess()
                .recipeMap()
                .byType(ModRecipeTypes.BEE_CONVERSION_TYPE.get());
        for (RecipeHolder<BeeConversionRecipe> entry : allRecipes) {
            BeeConversionRecipe recipe = entry.value();
            if (recipe.matches(beeInv, level)) {
                matched.add(recipe);
            }
        }

        String defaultResultId = null;
        boolean defaultConsume = false;
        if (!matched.isEmpty()) {
            BeeConversionRecipe chosen = matched.get(level.getRandom().nextInt(matched.size()));
            defaultConsume = true;
            if (level.getRandom().nextFloat() < chosen.chance && chosen.result.get() != null) {
                defaultResultId = chosen.result.get().getBeeType().toString();
            }
        }

        ProductiveBeesRuntimeBridge.ConversionHookResult hook = ProductiveBeesRuntimeBridge.fireBeeConversion(
                level, player, entity, itemStack, defaultResultId, defaultConsume
        );
        if (!hook.handled()) {
            return;
        }
        if (hook.canceled()) {
            cir.setReturnValue(null);
            return;
        }

        Entity newBee = null;
        if (hook.resultBeeId() != null && !hook.resultBeeId().isBlank()) {
            newBee = BeeIdUtil.createBeeEntity(level, hook.resultBeeId());
            if (newBee instanceof Bee targetBee) {
                BeeHelper.setOffspringAttributes(targetBee, entity, entity);
                targetBee.setAge(entity.getAge());
            }
        }
        if (hook.consumeItem() && !player.isCreative()) {
            itemStack.shrink(1);
        }
        if (newBee != null) {
            BlockPos pos = entity.blockPosition();
            newBee.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, newBee.getYRot(), newBee.getXRot());
            if (newBee instanceof LivingEntity living) {
                living.setHealth(entity.getHealth());
                living.yBodyRot = entity.yBodyRot;
            }
            if (newBee instanceof Animal animal && entity.getAge() > 0) {
                animal.setAge(entity.getAge());
            }
        }
        cir.setReturnValue(newBee);
    }

    @Inject(method = "getBreedingResult", at = @At("RETURN"), cancellable = true)
    private static void productiveBeesJS$hookBeeBreeding(
            Bee beeEntity,
            AgeableMob targetEntity,
            ServerLevel world,
            CallbackInfoReturnable<Entity> cir
    ) {
        if (!ProductiveBeesEvents.BEE_BREEDING.hasListeners()) {
            return;
        }
        Entity result = ProductiveBeesRuntimeBridge.fireBeeBreeding(world, beeEntity, targetEntity, cir.getReturnValue());
        cir.setReturnValue(result);
    }
}
