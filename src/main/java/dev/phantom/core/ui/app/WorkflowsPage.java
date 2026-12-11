package dev.phantom.core.ui.app;

import java.util.ArrayList;
import java.util.List;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.automation.AutomationEngine;
import dev.phantom.core.automation.Workflow;
import dev.phantom.core.automation.Workflow.Step;
import dev.phantom.core.automation.Workflow.Trigger;
import dev.phantom.core.ui.Colors;
import dev.phantom.core.ui.PhantomTheme;
import dev.phantom.core.ui.kit.Button;
import dev.phantom.core.ui.kit.Canvas;
import dev.phantom.core.ui.kit.Container;
import dev.phantom.core.ui.kit.ScrollPane;
import dev.phantom.core.ui.kit.TextField;
import dev.phantom.core.ui.kit.Toggle;
import dev.phantom.core.ui.kit.UiContext;

/**
 * Automation Studio: workflow list plus a node editor. A workflow is drawn as a chain of nodes
 * (event → conditions → actions) connected top to bottom; each node edits its type and arguments.
 */
final class WorkflowsPage extends Container {
	private static final String[] CONDITIONS = names(Workflow.ConditionType.values());
	private static final String[] ACTIONS = names(Workflow.ActionType.values());

	private final PhantomCore core;
	private final PhantomApp app;
	private Draft draft;

	/** Mutable copy being edited; saved through the engine's validation. */
	private static final class Draft {
		String id;
		String name;
		boolean enabled;
		Trigger trigger;
		final List<String[]> conditions = new ArrayList<>();
		final List<String[]> actions = new ArrayList<>();

		Draft(Workflow w) {
			id = w.id();
			name = w.name();
			enabled = w.enabled();
			trigger = w.trigger();
			w.conditions().forEach(s -> conditions.add(new String[] {s.type(), s.arg(), s.arg2()}));
			w.actions().forEach(s -> actions.add(new String[] {s.type(), s.arg(), s.arg2()}));
		}

		Workflow build() {
			return new Workflow(id, name, enabled, trigger, steps(conditions), steps(actions));
		}

		private static List<Step> steps(List<String[]> rows) {
			return rows.stream().map(r -> new Step(r[0], r[1], r[2])).toList();
		}
	}

	WorkflowsPage(PhantomCore core, PhantomApp app) {
		this.core = core;
		this.app = app;
	}

	private static String[] names(Enum<?>[] values) {
		String[] out = new String[values.length];

		for (int i = 0; i < values.length; i++) {
			out[i] = values[i].name();
		}

		return out;
	}

	private static String next(String[] options, String current) {
		for (int i = 0; i < options.length; i++) {
			if (options[i].equals(current)) {
				return options[(i + 1) % options.length];
			}
		}

		return options[0];
	}

	/** Opens a workflow in the editor (used by the in-game test). */
	void select(Workflow workflow) {
		draft = new Draft(workflow);
	}

	void build(int px, int py, int pw, int ph) {
		bounds(px, py, pw, ph);
		clear();
		AutomationEngine engine = core.automation();
		int listW = Math.min(150, pw / 3);

		add(new ProfilesPage.Heading("Workflows")).bounds(px, py, listW, 12);
		ScrollPane list = add(new ScrollPane()).bounds(px, py + 16, listW, ph - 96);
		int rowY = 0;

		for (Workflow w : engine.workflows()) {
			list.place(new Button(w.name(), () -> {
				draft = new Draft(w);
				app.invalidate();
			}).style(Button.Style.GHOST).selectedWhen(() -> draft != null && draft.id.equals(w.id())), 0, rowY, listW - 32, 14);
			list.place(new Toggle(() -> engine.find(w.id()).map(Workflow::enabled).orElse(false), () -> {
				engine.save(w.withEnabled(!w.enabled()));
				app.invalidate();
			}), listW - 28, rowY + 2, Toggle.WIDTH, Toggle.HEIGHT);
			rowY += 16;
		}

		add(new Button("+ New workflow", () -> {
			draft = new Draft(new Workflow(AutomationEngine.newId(), "New workflow", true, Trigger.WORLD_JOIN, List.of(),
					List.of(new Step("NOTIFY", "Hello", "Workflow ran"))));
			app.invalidate();
		}).style(Button.Style.PRIMARY)).bounds(px, py + ph - 76, listW, 14);
		add(new Button("+ Example from spec", () -> {
			engine.save(AutomationEngine.creativeBuildingTemplate());
			app.invalidate();
		})).bounds(px, py + ph - 60, listW, 14);
		add(new InfoCard("Execution log", this::drawLog)).bounds(px, py + ph - 42, pw, 42);

		int ex = px + listW + 8;
		int ew = pw - listW - 8;

		if (draft == null) {
			add(new Label("Select or create a workflow. Workflows run fixed actions (modules, profiles, notifications, palette commands, variables); "
					+ "module actions still respect server authorization.", PhantomTheme.textMuted(), ew)).bounds(ex, py + 4, ew, 40);
			return;
		}

		buildEditor(ex, py, ew, ph - 48);
	}

