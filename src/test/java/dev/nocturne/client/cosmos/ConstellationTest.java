package dev.nocturne.client.cosmos;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static dev.nocturne.client.cosmos.Constellation.Feat;
import static dev.nocturne.client.cosmos.Constellation.Stat;
import static org.junit.jupiter.api.Assertions.*;

class ConstellationTest {
	@TempDir
	Path folder;

	private static int bit(Feat feat) {
		return 1 << feat.ordinal();
	}

	@Test
	void featsLightTheirStarOnceAndSurviveARestart() {
		Path file = folder.resolve("constellation.json");
		Constellation sky = new Constellation(file, Runnable::run);
		assertNull(sky.shared());
		sky.best(Stat.COMBO, 9);
		sky.best(Stat.COMBO, 4);
		assertEquals(bit(Feat.COMBO_5), sky.lit());
		sky.add(Stat.KILLS, 1);
		sky.add(Stat.KILLS, 9);
		assertEquals(bit(Feat.COMBO_5) | bit(Feat.FIRST_KILL) | bit(Feat.KILLS_10), sky.lit());
		sky.add(Stat.SECONDS, 5);
		sky.save(true);
		Constellation again = new Constellation(file, Runnable::run);
		assertEquals(sky.lit(), again.lit());
		assertEquals(9, again.value(Stat.COMBO));
		assertEquals(5, again.value(Stat.SECONDS));
	}

	@Test
	void aDamagedFileIsKeptAside() throws Exception {
		Path file = folder.resolve("constellation.json");
		Files.writeString(file, "{\"kills\":12,\"combo\":\"lots\"}");
		assertEquals(0, new Constellation(file, Runnable::run).lit());
		assertTrue(Files.exists(folder.resolve("constellation.json.damaged")));
	}

	@Test
	void everyPlayerHasTheirOwnShape() {
		UUID one = new UUID(1, 2), two = new UUID(1, 3);
		Constellation.Shape shape = Constellation.shape(one);
		assertArrayEquals(shape.x(), Constellation.shape(one).x());
		assertNotEquals(shape.x()[0], Constellation.shape(two).x()[0]);
		for (int i = 0; i < Constellation.COUNT; i++) {
			assertTrue(Math.abs(shape.x()[i]) <= 1 && Math.abs(shape.y()[i]) <= 0.61f);
			assertTrue(i == 0 ? shape.from()[0] == -1 : shape.from()[i] >= 0 && shape.from()[i] < i);
			for (int j = 0; j < i; j++) assertTrue(Math.hypot(shape.x()[i] - shape.x()[j], shape.y()[i] - shape.y()[j]) > 0.05, "two stars at the same place");
		}
	}

	@Test
	void onlyReadsWhatIsUsable() {
		assertEquals(0x1f3, Constellation.parse("1f3"));
		assertEquals(Constellation.ALL, Constellation.parse("ffffffff"));
		for (String bad : new String[]{null, "", "-1", "zz", "123456789"}) assertEquals(0, Constellation.parse(bad));
	}
}
