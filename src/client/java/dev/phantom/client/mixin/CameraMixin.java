package dev.phantom.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Camera;

import dev.phantom.client.PhantomHooks;

/** Camera Studio zoom: divides the field of view the camera computes each frame ({@code Camera.calculateFov(F)F}). */
@Mixin(Camera.class)
abstract class CameraMixin {
	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void phantom$zoom(float partialTick, CallbackInfoReturnable<Float> cir) {
		double zoom = PhantomHooks.zoom();

		if (zoom > 1.0001) {
			cir.setReturnValue((float) (cir.getReturnValue() / zoom));
		}
	}
}
