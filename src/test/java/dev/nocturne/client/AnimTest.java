package dev.nocturne.client;

import dev.nocturne.client.ui.animation.Anim;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnimTest {
	@Test
	void survivesATargetThatIsNotANumber() throws InterruptedException {
		Anim anim = new Anim(0.5f, 30);
		assertEquals(0.5f, anim.update(Float.NaN));
		anim.update(1f);
		Thread.sleep(40);
		assertTrue(anim.update(1f) > 0.5f);
	}
}
