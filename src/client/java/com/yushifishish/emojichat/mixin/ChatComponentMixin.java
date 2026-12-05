package com.yushifishish.emojichat.mixin;

import com.yushifishish.emojichat.client.EmojiHitAreas;
import com.yushifishish.emojichat.client.EmojiMarkers;
import com.yushifishish.emojichat.client.EmojiSeen;
import com.yushifishish.emojichat.client.EmojiSuggestion;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public class ChatComponentMixin {
    @ModifyVariable(
            method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0)
    private Component emojiChat$transform(Component message) {
        String flat = message.getString();
        if (flat.indexOf('[') < 0) {
            return message;
        }
        EmojiSeen.record(flat);
        return EmojiMarkers.transform(message);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void emojiChat$hideWhenSuggesting(GuiGraphics guiGraphics, int tickCount, int mouseX, int mouseY,
                                              boolean focused, CallbackInfo ci) {
        EmojiHitAreas.begin();
        if (EmojiSuggestion.open && net.minecraft.client.Minecraft.getInstance().screen
                instanceof net.minecraft.client.gui.screens.ChatScreen) {
            EmojiHitAreas.end();
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void emojiChat$endHits(GuiGraphics guiGraphics, int tickCount, int mouseX, int mouseY,
                                   boolean focused, CallbackInfo ci) {
        EmojiHitAreas.end();
    }
}
