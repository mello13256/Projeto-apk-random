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

import dev.phantom.client.ui.ClientInput;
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

	public static void register(PhantomCore core, InventorySearchModule module, dev.phantom.modules.inventory.InventorySortModule sort) {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			// The creative screen has its own search tab and its own text field; leave it alone.
			if (!(screen instanceof AbstractContainerScreen<?> container) || screen instanceof CreativeModeInventoryScreen || !module.isEnabled()) {
				return;
			}

			attach(core, module, sort, client, container);
		});
	}

	/** Tooltip text below the name, cached per stack object for the lifetime of the screen. */
	private static String details(Minecraft client, ItemStack stack, java.util.Map<ItemStack, String> cache) {
		return cache.computeIfAbsent(stack, s -> {
			try {
				List<net.minecraft.network.chat.Component> lines = s.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(client.level), client.player, net.minecraft.world.item.TooltipFlag.NORMAL);
				StringBuilder out = new StringBuilder();

				for (int i = 1; i < lines.size(); i++) {
					out.append(lines.get(i).getString()).append('\n');
				}

				return out.toString();
			} catch (RuntimeException e) {
				return "";
			}
		});
	}

	private static void attach(PhantomCore core, InventorySearchModule module, dev.phantom.modules.inventory.InventorySortModule sortModule, Minecraft client, AbstractContainerScreen<?> screen) {
		InventoryOverlay overlay = new InventoryOverlay(() -> dev.phantom.core.ui.PhantomTheme.accent(), module.initialQuery(), module);
		java.util.Map<ItemStack, String> tooltipCache = new java.util.IdentityHashMap<>();
		SortJob sortJob = new SortJob(core, client, screen, sortModule);
		overlay.sortButton(() -> sortModule.isEnabled() && sortJob.region().size() > 1, sortJob::running, sortJob::start);
		ScreenEvents.afterTick(screen).register(s -> sortJob.tick());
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
					ItemInfo info = stack.isEmpty() ? null : new ItemInfo(stack.getHoverName().getString(), BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount(),
							overlay.text().isBlank() ? "" : details(client, stack, tooltipCache));
					slots.add(new InventoryOverlay.SlotView(screen.leftPos + slot.x, screen.topPos + slot.y, info));
				}

				overlay.layout(screen.leftPos, screen.topPos, screen.imageWidth, screen.imageHeight, screen.height);
				overlay.render(canvas.bind(graphics), slots, graphics.mouseX(), graphics.mouseY(), System.nanoTime());
			} catch (RuntimeException e) {
				core.logger().error("Inventory search overlay failed; module disabled", e);
				core.modules().disable(InventorySearchModule.ID);
			}
		});

		// Minecraft 26.4 only delivers typed characters while text input is on (see UiScreen.syncTextInput).
		boolean[] textInput = {false};
		Runnable syncTextInput = () -> {
			boolean want = module.isEnabled() && overlay.focused();

			if (want != textInput[0]) {
				textInput[0] = want;
				client.textInputManager().onTextInputFocusChange(overlay, want);
			}
		};
		ScreenEvents.afterTick(screen).register(s -> syncTextInput.run());

		ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
			boolean consumed = module.isEnabled() && overlay.mouseClicked(event.x(), event.y(), ClientInput.coreButton(event.buttonInfo()));
			syncTextInput.run();
			return !consumed;
		});

		ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
			if (!module.isEnabled()) {
				return true;
			}

			if (!overlay.focused() && event.key() == InputConstants.KEY_F && event.hasControlDown()) {
				overlay.focus();
				syncTextInput.run();
				return false;
			}

			boolean consumed = overlay.keyPressed(UiScreen.map(event));
			syncTextInput.run();
			return !consumed;
		});

		ScreenKeyboardEvents.allowCharType(screen).register((s, event) -> !module.isEnabled() || !overlay.charTyped(event.codepointAsString()));

		ScreenEvents.remove(screen).register(s -> {
			module.rememberQuery(overlay.text());

			if (textInput[0]) {
				textInput[0] = false;
				client.textInputManager().onTextInputFocusChange(overlay, false);
			}
		});
	}

	static boolean isContainer(Screen screen) {
		return screen instanceof AbstractContainerScreen<?>;
	}

	/**
	 * Sorts one region of the open menu with ordinary pick-up clicks, a few swaps per tick, re-planning from the
	 * live slots every time. The region is the container's own slots, or the player's main inventory (not the
	 * hotbar) when only the player inventory is open.
	 */
	private static final class SortJob {
		private static final int MAX_SWAPS = 400;

		private final PhantomCore core;
		private final Minecraft client;
		private final AbstractContainerScreen<?> screen;
		private final dev.phantom.modules.inventory.InventorySortModule module;
		private boolean running;
		private int swaps;

		SortJob(PhantomCore core, Minecraft client, AbstractContainerScreen<?> screen, dev.phantom.modules.inventory.InventorySortModule module) {
			this.core = core;
			this.client = client;
			this.screen = screen;
			this.module = module;
		}

		boolean running() {
			return running;
		}

		List<Integer> region() {
			List<Integer> own = new ArrayList<>();
			List<Integer> playerMain = new ArrayList<>();
			var slots = screen.getMenu().slots;

			for (int i = 0; i < slots.size(); i++) {
				Slot slot = slots.get(i);

				if (client.player != null && slot.container == client.player.getInventory()) {
					if (slot.getContainerSlot() >= 9 && slot.getContainerSlot() < 36) {
						playerMain.add(i);
					}
				} else if (slot.container != null) {
					own.add(i);
				}
			}

			// Only plain storage: furnaces, anvils, crafting grids and the like are left alone.
			boolean storage = own.size() >= 9 && own.size() % 9 == 0;
			return storage ? own : own.isEmpty() ? playerMain : List.of();
		}

		void start() {
			if (client.player == null || !screen.getMenu().getCarried().isEmpty()) {
				core.notifications().warn("Inventory Sort", "Put down the item on your cursor first.");
				return;
			}

			running = true;
			swaps = 0;
		}

		void tick() {
			if (!running) {
				return;
			}

			if (!module.isEnabled() || client.player == null || client.gameMode == null || client.gui.screen() != screen || !screen.getMenu().getCarried().isEmpty()) {
				running = false;
				return;
			}

			List<Integer> region = region();
			var slots = screen.getMenu().slots;

			for (int n = 0; n < module.swapsPerTick.get().intValue(); n++) {
				List<dev.phantom.core.inventory.SortPlanner.Content> contents = new ArrayList<>();

				for (int index : region) {
					ItemStack stack = slots.get(index).getItem();
					contents.add(new dev.phantom.core.inventory.SortPlanner.Content(stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(), stack.getCount()));
				}

				dev.phantom.core.inventory.SortPlanner.Swap swap = dev.phantom.core.inventory.SortPlanner.next(contents);

				if (swap == null || ++swaps > MAX_SWAPS) {
					running = false;
					return;
				}

				int containerId = screen.getMenu().containerId;
				int from = region.get(swap.from());
				int to = region.get(swap.to());
				client.gameMode.handleContainerInput(containerId, from, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, client.player);
				client.gameMode.handleContainerInput(containerId, to, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, client.player);

				if (!screen.getMenu().getCarried().isEmpty()) {
					client.gameMode.handleContainerInput(containerId, from, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, client.player);
				}
			}
		}
	}
}
