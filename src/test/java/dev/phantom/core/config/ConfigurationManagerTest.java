package dev.phantom.core.config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import dev.phantom.core.PhantomCore;
import dev.phantom.core.RecordingLogger;
import dev.phantom.core.permission.CapabilityRequirement;
import dev.phantom.core.module.Module;
import dev.phantom.core.module.ModuleCategory;
import dev.phantom.core.module.ModuleDescriptor;
import dev.phantom.core.setting.BooleanSetting;
import dev.phantom.core.setting.NumberSetting;
import dev.phantom.core.ui.PhantomTheme;

public class ConfigurationManagerTest {
	@Rule
	public TemporaryFolder temp = new TemporaryFolder();

	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T18:00:00Z"), ZoneOffset.UTC);

	static final class SampleModule extends Module {
		final BooleanSetting flag = addSetting(new BooleanSetting("flag", "Flag", "", false));
		final NumberSetting size = addSetting(new NumberSetting("size", "Size", "", 4, 1, 10, 1));

		SampleModule(String id, boolean enabledByDefault) {
			super(ModuleDescriptor.builder(id, id, ModuleCategory.HUD).enabledByDefault(enabledByDefault).build());
		}

		SampleModule(String id, CapabilityRequirement requirement) {
			super(ModuleDescriptor.builder(id, id, ModuleCategory.ADVANTAGE).requires(requirement).build());
		}
	}

	private Path configFile() {
		return temp.getRoot().toPath().resolve("phantom").resolve("phantom.json");
	}

	private PhantomCore newCore(RecordingLogger logger, Module... modules) {
		PhantomCore core = new PhantomCore(configFile().getParent(), logger, CLOCK);

		for (Module module : modules) {
			core.registerModule(module);
		}

		return core;
	}

	private void writeConfig(String text) throws IOException {
		Files.createDirectories(configFile().getParent());
		Files.writeString(configFile(), text, StandardCharsets.UTF_8);
	}

	@Test
	public void freshStartAppliesDefaults() {
		SampleModule on = new SampleModule("on_by_default", true);
		SampleModule off = new SampleModule("off_by_default", false);
		PhantomCore core = newCore(new RecordingLogger(), on, off);

		LoadReport report = core.start();
		assertEquals(LoadReport.Outcome.FRESH, report.outcome());
		assertTrue(on.isEnabled());
		assertFalse(off.isEnabled());
		assertEquals(PhantomTheme.PRIMARY, (int) core.global().accentColor.get());
	}

	@Test
	public void saveAndReloadRoundTrip() {
		SampleModule module = new SampleModule("sample", false);
		PhantomCore core = newCore(new RecordingLogger(), module);
		core.start();
		core.modules().enable("sample");
		module.flag.set(true);
		module.size.set(9.0);
		core.global().accentColor.set(PhantomTheme.SECONDARY);
		core.global().animations.set(false);
		assertTrue(core.save());

		SampleModule reloaded = new SampleModule("sample", false);
		PhantomCore second = newCore(new RecordingLogger(), reloaded);
		LoadReport report = second.start();

		assertEquals(LoadReport.Outcome.LOADED, report.outcome());
		assertTrue(report.warnings().isEmpty());
		assertTrue(reloaded.isEnabled());
		assertTrue(reloaded.flag.get());
		assertEquals(9.0, reloaded.size.get(), 0);
		assertEquals(PhantomTheme.SECONDARY, (int) second.global().accentColor.get());
		assertFalse(second.global().animations.get());
	}

	@Test
	public void corruptedFileIsBackedUpAndDefaultsApplied() throws IOException {
		writeConfig("{ this is not json");
		SampleModule module = new SampleModule("sample", true);
		PhantomCore core = newCore(new RecordingLogger(), module);

		LoadReport report = core.start();
		assertEquals(LoadReport.Outcome.RECOVERED, report.outcome());
		assertTrue(module.isEnabled());
		assertFalse(Files.exists(configFile()));

		Path backup = report.backup().orElseThrow();
		assertEquals("phantom.corrupt-20261210-180000.json", backup.getFileName().toString());
		assertEquals("{ this is not json", Files.readString(backup));
	}

	@Test
	public void wrongRootShapeIsTreatedAsCorrupted() throws IOException {
		writeConfig("[1, 2, 3]");
		assertEquals(LoadReport.Outcome.RECOVERED, newCore(new RecordingLogger()).start().outcome());

		writeConfig("{\"modules\": {}}");
		assertEquals("missing schema_version", LoadReport.Outcome.RECOVERED, newCore(new RecordingLogger()).start().outcome());

		writeConfig("{\"schema_version\": 1, \"modules\": []}");
		assertEquals(LoadReport.Outcome.RECOVERED, newCore(new RecordingLogger()).start().outcome());
	}