	private void buildEditor(int ex, int py, int ew, int eh) {
		AutomationEngine engine = core.automation();
		TextField name = new TextField("Workflow name", 40);
		name.setText(draft.name);
		name.onChange(text -> draft.name = text);
		add(name).bounds(ex, py, ew - 140, 14);
		add(new Button("Save", () -> {
			List<String> problems = engine.save(draft.build());

			if (problems.isEmpty()) {
				core.notifications().info("Workflow saved", draft.name);
			} else {
				core.notifications().warn("Workflow not saved", String.join(" ", problems));
			}

			app.invalidate();
		}).style(Button.Style.PRIMARY)).bounds(ex + ew - 136, py, 40, 14);
		add(new Button("Run", () -> engine.find(draft.id).ifPresentOrElse(w -> engine.run(w, "manual"),
				() -> core.notifications().warn("Workflow", "Save it first")))).bounds(ex + ew - 92, py, 34, 14);
		add(new Button("Delete", () -> {
			engine.remove(draft.id);
			draft = null;
			app.invalidate();
		}).style(Button.Style.DANGER)).bounds(ex + ew - 54, py, 54, 14);

		ScrollPane graph = add(new ScrollPane()).bounds(ex, py + 20, ew, eh - 20);
		int y = 0;
		int nodeW = ew - 10;
		graph.place(new Node("EVENT", PhantomTheme.info()), 0, y, nodeW, 22);
		graph.place(new Button(() -> draft.trigger.label(), () -> {
			Trigger[] all = Trigger.values();
			draft.trigger = all[(draft.trigger.ordinal() + 1) % all.length];
			app.invalidate();
		}), 60, y + 4, nodeW - 66, 14);
		y += 28;

		y = section(graph, y, nodeW, "IF", PhantomTheme.warning(), draft.conditions, CONDITIONS, "+ Condition", "GAME_MODE_IS");
		section(graph, y, nodeW, "DO", PhantomTheme.success(), draft.actions, ACTIONS, "+ Action", "NOTIFY");
	}

	private int section(ScrollPane graph, int y, int nodeW, String label, int color, List<String[]> rows, String[] types, String addLabel, String defaultType) {
		for (int i = 0; i < rows.size(); i++) {
			String[] row = rows.get(i);
			int index = i;
			graph.place(new Node(label, color), 0, y, nodeW, 22);
			graph.place(new Button(() -> row[0], () -> {
				row[0] = next(types, row[0]);
				app.invalidate();
			}).tooltip("Click to change the type"), 30, y + 4, 110, 14);
			TextField arg = new TextField("argument", 64);
			arg.setText(row[1]);
			arg.onChange(t -> row[1] = t);
			TextField arg2 = new TextField("value", 64);
			arg2.setText(row[2]);
			arg2.onChange(t -> row[2] = t);
			int fieldW = (nodeW - 170) / 2;
			graph.place(arg, 144, y + 4, fieldW, 14);
			graph.place(arg2, 148 + fieldW, y + 4, fieldW, 14);
			graph.place(new Button("✕", () -> {
				rows.remove(index);
				app.invalidate();
			}).style(Button.Style.DANGER), nodeW - 18, y + 4, 14, 14);
			y += 28;
		}

		graph.place(new Button(addLabel, () -> {
			rows.add(new String[] {defaultType, "", ""});
			app.invalidate();
		}).style(Button.Style.GHOST), 0, y, 80, 14);
		return y + 20;
	}

	private void drawLog(Canvas c, UiContext ui, int x, int y, int w, int h) {
		List<AutomationEngine.LogEntry> log = core.automation().log();

		if (log.isEmpty()) {
			c.text("No workflow has run yet.", x, y, PhantomTheme.textMuted(), false);
			return;
		}

		for (int i = 0; i < Math.min(2, log.size()); i++) {
			AutomationEngine.LogEntry e = log.get(i);
			c.text(c.ellipsize(e.workflow() + " — " + e.message(), w), x, y + i * (c.lineHeight() + 1), e.ok() ? PhantomTheme.text() : PhantomTheme.warning(), false);
		}
	}

	/** A node box with its label and a connector to the next node. */
	private static final class Node extends dev.phantom.core.ui.kit.Widget {
		private final String label;
		private final int color;

		Node(String label, int color) {
			this.label = label;
			this.color = color;
		}

		@Override
		protected void draw(Canvas canvas, UiContext ui) {
			canvas.fill(x + 12, y + height, x + 13, y + height + 6, PhantomTheme.divider());
			canvas.roundPanel(x, y, width, height, PhantomTheme.surface());
			canvas.fill(x, y, x + 2, y + height, color);
			canvas.roundPanel(x + 5, y + 6, canvas.textWidth(label) + 6, 11, Colors.withAlpha(color, 0.25f));
			canvas.text(label, x + 8, y + 8, color, false);
		}
	}
}
