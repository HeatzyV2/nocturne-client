package dev.nocturne.client;

import dev.nocturne.client.core.EventBus;
import dev.nocturne.client.keybind.Bind;
import dev.nocturne.client.keybind.KeybindRegistry;
import dev.nocturne.client.module.ModuleManager;
import dev.nocturne.client.module.combat.ComboLogic;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.ui.theme.Colors;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CoreTest {
	@Test
	void eventBusDeliversAndUnsubscribes() {
		EventBus bus = new EventBus();
		AtomicInteger count = new AtomicInteger();
		EventBus.Subscription sub = bus.subscribe(String.class, s -> count.incrementAndGet());
		bus.post("a");
		bus.post(1); // other type: ignored
		assertEquals(1, count.get());
		sub.close();
		bus.post("b");
		assertEquals(1, count.get());
		assertEquals(0, bus.listenerCount(String.class));
	}

	@Test
	void disablingAModuleRemovesItsListeners() {
		EventBus bus = new EventBus();
		ModuleManager manager = new ModuleManager(bus);
		TestModules.Sample module = manager.register(new TestModules.Sample("sample"));
		bus.post(new TestModules.Ping());
		assertEquals(0, module.received, "disabled modules receive nothing");
		module.setEnabled(true);
		bus.post(new TestModules.Ping());
		assertEquals(1, module.received);
		assertEquals(1, module.activeSubscriptions());
		module.setEnabled(false);
		assertEquals(0, module.activeSubscriptions());
		assertEquals(0, bus.listenerCount(TestModules.Ping.class));
		bus.post(new TestModules.Ping());
		assertEquals(1, module.received);
		assertTrue(module.lastToggled() > 0);
	}

	@Test
	void searchRanksNamesBeforeDescriptions() {
		ModuleManager manager = new ModuleManager(new EventBus());
		manager.register(new TestModules.Sample("zoom"));
		manager.register(new TestModules.Sample("fps"));
		manager.register(new TestModules.Sample("clock"));
		Map<String, String> text = Map.of(
				"nocturne.module.zoom", "Zoom", "nocturne.module.zoom.desc", "Hold a key",
				"nocturne.module.fps", "FPS", "nocturne.module.fps.desc", "Frames, zoomable",
				"nocturne.module.clock", "Clock", "nocturne.module.clock.desc", "Time");
		List<String> ids = manager.search("zoom", k -> text.getOrDefault(k, k)).stream().map(m -> m.id()).toList();
		assertEquals(List.of("zoom", "fps"), ids);
		assertEquals(3, manager.search("  ", k -> k).size());
	}

	@Test
	void keybindConflictsAreDetected() {
		KeybindRegistry registry = new KeybindRegistry();
		KeySetting a = new KeySetting("a", Bind.key(82), KeySetting.Mode.TOGGLE);
		KeySetting b = new KeySetting("b", Bind.key(82), KeySetting.Mode.TOGGLE);
		KeySetting c = new KeySetting("c", Bind.key(70), KeySetting.Mode.TOGGLE);
		KeybindRegistry.Entry ea = registry.register("a", "label.a", "group", a, null);
		registry.register("b", "label.b", "group", b, null);
		KeybindRegistry.Entry ec = registry.register("c", "label.c", "group", c, null);
		registry.setExternal(bind -> bind.equals(Bind.key(70)) ? List.of("key.forward") : List.of());
		assertEquals(List.of(new KeybindRegistry.Conflict("label.b", false)), registry.conflictsOf(ea));
		assertEquals(List.of(new KeybindRegistry.Conflict("key.forward", true)), registry.conflictsOf(ec));
		assertEquals(3, registry.conflictCount());
		b.clear();
		assertTrue(registry.conflictsOf(ea).isEmpty());
		assertEquals(2, registry.matching(Bind.key(82)).size() + registry.matching(Bind.key(70)).size());
		assertThrows(IllegalStateException.class, () -> registry.register("a", "x", "g", a, null));
	}

	@Test
	void comboCountsOnlyConfirmedHits() {
		ComboLogic combo = new ComboLogic(600);
		combo.onTargetHurt(100); // not ours
		assertEquals(0, combo.combo());
		combo.onAttack(1000);
		combo.onTargetHurt(1100);
		combo.onAttack(1500);
		combo.onTargetHurt(1550);
		assertEquals(2, combo.combo());
		combo.onAttack(2000);
		combo.onTargetHurt(2700); // too late
		assertEquals(2, combo.combo());
		combo.expire(5000, 2000);
		assertEquals(0, combo.combo());
		combo.onAttack(6000);
		combo.onTargetHurt(6010);
		combo.onPlayerHurt();
		assertEquals(0, combo.combo());
	}

	@Test
	void accentContrastIsEnforced() {
		int surface = 0xFF171827;
		int dark = 0xFF1A1A40;
		assertTrue(Colors.contrast(dark, surface) < 4.0);
		int fixed = Colors.ensureContrast(dark, surface, 4.0);
		assertTrue(Colors.contrast(fixed, surface) >= 4.0 - 1e-6);
		int primary = 0xFF8587FF;
		assertEquals(primary, Colors.ensureContrast(primary, surface, 4.0), "already readable colours are unchanged");
		float[] hsv = Colors.toHsv(primary);
		assertEquals(primary, Colors.fromHsv(hsv[0], hsv[1], hsv[2], 0xFF), "HSV round trip");
	}
}