	@Test
	public void emptyFileIsRecovered() throws IOException {
		writeConfig("");
		assertEquals(LoadReport.Outcome.RECOVERED, newCore(new RecordingLogger()).start().outcome());
	}

	@Test
	public void badValuesFallBackIndividually() throws IOException {
		writeConfig("""
				{
				  "schema_version": 1,
				  "global": { "accent_color": "not-a-colour", "animations": false },
				  "modules": {
				    "sample": { "enabled": "yes", "settings": { "flag": true, "size": "huge" } }
				  }
				}
				""");
		SampleModule module = new SampleModule("sample", true);
		PhantomCore core = newCore(new RecordingLogger(), module);
		LoadReport report = core.start();

		assertEquals(LoadReport.Outcome.LOADED, report.outcome());
		assertEquals(3, report.warnings().size());
		assertEquals(PhantomTheme.PRIMARY, (int) core.global().accentColor.get());
		assertFalse(core.global().animations.get());
		assertTrue(module.flag.get());
		assertEquals(4.0, module.size.get(), 0);
		assertTrue("invalid enabled flag falls back to default (true)", module.isEnabled());
	}

	@Test
	public void unknownModulesArePreservedAcrossSave() throws IOException {
		writeConfig("""
				{ "schema_version": 1,
				  "modules": { "removed.extension": { "enabled": true, "settings": { "x": 1 } } } }
				""");
		PhantomCore core = newCore(new RecordingLogger(), new SampleModule("sample", false));
		core.start();
		core.save();

		JsonObject saved = JsonParser.parseString(Files.readString(configFile())).getAsJsonObject();
		JsonObject modules = saved.getAsJsonObject("modules");
		assertTrue(modules.has("removed.extension"));
		assertEquals(1, modules.getAsJsonObject("removed.extension").getAsJsonObject("settings").get("x").getAsInt());
		assertTrue(modules.has("sample"));
	}

	@Test
	public void configCannotAuthorizeServerModules() throws IOException {
		writeConfig("""
				{ "schema_version": 1,
				  "modules": { "advantage.flight": { "enabled": true } },
				  "grants": ["phantom.movement.flight"] }
				""");
		SampleModule flight = new SampleModule("advantage.flight", CapabilityRequirement.server("phantom.movement.flight"));
		PhantomCore core = newCore(new RecordingLogger(), flight);
		LoadReport report = core.start();

		assertFalse(flight.isEnabled());
		assertTrue(report.warnings().stream().anyMatch(w -> w.contains("RESTRICTED")));
	}

	@Test
	public void saveIsAtomicAndLeavesNoTempFiles() throws IOException {
		PhantomCore core = newCore(new RecordingLogger(), new SampleModule("sample", true));
		core.start();
		assertTrue(core.save());
		assertTrue(core.save());

		try (Stream<Path> files = Files.list(configFile().getParent())) {
			assertEquals(List.of("phantom.json"), files.map(p -> p.getFileName().toString()).toList());
		}
	}

	@Test
	public void exportThenImportRestoresState() throws IOException, ConfigException {
		SampleModule module = new SampleModule("sample", false);
		PhantomCore core = newCore(new RecordingLogger(), module);
		core.start();
		core.modules().enable("sample");
		module.size.set(7.0);

		Path export = temp.getRoot().toPath().resolve("exports").resolve("profile.json");
		core.config().exportTo(export);

		core.modules().disable("sample");
		module.size.set(2.0);

		List<String> warnings = core.config().importFrom(export);
		assertTrue(warnings.isEmpty());
		assertTrue(module.isEnabled());
		assertEquals(7.0, module.size.get(), 0);
	}

	@Test
	public void invalidImportChangesNothing() throws IOException {
		SampleModule module = new SampleModule("sample", false);
		PhantomCore core = newCore(new RecordingLogger(), module);
		core.start();
		module.size.set(6.0);

		Path bad = temp.newFile("bad.json").toPath();
		Files.writeString(bad, "{\"schema_version\": 1, \"global\": 5}");

		assertThrows(ConfigException.class, () -> core.config().importFrom(bad));
		assertEquals(6.0, module.size.get(), 0);
	}

	@Test
	public void newerSchemaLoadsWithWarning() throws IOException {
		writeConfig("{\"schema_version\": 99, \"global\": {\"animations\": false}}");
		PhantomCore core = newCore(new RecordingLogger());
		LoadReport report = core.start();

		assertEquals(LoadReport.Outcome.LOADED, report.outcome());
		assertFalse(core.global().animations.get());
		assertTrue(report.warnings().get(0).contains("newer"));
	}
}
