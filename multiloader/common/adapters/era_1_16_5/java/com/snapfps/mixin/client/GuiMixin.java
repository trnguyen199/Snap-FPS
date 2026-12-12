package com.snapfps.mixin.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.snapfps.client.gui.SnapFpsHud;
import net.minecraft.client.gui.IngameGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IngameGui.class)
public abstract class GuiMixin {

    @Inject(method = "render", at = @At("TAIL"))
    private void snapfps$renderFpsHud(MatrixStack matrices, float partialTick, CallbackInfo ci) {
        SnapFpsHud.render(matrices);
    }
}
