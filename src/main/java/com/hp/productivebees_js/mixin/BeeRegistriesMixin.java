package com.hp.productivebees_js.mixin;

import com.hp.productivebees_js.core.BeeDefinitionRegistry;
import cy.jdkdigital.productivebees.setup.BeeData;
import cy.jdkdigital.productivebees.setup.BeeRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

// 拦截 26.1.2 BeeRegistries：支持增量修改任意子目录本体蜜蜂的 BeeData，并在运行时完整屏蔽被禁用的蜜蜂。
@Mixin(BeeRegistries.class)
public abstract class BeeRegistriesMixin {
    @Shadow
    private static Set<Identifier> hiddenIds;

    @Inject(method = "evaluateRuntimeGates", at = @At("TAIL"))
    private static void productiveBeesJS$hideDisabledBees(RegistryAccess access, CallbackInfo ci) {
        if (access == null) {
            return;
        }
        Optional<Registry<BeeData>> lookup = access.lookup(BeeRegistries.BEE_DATA);
        if (lookup.isEmpty()) {
            return;
        }
        Set<Identifier> updated = new HashSet<>(hiddenIds);
        lookup.get().listElements().forEach(holder -> {
            Identifier rawId = holder.key().identifier();
            if (BeeDefinitionRegistry.isDisabled(rawId)) {
                updated.add(rawId);
                updated.add(BeeDefinitionRegistry.toSimpleId(rawId));
            }
        });
        hiddenIds = Set.copyOf(updated);
    }

    @Inject(method = "get", at = @At("RETURN"), cancellable = true)
    private static void productiveBeesJS$patchGet(RegistryAccess access, Identifier id, CallbackInfoReturnable<BeeData> cir) {
        BeeData original = cir.getReturnValue();
        if (id == null) {
            return;
        }
        if (BeeDefinitionRegistry.isDisabled(id)) {
            cir.setReturnValue(null);
            return;
        }
        if (original != null) {
            BeeData patched = BeeDefinitionRegistry.applyPatchIfPresent(id, original);
            if (patched != original) {
                cir.setReturnValue(patched);
            }
        }
    }

    @Inject(method = "lookup", at = @At("RETURN"), cancellable = true)
    private static void productiveBeesJS$patchLookup(Identifier id, CallbackInfoReturnable<BeeData> cir) {
        BeeData original = cir.getReturnValue();
        if (id == null) {
            return;
        }
        if (BeeDefinitionRegistry.isDisabled(id)) {
            cir.setReturnValue(null);
            return;
        }
        if (original != null) {
            BeeData patched = BeeDefinitionRegistry.applyPatchIfPresent(id, original);
            if (patched != original) {
                cir.setReturnValue(patched);
            }
        }
    }
}
