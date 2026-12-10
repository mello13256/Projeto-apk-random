package dev.phantom.core.setting;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

public class SettingTest {
	enum Mode {
		ONE,
		TWO,
		THREE
	}

	@Test
	public void numberClampsAndSnaps() {
		NumberSetting n = new NumberSetting("n", "N", "", 50, 0, 100, 10);
		n.set(123.0);
		assertEquals(100.0, n.get(), 0);
		n.set(-5.0);
		assertEquals(0.0, n.get(), 0);
		n.set(44.0);
		assertEquals(40.0, n.get(), 0);
		n.set(46.0);
		assertEquals(50.0, n.get(), 0);
		assertThrows(IllegalArgumentException.class, () -> n.set(Double.NaN));
	}

	@Test
	public void numberStepHasNoFloatingNoise() {
		NumberSetting n = new NumberSetting("n", "N", "", 0, 0, 1, 0.1);
		n.increment();
		n.increment();
		n.increment();
		assertEquals(0.3, n.get(), 0);
		assertEquals("0.30", n.displayValue());
	}

	@Test
	public void numberDefaultIsNormalized() {
		NumberSetting n = new NumberSetting("n", "N", "", 999, 0, 10, 1);
		assertEquals(10.0, n.get(), 0);
	}

	@Test
	public void numberRejectsWrongJsonTypes() {
		NumberSetting n = new NumberSetting("n", "N", "", 5, 0, 10, 1);
		assertFalse(n.loadJson(new JsonPrimitive("seven")));
		assertFalse(n.loadJson(JsonParser.parseString("{}")));
		assertEquals(5.0, n.get(), 0);
		assertTrue(n.loadJson(new JsonPrimitive(70)));
		assertEquals(10.0, n.get(), 0);
	}

	@Test
	public void invalidBoundsAreRejected() {
		assertThrows(IllegalArgumentException.class, () -> new NumberSetting("n", "N", "", 0, 10, 0, 1));
		assertThrows(IllegalArgumentException.class, () -> new NumberSetting("n", "N", "", 0, 0, 10, 0));
		assertThrows(IllegalArgumentException.class, () -> new BooleanSetting("Bad-Id", "x", "", true));
	}

	@Test
	public void booleanRoundTrip() {
		BooleanSetting b = new BooleanSetting("b", "B", "", false);
		b.toggle();
		BooleanSetting copy = new BooleanSetting("b", "B", "", false);
		assertTrue(copy.loadJson(b.toJson()));
		assertTrue(copy.get());
		assertFalse(copy.loadJson(new JsonPrimitive("true")));
	}

	@Test
	public void enumCyclesAndLoadsByName() {
		EnumSetting<Mode> e = new EnumSetting<>("e", "E", "", Mode.THREE, Mode::name);
		e.cycle();
		assertEquals(Mode.ONE, e.get());
		assertTrue(e.loadJson(new JsonPrimitive("TWO")));
		assertEquals(Mode.TWO, e.get());
		assertFalse(e.loadJson(new JsonPrimitive("FOUR")));
		assertEquals(Mode.TWO, e.get());
	}

	@Test
	public void colorParsesHexAndCyclesPresets() {
		ColorSetting c = new ColorSetting("c", "C", "", 0xFF112233, List.of(0xFFAAAAAA, 0xFFBBBBBB));
		c.cycle();
		assertEquals(0xFFAAAAAA, (int) c.get());
		c.cycle();
		assertEquals(0xFFBBBBBB, (int) c.get());
		c.cycle();
		assertEquals(0xFFAAAAAA, (int) c.get());

		assertTrue(c.loadJson(new JsonPrimitive("#55D6E8")));
		assertEquals(0xFF55D6E8, (int) c.get());
		assertEquals("#55D6E8", c.toJson().getAsString());
		assertTrue(c.loadJson(new JsonPrimitive("#8055D6E8")));
		assertEquals("#8055D6E8", c.toJson().getAsString());
		assertFalse(c.loadJson(new JsonPrimitive("purple")));
	}

	@Test
	public void containerReportsInvalidAndUnknownValues() {
		SettingContainer container = new SettingContainer();
		BooleanSetting b = container.add(new BooleanSetting("b", "B", "", true));
		NumberSetting n = container.add(new NumberSetting("n", "N", "", 3, 0, 10, 1));
		n.set(7.0);

		JsonObject json = new JsonObject();
		json.addProperty("b", false);
		json.addProperty("n", "not a number");
		json.addProperty("ghost", 1);

		List<String> warnings = new ArrayList<>();
		container.loadJson(json, "mod", warnings);

		assertFalse(b.get());
		assertEquals("invalid value resets to default", 3.0, n.get(), 0);
		assertEquals(2, warnings.size());
		assertThrows(IllegalArgumentException.class, () -> container.add(new BooleanSetting("b", "dup", "", true)));
	}
}
