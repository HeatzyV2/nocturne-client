package dev.nocturne.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.nocturne.client.keybind.Bind;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.module.setting.SettingGroup;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SettingsTest {
	enum Shape { ROUND, SQUARE }

	@Test
	void numberIsClampedAndSnappedToStep() {
		NumberSetting n = new NumberSetting("n", 1.0, 0.5, 3.0, 0.25);
		n.set(10.0);
		assertEquals(3.0, n.value());
		n.set(-4.0);
		assertEquals(0.5, n.value());
		n.set(1.3);
		assertEquals(1.25, n.value(), 1e-9);
		n.set(Double.NaN);
		assertTrue(Double.isFinite(n.value()));
	}

	@Test
	void invalidJsonIsIgnored() {
		NumberSetting n = new NumberSetting("n", 2, 0, 5, 1);
		n.read(new JsonPrimitive("not a number"));
		assertEquals(2, n.value());
		BoolSetting b = new BoolSetting("b", true);
		b.read(new JsonPrimitive(42));
		assertTrue(b.value());
		EnumSetting<Shape> e = new EnumSetting<>("e", Shape.ROUND);
		e.read(new JsonPrimitive("TRIANGLE"));
		assertEquals(Shape.ROUND, e.get());
		e.read(new JsonPrimitive("SQUARE"));
		assertEquals(Shape.SQUARE, e.get());
	}

	@Test
	void colorHexRoundTrip() {
		assertEquals("#808587FF", ColorSetting.toHex(0x808587FF, true));
		assertEquals(0xFF8587FF, ColorSetting.parseHex("#8587FF"));
		assertNull(ColorSetting.parseHex("#GGGGGG"));
		ColorSetting opaque = new ColorSetting("c", 0xFF000000, false);
		opaque.set(0x10FFFFFF);
		assertEquals(0xFF, opaque.argb() >>> 24, "colours without alpha stay opaque");
	}

	@Test
	void groupRoundTripAndResetMissing() {
		SettingGroup group = new SettingGroup("test");
		BoolSetting flag = group.bool("flag", false);
		NumberSetting amount = group.number("amount", 3, 0, 10, 1);
		KeySetting key = group.key("key", Bind.NONE, KeySetting.Mode.TOGGLE);
		flag.set(true);
		amount.set(7.0);
		key.set(Bind.key(65));
		JsonObject json = group.write();

		SettingGroup copy = new SettingGroup("test");
		BoolSetting flag2 = copy.bool("flag", false);
		NumberSetting amount2 = copy.number("amount", 3, 0, 10, 1);
		KeySetting key2 = copy.key("key", Bind.NONE, KeySetting.Mode.TOGGLE);
		copy.read(json, true);
		assertTrue(flag2.value());
		assertEquals(7, amount2.value());
		assertEquals(Bind.key(65), key2.bind());

		copy.read(JsonParser.parseString("{\"flag\": true}").getAsJsonObject(), true);
		assertEquals(3, amount2.value(), "missing values fall back to defaults");
		assertEquals("test.amount", amount2.translationKey());
	}

	@Test
	void changeListenerFiresOnlyOnRealChanges() {
		SettingGroup group = new SettingGroup("test");
		BoolSetting flag = group.bool("flag", false);
		AtomicInteger changes = new AtomicInteger();
		group.setChangeListener(changes::incrementAndGet);
		flag.set(true);
		flag.set(true);
		assertEquals(1, changes.get());
	}

	@Test
	void bindParsing() {
		assertEquals(Bind.key(344), Bind.parse("key:344"));
		assertEquals(Bind.mouse(3), Bind.parse("mouse:3"));
		assertEquals(Bind.NONE, Bind.parse("key:9999"));
		assertEquals(Bind.NONE, Bind.parse("garbage"));
		assertEquals(Bind.NONE, Bind.parse(null));
		assertEquals("key:65", Bind.key(65).serialize());
		assertEquals(Bind.key(65), Bind.parse(Bind.key(65).serialize()));
	}
}
