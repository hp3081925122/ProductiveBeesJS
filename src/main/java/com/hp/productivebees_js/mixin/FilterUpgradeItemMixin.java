package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.event.ProductiveBeesRuntimeBridge;
import com.hp.productivebees_js.kubejs.ProductiveBeesEvents;
import cy.jdkdigital.productivebees.common.item.FilterUpgradeItem;
import cy.jdkdigital.productivebees.compat.jei.ingredients.BeeIngredientFactory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 补齐 1.20.1 缺失的 entityFilter 钩子：使用过滤升级卡右键蜜蜂录入时触发 ProductiveBeesEvents.entityFilter，支持修改键或取消。
@Mixin(FilterUpgradeItem.class)
public abstract class FilterUpgradeItemMixin {
    private static final String FILTER_KEY = "productivebees_allowed_bees";

    @Inject(method = "interactLivingEntity", at = @At("HEAD"), cancellable = true)
    private void productiveBeesJS$hookEntityFilter(
            ItemStack itemStack,
            Player player,
            LivingEntity targetIn,
            InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir
    ) {
        if (!ProductiveBeesEvents.ENTITY_FILTER.hasListeners() || targetIn.level().isClientSide() || !(targetIn instanceof Bee bee)) {
            return;
        }
        String defaultKey = BeeIngredientFactory.getIngredientKey(bee);
        if (defaultKey == null || defaultKey.isBlank()) {
            return;
        }
        ProductiveBeesRuntimeBridge.EntityFilterHookResult result =
                ProductiveBeesRuntimeBridge.fireEntityFilter(targetIn.level(), targetIn, defaultKey);
        if (result.canceled()) {
            cir.setReturnValue(InteractionResult.PASS);
            return;
        }
        if (!defaultKey.equals(result.key())) {
            CompoundTag tag = itemStack.getOrCreateTag();
            ListTag list = tag.contains(FILTER_KEY, Tag.TAG_LIST) ? tag.getList(FILTER_KEY, Tag.TAG_STRING) : new ListTag();
            boolean exists = false;
            for (Tag entry : list) {
                if (result.key().equals(entry.getAsString())) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                list.add(StringTag.valueOf(result.key()));
                tag.put(FILTER_KEY, list);
            }
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
