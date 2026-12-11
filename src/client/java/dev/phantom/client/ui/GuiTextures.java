package dev.phantom.client.ui;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

/**
 * GPU textures PHANTOM draws in the GUI: two generated shape masks (disc and ring, used for rounded corners
 * and circles) and dynamic images such as the minimap. Created the same way vanilla creates map item
 * textures ({@code MapTextureManager}): a {@link GpuTexture} registered in the texture manager under an
 * {@link Identifier}, filled through a {@link NativeImage}. Render thread only.
 */
final class GuiTextures {
	static final int MASK = 64;
	private static final int RING_STROKE = 2;

	private record Slot(Identifier id, GpuTexture texture, NativeImage image, int width, int height, long[] version) {
	}

	private final Map<String, Slot> slots = new HashMap<>();
	private Identifier disc;
	private Identifier ring;

	Identifier disc() {
		if (disc == null) {
			disc = mask("disc", false);
		}

		return disc;
	}

	Identifier ring() {
		if (ring == null) {
			ring = mask("ring", true);
		}

		return ring;
	}

	/** White anti-aliased disc or ring, alpha = coverage; tinted by the blit colour. */
	private Identifier mask(String name, boolean hollow) {
		Slot slot = create("mask_" + name, MASK, MASK, FilterMode.LINEAR);
		double c = MASK / 2.0;

		for (int y = 0; y < MASK; y++) {
			for (int x = 0; x < MASK; x++) {
				double d = Math.hypot(x + 0.5 - c, y + 0.5 - c);
				double alpha = clamp(c - d + 0.5);

				if (hollow) {
					alpha *= clamp(d - (c - RING_STROKE) + 0.5);
				}

				slot.image().setPixel(x, y, ((int) Math.round(alpha * 255) << 24) | 0xFFFFFF);
			}
		}

		upload(slot);
		return slot.id();
	}

	private static double clamp(double v) {
		return Math.max(0, Math.min(1, v));
	}

	/** Returns the texture for {@code key}, re-uploading the pixels when {@code version} changed. */
	Identifier image(String key, int width, int height, int[] argb, long version) {
		Slot slot = slots.get(key);

		if (slot == null || slot.width() != width || slot.height() != height) {
			if (slot != null) {
				release(key, slot);
			}

			slot = create(key, width, height, FilterMode.NEAREST);
			slots.put(key, slot);
			slot.version()[0] = version - 1;
		}

		if (slot.version()[0] != version) {
			NativeImage image = slot.image();

			for (int y = 0, i = 0; y < height; y++) {
				for (int x = 0; x < width; x++, i++) {
					image.setPixel(x, y, argb[i]);
				}
			}

			upload(slot);
			slot.version()[0] = version;
		}

		return slot.id();
	}

	private static Slot create(String key, int width, int height, FilterMode filter) {
		GpuDevice device = RenderSystem.getDevice();
		GpuTexture texture = device.createTexture("PHANTOM " + key, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING, GpuFormat.RGBA8_UNORM, width, height, 1, 1);
		GpuTextureView view = device.createTextureView(texture);
		GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(filter);
		// Identifier paths allow only [a-z0-9/._-]; slot keys carry geometry such as "arc@9,10,22,22".
		Identifier id = Identifier.fromNamespaceAndPath("phantom", "dynamic/" + key.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_"));
		Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(new TextureResources(texture, view, sampler)));
		return new Slot(id, texture, new NativeImage(width, height, false), width, height, new long[1]);
	}

	private static void upload(Slot slot) {
		slot.image().writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), slot.texture());
	}

	private void release(String key, Slot slot) {
		slots.remove(key);
		Minecraft.getInstance().getTextureManager().release(slot.id());
		slot.image().close();
	}
}
