package com.yushifishish.emojichat.mixin;

import com.yushifishish.emojichat.client.EmojiRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiGraphics.class)
public class GuiGraphicsMixin {
    @Inject(
            method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I",
            at = @At("HEAD"),
            cancellable = true)
    private void emojiChat$drawString(Font font, FormattedCharSequence sequence, int x, int y, int color,
                                      boolean shadow, CallbackInfoReturnable<Integer> cir) {
        if (!EmojiRenderer.hasMarker(sequence)) {
            return;
        }
        cir.setReturnValue(EmojiRenderer.draw((GuiGraphics) (Object) this, font, sequence, x, y, color, shadow));
    }
}
