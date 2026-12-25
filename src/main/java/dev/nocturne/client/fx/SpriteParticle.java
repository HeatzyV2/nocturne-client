package dev.nocturne.client.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;

/** Full-bright animated sprite particle: the building block of its jump and combat effects. */
public final class SpriteParticle extends SingleQuadParticle {
	private final TextureAtlasSprite[] frames;
	public int frameTicks = 2;
	public int frameOffset;
	/** Plays the frames once over the particle's life instead of looping. */
	public boolean frameByLife;
	public float baseAlpha = 1;
	public boolean fade = true;
	public double gravityAcc;
	public double sway;
	public double drag = 0.98;
	public float grow;
	public float spin;
	private final double phase;

	/** @param frameCount 1 for a single picture named {@code sprite}, else {@code sprite_0}, {@code sprite_1}... */
	public SpriteParticle(ClientLevel level, double x, double y, double z, String sprite, int frameCount, int life, float r, float g, float b) {
		this(level, x, y, z, frames(sprite, frameCount), life);
		setColor(r, g, b);
	}

	private SpriteParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite[] frames, int life) {
		super(level, x, y, z, frames[0]);
		this.frames = frames;
		this.lifetime = life;
		this.phase = level.random.nextDouble() * Math.PI * 2;
		this.hasPhysics = false;
		this.gravity = 0;
		this.friction = 1;
		this.xd = this.yd = this.zd = 0;
	}

	private static TextureAtlasSprite[] frames(String base, int n) {
		var atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
		TextureAtlasSprite[] out = new TextureAtlasSprite[n];
		for (int i = 0; i < n; i++) out[i] = atlas.getSprite(Identifier.fromNamespaceAndPath("nocturne", n == 1 ? base : base + "_" + i));
		return out;
	}

	public void setVel(double vx, double vy, double vz) {
		xd = vx;
		yd = vy;
		zd = vz;
	}

	public void setSize(float size) {
		quadSize = size;
	}

	@Override
	protected SingleQuadParticle.Layer getLayer() {
		return SingleQuadParticle.Layer.TRANSLUCENT;
	}

	@Override
	public int getLightColor(float partialTick) {
		return 0xF000F0;
	}

	@Override
	public void tick() {
		xo = x;
		yo = y;
		zo = z;
		if (++age >= lifetime) {
			remove();
			return;
		}
		yd -= gravityAcc;
		double sx = sway == 0 ? 0 : Math.sin(age * 0.25 + phase) * sway;
		double sz = sway == 0 ? 0 : Math.cos(age * 0.21 + phase) * sway;
		setPos(x + xd + sx, y + yd, z + zd + sz);
		xd *= drag;
		yd *= drag;
		zd *= drag;
		oRoll = roll;
		roll += spin;
		if (grow != 0) quadSize = Math.max(0.01f, quadSize + grow);
		float life = age / (float) lifetime;
		setSprite(frames[frameByLife ? Math.min(frames.length - 1, (int) (life * frames.length)) : (age / frameTicks + frameOffset) % frames.length]);
		alpha = !fade ? baseAlpha : baseAlpha * Math.max(0, life < 0.2f ? life / 0.2f : life > 0.7f ? (1 - life) / 0.3f : 1);
	}
}
