package dev.phantom.core.compat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class CompatibilityManagerTest {
	@Test
	public void flagsKnownModsAndVersion() {
		CompatibilityManager ok = new CompatibilityManager("26.4", List.of(new ModInfo("sodium", "Sodium", "0.9.4"), new ModInfo("ias", "IAS", "9")));
		assertEquals(1, ok.findings().size());
		assertEquals(CompatibilityManager.Severity.INFO, ok.findings().get(0).severity());
		assertTrue(ok.isLoaded("ias"));

		assertTrue(new CompatibilityManager("26.4.1", List.of()).findings().isEmpty());
		assertEquals(CompatibilityManager.Severity.WARNING, new CompatibilityManager("26.5", List.of()).findings().get(0).severity());
	}
}
