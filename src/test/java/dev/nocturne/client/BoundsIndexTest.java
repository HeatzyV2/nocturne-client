package dev.nocturne.client;

import dev.nocturne.client.ui.rendering.BoundsIndex;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BoundsIndexTest {
	/** Same answer as Minecraft's own test on every rectangle, off-screen, empty and huge ones included. */
	@Test
	void agreesWithTestingEveryRectangle() {
		Random random = new Random(42);
		for (int round = 0; round < 300; round++) {
			BoundsIndex index = new BoundsIndex();
			List<int[]> all = new ArrayList<>();
			for (int i = 0; i < 80; i++) {
				int max = random.nextInt(8) == 0 ? 3000 : 40;
				int l = random.nextInt(2600) - 300, t = random.nextInt(1800) - 300;
				int[] r = {l, t, l + random.nextInt(max), t + random.nextInt(max)};
				boolean expected = all.stream().anyMatch(o -> o[0] < r[2] && o[2] > r[0] && o[1] < r[3] && o[3] > r[1]);
				assertEquals(expected, index.intersects(r[0], r[1], r[2], r[3]));
				index.add(r[0], r[1], r[2], r[3]);
				all.add(r);
			}
		}
	}
}
