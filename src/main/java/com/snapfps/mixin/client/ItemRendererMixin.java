package com.snapfps.mixin.client;

import com.snapfps.bridge.ClientRenderState;
import com.snapfps.core.SnapFpsStats;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * SnapFPS v2.1: Skips enchantment glint passes on distant held items when
 * ClientRenderState.isSkipDistantGlint() is active.
 */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {

    @Redirect(
            method = "renderItem(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/json/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IILnet/minecraft/client/render/model/BakedModel;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/item/ItemStack;hasGlint()Z"))
    private boolean snapfps$skipDistantHeldItemGlint(ItemStack stack) {
        if (ClientRenderState.isSkipDistantGlint() && stack.hasGlint()) {
            SnapFpsStats.get().culledDistantGlints.incrementAndGet();
            return false;
        }
        return stack.hasGlint();
    }
}
