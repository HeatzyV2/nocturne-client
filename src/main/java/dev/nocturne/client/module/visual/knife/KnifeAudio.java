package dev.nocturne.client.module.visual.knife;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Original CS knife sounds, played at the times the source animation events give ({@code knives/audio-cues.json}). */
final class KnifeAudio {
	private static JsonObject cues;
	private static final List<SimpleSoundInstance> ACTIVE = new ArrayList<>();
	private static long serial = -2;
	private static double last = -.001;
	private static CsKnife knife;

	private KnifeAudio() {
	}

	static void stop() {
		Minecraft mc = Minecraft.getInstance();
		for (SimpleSoundInstance sound : ACTIVE) mc.getSoundManager().stop(sound);
		ACTIVE.clear();
		serial = -2;
		last = -.001;
	}

	static void frame(CsKnife k, String clip, long sequence, double seconds, boolean enabled, float volume) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled || mc.screen != null || !mc.isWindowActive()) {
			if (!ACTIVE.isEmpty()) stop();
			return;
		}
		if (cues == null) {
			try (InputStream in = KnifeAudio.class.getResourceAsStream("/assets/nocturne/knives/audio-cues.json")) {
				cues = in == null ? new JsonObject() : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			} catch (Exception e) {
				cues = new JsonObject();
			}
		}
		if (knife != k || serial != sequence) {
			stop();
			knife = k;
			serial = sequence;
		}
		JsonObject bank = cues.getAsJsonObject(k.cues);
		if (bank == null || !bank.has(clip)) {
			last = seconds;
			return;
		}
		ACTIVE.removeIf(sound -> !mc.getSoundManager().isActive(sound));
		for (var item : bank.getAsJsonArray(clip)) {
			JsonObject c = item.getAsJsonObject();
			double at = c.get("at").getAsDouble();
			if (at > last && at <= seconds && seconds - at < .18) {
				SimpleSoundInstance sound = SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(
						Identifier.fromNamespaceAndPath("nocturne", c.get("sound").getAsString())), 1, volume);
				mc.getSoundManager().play(sound);
				ACTIVE.add(sound);
			}
		}
		last = seconds;
	}
}
