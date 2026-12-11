package dev.phantom.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.client.Minecraft;

import dev.phantom.client.PhantomHooks;

/** Combat Lab click counter: observes {@code Minecraft.startAttack()Z} without changing it. */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Inject(method = "startAttack", at = @At("HEAD"))
	private void phantom$attackClick(CallbackInfoReturnable<Boolean> cir) {
		PhantomHooks.attackClick();
	}
}
