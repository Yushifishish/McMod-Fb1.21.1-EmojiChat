package com.yushifishish.emojichat.mixin;

import com.yushifishish.emojichat.client.EmojiSuggestionRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void emojiChat$hudRenderStart(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        EmojiSuggestionRenderer.onHudRenderStart();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void emojiChat$drawSuggestions(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        EmojiSuggestionRenderer.drawFromHud(guiGraphics);
    }
}
