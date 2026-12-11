package dev.phantom.client.graphics;

import com.mojang.blaze3d.systems.RenderSystem;

import net.minecraft.client.Minecraft;
import net.minecraft.client.PreferredGraphicsApi;

import dev.phantom.core.graphics.GraphicsBackend;

/**
 * Reads and writes Minecraft's own {@code preferredGraphicsBackend} option ({@code options.txt}). The game
 * picks the backend once at startup ({@code PreferredGraphicsApi.getBackendsToTry}: Vulkan then OpenGL by
 * default), so changes apply after a restart. A {@code forcedGraphicsApi} launch argument still wins.
 */
public final class VanillaGraphicsBackend implements GraphicsBackend {
	private Choice startup;

	private static Choice toChoice(PreferredGraphicsApi api) {
		return switch (api) {
			case VULKAN -> Choice.VULKAN;
			case OPENGL -> Choice.OPENGL;
			default -> Choice.DEFAULT;
		};
	}

	private static PreferredGraphicsApi toApi(Choice choice) {
		return switch (choice) {
			case VULKAN -> PreferredGraphicsApi.VULKAN;
			case OPENGL -> PreferredGraphicsApi.OPENGL;
			case DEFAULT -> PreferredGraphicsApi.DEFAULT;
		};
	}

	@Override
	public String active() {
		try {
			// Backend name ("Vulkan" / "OpenGL") and the GPU it runs on.
			var info = RenderSystem.getDevice().getDeviceInfo();
			return info.backendName() + " · " + info.name();
		} catch (RuntimeException e) {
			return "unknown";
		}
	}

	@Override
	public Choice preferred() {
		Choice now = toChoice(Minecraft.getInstance().options.preferredGraphicsBackend().get());

		if (startup == null) {
			startup = now;
		}

		return now;
	}

	@Override
	public Choice atStartup() {
		if (startup == null) {
			preferred();
		}

		return startup;
	}

	@Override
	public void setPreferred(Choice choice) {
		atStartup();
		Minecraft mc = Minecraft.getInstance();
		mc.options.preferredGraphicsBackend().set(toApi(choice));
		mc.options.save();
	}
}
