package com.hp.productivebees_js.mixin;

import cy.jdkdigital.productivebees.util.BeeEffect;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

// 修复 Productive Bees 1.21.1 本体 BeeEffect.deserializeNBT 使用 Holder.direct 导致玩家 hasEffect 失效与网络同步 [unregistered] 的缺陷。
@Mixin(BeeEffect.class)
public abstract class BeeEffectMixin {
    @Shadow
    private Map<Holder<MobEffect>, Integer> effects;

    @Inject(method = "deserializeNBT(Lnet/minecraft/core/HolderLookup$Provider;Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void productiveBeesJS$normalizeEffectHolders(HolderLookup.Provider provider, CompoundTag tag, CallbackInfo ci) {
        if (this.effects == null || this.effects.isEmpty()) {
            return;
        }
        Map<Holder<MobEffect>, Integer> normalized = new HashMap<>(this.effects.size());
        for (Map.Entry<Holder<MobEffect>, Integer> entry : this.effects.entrySet()) {
            Holder<MobEffect> holder = entry.getKey();
            if (holder == null || holder.value() == null) {
                continue;
            }
            Holder<MobEffect> resolved = holder.kind() == Holder.Kind.REFERENCE
                    ? holder
                    : BuiltInRegistries.MOB_EFFECT.wrapAsHolder(holder.value());
            normalized.put(resolved, entry.getValue());
        }
        this.effects = normalized;
    }
}
