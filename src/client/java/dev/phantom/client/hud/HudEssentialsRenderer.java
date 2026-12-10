package dev.phantom.client.hud;

import java.util.Locale;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;

import dev.phantom.core.config.GlobalSettings;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.util.Direction8;
import dev.phantom.modules.hud.HudEssentialsModule;
import dev.phantom.modules.hud.HudEssentialsModule.Corner;

/**
 * Draws the HUD Essentials panel through Fabric's HUD element API.
 *
 * <p>Line strings and their pixel widths are cached and rebuilt only when the displayed value
 * changes (FPS text changes once per second, coordinates when the block position changes).</p>
 *
 * <p>FPS is measured from the frequency of this element's own extraction (one call per rendered
 * frame while the HUD is visible) instead of relying on an internal game counter.</p>
 */
public final class HudEssentialsRenderer implements HudElement {
	private static final int MARGIN = 4;
	private static final int PADDING = 4;
	private static final int LABEL_GAP = 6;
	private static final int MAX_LINES = 3;

	private final HudEssentialsModule module;
	private final GlobalSettings global;
	private final CachedLine fpsLine = new CachedLine("FPS");
	private final CachedLine posLine = new CachedLine("XYZ");
	private final CachedLine dirLine = new CachedLine("DIR");
	private final CachedLine[] visible = new CachedLine[MAX_LINES];

	public HudEssentialsRenderer(HudEssentialsModule module, GlobalSettings global) {
		this.module = module;
		this.global = global;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		if (!module.isEnabled()) {
			return;
		}

		module.frames().frame(System.nanoTime());
		Minecraft client = Minecraft.getInstance();
		Font font = client.font;
		var player = client.player;
		int count = 0;

		if (module.showFps.get()) {
			int fps = module.frames().fps();
			double frameMillis = module.frames().averageFrameMillis();
			fpsLine.update(font, fps, () -> fps == 0 ? "..." : String.format(Locale.ROOT, "%d  (%.1f ms)", fps, frameMillis));
			visible[count++] = fpsLine;
		}

		if (player != null && module.showCoordinates.get()) {
			var pos = player.blockPosition();
			long key = (((long) pos.getX() & 0x3FFFFFF) << 38) | (((long) pos.getZ() & 0x3FFFFFF) << 12) | (pos.getY() & 0xFFF);
			posLine.update(font, key, () -> pos.getX() + "  " + pos.getY() + "  " + pos.getZ());
			visible[count++] = posLine;
		}

		if (player != null && module.showDirection.get()) {
			Direction8 direction = Direction8.fromYaw(player.getYRot());
			dirLine.update(font, direction.ordinal(), () -> direction.shortName() + "  (" + direction.axes() + ")");
			visible[count++] = dirLine;
		}

		if (count == 0) {
			return;
		}

		draw(graphics, font, count);
	}

	private void draw(GuiGraphicsExtractor graphics, Font font, int count) {
		int labelWidth = 0;
		int valueWidth = 0;

		for (int i = 0; i < count; i++) {
			labelWidth = Math.max(labelWidth, visible[i].labelWidth);
			valueWidth = Math.max(valueWidth, visible[i].valueWidth);
		}

		int lineHeight = font.lineHeight + 2;
		int width = PADDING * 2 + 2 + labelWidth + LABEL_GAP + valueWidth;
		int height = PADDING * 2 + count * lineHeight - 2;
		Corner corner = module.corner.get();
		int x = corner.right() ? graphics.guiWidth() - width - MARGIN : MARGIN;
		int y = corner.bottom() ? graphics.guiHeight() - height - MARGIN : MARGIN;

		float opacity = (float) (module.backgroundOpacity.get() / 100.0);
		int accent = global.accentColor.get();

		if (opacity > 0f) {
			graphics.fill(x, y, x + width, y + height, Colors.withAlpha(PhantomTheme.SURFACE, opacity));
		}

		graphics.fill(x, y, x + 2, y + height, accent);

		int textX = x + 2 + PADDING;
		int textY = y + PADDING;

		for (int i = 0; i < count; i++) {
			CachedLine line = visible[i];
			graphics.text(font, line.label, textX, textY, PhantomTheme.TEXT_MUTED);
			graphics.text(font, line.value, textX + labelWidth + LABEL_GAP, textY, PhantomTheme.TEXT);
			textY += lineHeight;
		}
	}

	/** A label/value pair whose string and measured width are rebuilt only when its key changes. */
	private static final class CachedLine {
		final String label;
		int labelWidth = -1;
		String value = "";
		int valueWidth;
		private long key = Long.MIN_VALUE;

		CachedLine(String label) {
			this.label = label;
		}

		void update(Font font, long newKey, Supplier<String> text) {
			if (labelWidth < 0) {
				labelWidth = font.width(Component.literal(label));
			}

			if (newKey != key) {
				key = newKey;
				value = text.get();
				valueWidth = font.width(Component.literal(value));
			}
		}
	}
}
