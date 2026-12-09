package dev.nocturne.client;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;

/** Minimal modules that exercise the shared module machinery without Minecraft. */
public final class TestModules {
	private TestModules() {
	}

	public record Ping() {
	}

	public static final class Sample extends Module {
		public final BoolSetting flag = settings.bool("flag", true);
		public final NumberSetting amount = settings.number("amount", 5, 0, 10, 1);
		public int received;

		public Sample(String id) {
			super(id, ModuleCategory.UTILITY, 'x', false);
		}

		@Override
		protected void onEnable() {
			on(Ping.class, p -> received++);
		}
	}
}
