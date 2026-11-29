package io.github.unlocked.mixin;

import io.github.unlocked.UnlockedHooks;
import io.github.unlocked.compat.CanvasImpl;
import io.github.unlocked.popup.PopupRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft 26.x: ToastManager.extractRenderState(GuiGraphicsExtractor). */
@Mixin(ToastManager.class)
public abstract class ToastHostMixin {
	@Inject(method = "addToast", at = @At("HEAD"), cancellable = true)
	private void unlocked$replaceAdvancementToast(Toast toast, CallbackInfo ci) {
		if (UnlockedHooks.onToast(toast)) {
			ci.cancel();
		}
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void unlocked$drawPopups(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		PopupRenderer.render(new CanvasImpl(graphics));
	}
}
