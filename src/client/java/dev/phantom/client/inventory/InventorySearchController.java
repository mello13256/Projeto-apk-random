package dev.phantom.client.inventory;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;

import dev.phantom.client.ui.GuiCanvas;
import dev.phantom.client.ui.UiScreen;
import dev.phantom.core.PhantomCore;
import dev.phantom.core.inventory.InventoryOverlay;
import dev.phantom.core.inventory.ItemInfo;
import dev.phantom.modules.inventory.InventorySearchModule;

/** Attaches the inventory search overlay to container screens through Fabric's screen events. */
public final class InventorySearchController {
	private InventorySearchController() {
	}

	public static void register(PhantomCore core, InventorySearchModule module) {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			// The creative screen has its own search tab and its own text field; leave it alone.
			if (!(screen instanceof AbstractContainerScreen<?> container) || screen instanceof CreativeModeInventoryScreen || !module.isEnabled()) {
				return;
			}

			attach(core, module, client, container);
		});
	}

	private static void attach(PhantomCore core, InventorySearchModule module, Minecraft client, AbstractContainerScreen<?> screen) {
		InventoryOverlay overlay = new InventoryOverlay(() -> dev.phantom.core.ui.PhantomTheme.accent(), module.initialQuery(), module);
		GuiCanvas canvas = new GuiCanvas(client.font);
		List<InventoryOverlay.SlotView> slots = new ArrayList<>();

		if (module.autoFocus.get()) {
			overlay.focus();
		}

		ScreenEvents.afterForeground(screen).register((s, graphics) -> {
			if (!module.isEnabled()) {
				return;
			}

			try {
				slots.clear();

				for (Slot slot : screen.getMenu().slots) {
					if (!slot.isActive()) {
						continue;
					}

					ItemStack stack = slot.getItem();
					ItemInfo info = stack.isEmpty() ? null : new ItemInfo(stack.getHoverName().getString(), BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount());
					slots.add(new InventoryOverlay.SlotView(screen.leftPos + slot.x, screen.topPos + slot.y, info));
				}

				overlay.layout(screen.leftPos, screen.topPos, screen.imageWidth, screen.imageHeight, screen.height);
				overlay.render(canvas.bind(graphics), slots, graphics.mouseX(), graphics.mouseY(), System.nanoTime());
			} catch (RuntimeException e) {
				core.logger().warn("Inventory search overlay failed; disabling it for this screen", e);
				core.modules().disable(InventorySearchModule.ID);
			}
		});

		ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> !module.isEnabled() || !overlay.mouseClicked(event.x(), event.y(), event.button()));

		ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
			if (!module.isEnabled()) {
				return true;
			}

			if (!overlay.focused() && event.key() == InputConstants.KEY_F && event.hasControlDown()) {
				overlay.focus();
				return false;
			}

			return !overlay.keyPressed(UiScreen.map(event));
		});

		ScreenKeyboardEvents.allowCharType(screen).register((s, event) -> !module.isEnabled() || !overlay.charTyped(event.codepointAsString()));

		ScreenEvents.remove(screen).register(s -> module.rememberQuery(overlay.text()));
	}

	static boolean isContainer(Screen screen) {
		return screen instanceof AbstractContainerScreen<?>;
	}
}
