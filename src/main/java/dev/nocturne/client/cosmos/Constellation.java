package dev.nocturne.client.cosmos;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nocturne.client.core.EventBus;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.event.KillEvent;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.core.event.WorldChangeEvent;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.combat.CombatTracker;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.Executor;

/**
 * Your sky: every feat lights one of its stars, for good. Its drawing comes from the player's id, so no two are alike.
 * The feats are counted from what this client sees, whether Cosmos is on or not.
 */
public final class Constellation {
	/** What is counted, saved under these names. */
	public enum Stat {
		KILLS, COMBO, STREAK, CLOSE_CALLS, TOTEMS, SECONDS
	}

	/**
	 * One star each, from the easiest to the hardest: neighbours in this list are neighbours in the sky, so the drawing
	 * grows from one place. The order is also what is shared online: a new feat can only go at the end.
	 */
	public enum Feat {
		FIRST_KILL(Stat.KILLS, 1), COMBO_5(Stat.COMBO, 5), STREAK_3(Stat.STREAK, 3), KILLS_10(Stat.KILLS, 10), HOURS_10(Stat.SECONDS, 36_000),
		COMBO_10(Stat.COMBO, 10), CLOSE_1(Stat.CLOSE_CALLS, 1), KILLS_50(Stat.KILLS, 50), TOTEMS_25(Stat.TOTEMS, 25), STREAK_7(Stat.STREAK, 7),
		KILLS_200(Stat.KILLS, 200), CLOSE_10(Stat.CLOSE_CALLS, 10), COMBO_20(Stat.COMBO, 20), HOURS_100(Stat.SECONDS, 360_000),
		STREAK_15(Stat.STREAK, 15), KILLS_1000(Stat.KILLS, 1000);

		public final Stat stat;
		public final long goal;

		Feat(Stat stat, long goal) {
			this.stat = stat;
			this.goal = goal;
		}

		public String key() {
			return "nocturne.feat." + name().toLowerCase(Locale.ROOT);
		}
	}

	/**
	 * Where the stars of someone are. {@code x} in -1..1 and {@code y} in -0.6..0.6; {@code from[i]}: the earlier star
	 * that star {@code i} is linked to, -1 for the first.
	 */
	public record Shape(float[] x, float[] y, int[] from) {
	}

	public static final int COUNT = Feat.values().length, ALL = (1 << COUNT) - 1;
	/** Four half-hearts: two hearts. */
	private static final float CLOSE = 4;

	private static Constellation instance;

	private final Path file;
	private final Executor background;
	private final long[] values = new long[Stat.values().length];
	private final long[] litAt = new long[COUNT];
	private int waiting, combo, streak, hits, ticks;
	private long hurt;
	private boolean dirty, test;

	Constellation(Path file, Executor background) {
		this.file = file;
		this.background = background;
		read();
	}

	public static Constellation get() {
		return instance;
	}

	public static void install(EventBus bus, Path root) {
		instance = new Constellation(root.resolve("constellation.json"), Util.ioPool());
		bus.subscribe(KillEvent.class, e -> instance.killed(e.victim()));
		bus.subscribe(TickEvent.class, e -> instance.tick(e.client));
		bus.subscribe(WorldChangeEvent.class, e -> instance.save(false));
	}

	// ------------------------------------------------------------------ feats

	private void killed(LivingEntity victim) {
		if (!(victim instanceof Player)) return;
		best(Stat.STREAK, ++streak);
		add(Stat.KILLS, 1);
		Player me = Minecraft.getInstance().player;
		if (me != null && me.isAlive() && me.getHealth() <= CLOSE) add(Stat.CLOSE_CALLS, 1);
	}

	/** Someone's totem saved them. */
	public void totem(LivingEntity saved) {
		if (saved instanceof Player && saved != Minecraft.getInstance().player && CombatTracker.get().yours(saved)) add(Stat.TOTEMS, 1);
	}

	private void tick(Minecraft mc) {
		if (mc == null || mc.player == null || mc.level == null) return;
		CombatTracker tracker = CombatTracker.get();
		long now = System.currentTimeMillis();
		if (tracker.lastPlayerHurt() != hurt) {
			hurt = tracker.lastPlayerHurt();
			combo = 0;
		}
		if (tracker.confirmedHits() != hits) {
			if (tracker.target(mc) instanceof Player) best(Stat.COMBO, combo += tracker.confirmedHits() - hits);
			hits = tracker.confirmedHits();
		} else if (now - tracker.lastConfirmedHit() > 3000) combo = 0;
		if (mc.player.isDeadOrDying()) streak = 0;
		if (!mc.isPaused() && ++ticks % 20 == 0) add(Stat.SECONDS, 1);
		if (ticks % 6000 == 5999) save(false);
		// Told once the fight is over.
		if (waiting != 0 && now - tracker.lastCombat() > 4000) announce();
	}

	private void announce() {
		for (Feat feat : Feat.values()) {
			if ((waiting >> feat.ordinal() & 1) == 0) continue;
			litAt[feat.ordinal()] = System.nanoTime();
			Nocturne.get().notifications().push(Lang.t("nocturne.cosmos.star_lit"), Lang.t(feat.key()), Icons.SPARKLES, 0xFFFFE6A8);
		}
		waiting = 0;
	}

