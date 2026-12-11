package dev.phantom.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.MouseHandler;

import dev.phantom.client.PhantomHooks;

/** Lets Camera Studio adjust zoom with the scroll wheel while the Zoom key is held. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerMixin {
	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void phantom$scroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
		if (PhantomHooks.scroll(yOffset)) {
			ci.cancel();
		}
	}
}
