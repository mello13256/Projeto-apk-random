package dev.phantom.modules.entities;

import java.util.List;
import java.util.Locale;

import dev.phantom.core.entity.EntityObservations;
import dev.phantom.core.entity.ObservedEntity;
import dev.phantom.core.entity.ObservedEntity.Category;
import dev.phantom.core.hud.GameSnapshot;
import dev.phantom.core.hud.HudAnchor;
import dev.phantom.core.hud.HudManager;
import dev.phantom.core.hud.HudWidget;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Canvas;

/**
 * Lists nearby entities the player can see, with category, distance and health. By default only
 * entities in line of sight are listed; entities behind walls require the separately authorized
 * Advantage module "Entity Awareness".
 */
public final class EntityObserverModule extends Module {
	public static final String ID = "entities.observer";

	public final NumberSetting range = addSetting(new NumberSetting("range", "Range (blocks)", "Maximum distance of listed entities.", 32, 4, 128, 4));
	public final NumberSetting maxShown = addSetting(new NumberSetting("max_shown", "Entities shown", "How many of the nearest entities are listed.", 6, 1, 15, 1));
	public final BooleanSetting players = addSetting(new BooleanSetting("players", "Players", "Include other players.", true));
	public final BooleanSetting hostile = addSetting(new BooleanSetting("hostile", "Hostile mobs", "Include monsters.", true));
	public final BooleanSetting passive = addSetting(new BooleanSetting("passive", "Passive mobs", "Include animals and other creatures.", true));
	public final BooleanSetting water = addSetting(new BooleanSetting("water", "Water creatures", "Include fish, squid and other water mobs.", false));
	public final BooleanSetting other = addSetting(new BooleanSetting("other", "Other entities", "Items, projectiles, vehicles, ambient mobs.", false));
	private final HudAnchor anchor = hudAnchor("list", 0.995, 0.6);

	public EntityObserverModule() {
		super(ModuleDescriptor.builder(ID, "Entity Observer", ModuleCategory.ENTITIES)
				.description("Nearby visible entities with category, distance and health, plus counts per category.")
				.build());
	}

	public boolean includes(Category category) {
		return switch (category) {
			case PLAYER -> players.get();
			case HOSTILE -> hostile.get();
			case PASSIVE -> passive.get();
			case WATER -> water.get();
			case AMBIENT, OTHER -> other.get();
		};
	}

	@Override
	protected void onInitialize() {
		EntityObservations observations = context().services().require(EntityObservations.class);
		context().services().require(HudManager.class).register(new ListWidget(this, anchor, observations));
	}

	private static final class ListWidget extends HudWidget {
		private static final int W = 150;
		private final EntityObserverModule m;
		private final EntityObservations observations;
		private List<ObservedEntity> shown = List.of();

		ListWidget(EntityObserverModule module, HudAnchor anchor, EntityObservations observations) {
			super("entities.observer.list", "Entity Observer", module, anchor);
			this.m = module;
			this.observations = observations;
		}

		@Override
		public boolean isVisible(GameSnapshot game) {
			return super.isVisible(game) && game.inWorld;
		}

		@Override
		public int[] measure(Canvas canvas, GameSnapshot game) {
			shown = observations.entities().stream().limit(m.maxShown.get().longValue()).toList();
			int rows = Math.max(1, shown.size());
			return new int[] {W, 6 + (rows + 1) * (canvas.lineHeight() + 2)};
		}

		@Override
		public void render(Canvas canvas, GameSnapshot game, int x, int y, int width, int height) {
			canvas.roundPanel(x, y, width, height, Colors.withAlpha(PhantomTheme.surface(), 0.72f));
			int lh = canvas.lineHeight() + 2;
			int cx = x + 5;

			for (Category c : Category.values()) {
				int n = observations.count(c);

				if (n > 0) {
					String s = Integer.toString(n);
					canvas.fill(cx, y + 6, cx + 3, y + 9, PhantomTheme.categoryColor(c.name()));
					canvas.text(s, cx + 5, y + 4, PhantomTheme.textMuted(), false);
					cx += 10 + canvas.textWidth(s);
				}
			}

			if (shown.isEmpty()) {
				canvas.text("Nothing in sight", x + 5, y + 4 + lh, PhantomTheme.textMuted(), false);
				return;
			}

			for (int i = 0; i < shown.size(); i++) {
				ObservedEntity e = shown.get(i);
				int ty = y + 4 + (i + 1) * lh;
				canvas.fill(x + 5, ty + 2, x + 8, ty + 5, PhantomTheme.categoryColor(e.category().name()));
				String dist = String.format(Locale.ROOT, "%.0fm", e.distance());
				canvas.text(canvas.ellipsize(e.name(), W - 70), x + 11, ty, e.lineOfSight() ? PhantomTheme.text() : PhantomTheme.textMuted(), false);
				canvas.text(dist, x + W - 30 - canvas.textWidth(dist), ty, PhantomTheme.textMuted(), false);

				if (e.maxHealth() > 0) {
					float ratio = Math.max(0, Math.min(1, e.health() / e.maxHealth()));
					canvas.fill(x + W - 26, ty + 3, x + W - 5, ty + 5, 0xFF2A2F45);
					canvas.fill(x + W - 26, ty + 3, x + W - 26 + Math.round(21 * ratio), ty + 5, ratio > 0.5f ? PhantomTheme.success() : PhantomTheme.warning());
				}
			}
		}
	}
}