	void add(Stat stat, long amount) {
		best(stat, values[stat.ordinal()] + amount);
	}

	void best(Stat stat, long value) {
		if (value <= values[stat.ordinal()]) return;
		int before = lit();
		values[stat.ordinal()] = value;
		dirty = true;
		int fresh = lit() & ~before;
		if (fresh == 0) return;
		waiting |= fresh;
		save(false);
	}

	/** Development self-test only: some stars to look at, never saved. */
	public void lightForTest(long kills, long combo, long hours) {
		test = true;
		best(Stat.COMBO, combo);
		best(Stat.STREAK, kills / 5);
		best(Stat.SECONDS, hours * 3600);
		best(Stat.CLOSE_CALLS, kills / 20);
		best(Stat.KILLS, kills);
	}

	/** One bit per feat. */
	public int lit() {
		int lit = 0;
		for (Feat feat : Feat.values()) if (values[feat.stat.ordinal()] >= feat.goal) lit |= 1 << feat.ordinal();
		return lit;
	}

	public long value(Stat stat) {
		return values[stat.ordinal()];
	}

	/** 1 when a star has just been lit, 0 a few seconds later. */
	float flare(int star) {
		return litAt[star] == 0 ? 0 : (float) Math.exp((litAt[star] - System.nanoTime()) / 6e9);
	}

	/** What the other Nocturne players receive; null for an empty sky. */
	public String shared() {
		return lit() == 0 ? null : Integer.toHexString(lit());
	}

	/** Reads what another player shared; 0 when it is nothing usable. */
	public static int parse(String shared) {
		return shared != null && shared.matches("[0-9a-f]{1,8}") ? (int) Long.parseLong(shared, 16) & ALL : 0;
	}

	/** The stars of a player: always the same for the same player. */
	public static Shape shape(UUID player) {
		Random random = new Random(player.getMostSignificantBits() ^ Long.rotateLeft(player.getLeastSignificantBits(), 17));
		float[][] all = new float[COUNT][];
		for (int i = 0; i < COUNT; i++) {
			float farthest = -1;
			// The most isolated of a few tries: irregular, but never two stars on top of each other.
			for (int attempt = 0; attempt < 9; attempt++) {
				double angle = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble());
				float[] at = {(float) (Math.cos(angle) * r), (float) (Math.sin(angle) * r * 0.6)};
				float nearest = 9;
				for (int j = 0; j < i; j++) nearest = Math.min(nearest, distance(at, all[j]));
				if (nearest > farthest) {
					farthest = nearest;
					all[i] = at;
				}
			}
		}
		// The shortest set of links that joins them all, followed from the first star.
		float[] x = new float[COUNT], y = new float[COUNT];
		int[] from = new int[COUNT];
		float[][] placed = new float[COUNT][];
		boolean[] used = new boolean[COUNT];
		for (int i = 0; i < COUNT; i++) {
			int next = 0, link = -1;
			float shortest = Float.MAX_VALUE;
			for (int a = 0; a < i; a++) {
				for (int b = 0; b < COUNT; b++) {
					if (used[b] || distance(placed[a], all[b]) >= shortest) continue;
					shortest = distance(placed[a], all[b]);
					next = b;
					link = a;
				}
			}
			used[next] = true;
			placed[i] = all[next];
			x[i] = all[next][0];
			y[i] = all[next][1];
			from[i] = link;
		}
		return new Shape(x, y, from);
	}

	private static float distance(float[] a, float[] b) {
		return (float) Math.hypot(a[0] - b[0], a[1] - b[1]);
	}

	// ------------------------------------------------------------------ file

	private void read() {
		if (!Files.isRegularFile(file)) return;
		try {
			if (Files.size(file) > 16 * 1024) return;
			JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Stat stat : Stat.values()) {
				String name = stat.name().toLowerCase(Locale.ROOT);
				if (json.has(name)) values[stat.ordinal()] = Math.max(0, json.get(name).getAsLong());
			}
		} catch (IOException | RuntimeException e) {
			Arrays.fill(values, 0);
			Nocturne.LOG.warn("Could not read {}: kept as {}.damaged", file.getFileName(), file.getFileName());
			try {
				Files.move(file, file.resolveSibling(file.getFileName() + ".damaged"), StandardCopyOption.REPLACE_EXISTING);
			} catch (IOException ignored) {
				// Nothing better to do: the next save replaces it.
			}
		}
	}

	/** {@code now}: before returning, because the game is closing. */
	public void save(boolean now) {
		if (!dirty || test) return;
		dirty = false;
		if (now) write();
		else background.execute(this::write);
	}

	/** Writes the counts of this very moment: a late write can never bring older ones back. */
	private synchronized void write() {
		JsonObject json = new JsonObject();
		for (Stat stat : Stat.values()) json.addProperty(stat.name().toLowerCase(Locale.ROOT), values[stat.ordinal()]);
		try {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, json.toString(), StandardCharsets.UTF_8);
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			Nocturne.LOG.warn("Could not save {}", file.getFileName(), e);
		}
	}
}
