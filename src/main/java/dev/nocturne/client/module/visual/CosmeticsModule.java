package dev.nocturne.client.module.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.cosmetic.Look;
import dev.nocturne.client.cosmetic.Looks;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** What you wear: wings, hats, a katana, pets... Other Nocturne players see it through {@link Look}. */
public final class CosmeticsModule extends Module {
	public enum WingStyle { FEATHER, ANGEL, DEMON, DRAGON, BUTTERFLY }

	public enum HatStyle { NONE, CROWN, STRAW_HAT, SANTA_HAT, HEADSET, WITCH_HAT, MACE_HEAD, ELYTRA_HEAD, CRYSTAL_HEAD, SWORD_HEAD }

	public enum BladeStyle { NONE, KURO, SHIRO, CHI, KIN, ODACHI, KORI, HONO, NEON, JADE, SAKURA }

	public enum PetKind { NONE, MINI, WOLF, CAT, FOX, RABBIT, BEE, ALLAY, AXOLOTL, FROG, PARROT, SLIME, CHICK, LUTIN }

	private static final double MAX_DISTANCE_SQ = 64 * 64;

	private final BoolSetting wings = settings.bool("wings", true);
	private final EnumSetting<WingStyle> wingStyle = settings.choice("wing_style", WingStyle.FEATHER);
	private final ColorSetting featherColor = settings.color("feather_color", 0xFFE9E6FC, false);
	private final NumberSetting wingScale = settings.number("wing_scale", 1, 0.65, 1.4, 0.05);
	private final BoolSetting crown = settings.bool("crown", false);
	private final ColorSetting gem = settings.color("gem", 0xFFAA75FA, false);
	private final BoolSetting halo = settings.bool("halo", false);
	private final BoolSetting companion = settings.bool("companion", false);
	private final NumberSetting companionScale = settings.number("companion_scale", 0.25, 0.15, 0.4, 0.025);

	private final EnumSetting<HatStyle> hat = settings.choice("hat", HatStyle.NONE);
	private final EnumSetting<BladeStyle> blade = settings.choice("blade", BladeStyle.NONE);
	private final EnumSetting<PetKind> pet = settings.choice("pet", PetKind.NONE);

	private EntityModelSet models;
	private PlayerModel wide;
	private PlayerModel slim;

	public CosmeticsModule() {
		super("cosmetics", ModuleCategory.VISUAL, Icons.STAR, false);
		wingStyle.visibleWhen(wings::value);
		featherColor.visibleWhen(wings::value);
		wingScale.visibleWhen(wings::value);
		gem.visibleWhen(crown::value);
		companionScale.visibleWhen(companion::value);
		WorldRenderEvents.AFTER_ENTITIES.register(this::render);
	}

	// --- The look shared with other players (null: nothing) ---

	public String wingsId() {
		return wings.value() ? id(wingStyle.value()) : null;
	}

	public int wingsColor() {
		return featherColor.argb();
	}

	public float wingsScale() {
		return wingScale.floatValue();
	}

	public String hatId() {
		return id(hat.value());
	}

	public String bladeId() {
		return id(blade.value());
	}

	public String petId() {
		return id(pet.value());
	}

	public boolean crown() {
		return crown.value();
	}

	public int gem() {
		return gem.argb();
	}

	public boolean halo() {
		return halo.value();
	}

	public int haloColor() {
		return dev.nocturne.client.ui.theme.Theme.accent();
	}

	public boolean companion() {
		return companion.value();
	}

	public float companionScale() {
		return companionScale.floatValue();
	}

	private static String id(Enum<?> value) {
		String name = value.name().toLowerCase(java.util.Locale.ROOT);
		return name.equals("none") ? null : name;
	}

	/** Feather wings, crown, halo and companion of every player; hats, katanas and textured wings are in CosmeticLayer. */
	private void render(WorldRenderContext context) {
		if (PerformanceMode.active() || context.consumers() == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) return;
		for (AbstractClientPlayer player : mc.level.players()) {
			if (!player.isAlive() || player.isInvisible() || player.isSpectator() || player.isSleeping() || player.distanceToSqr(mc.player) > MAX_DISTANCE_SQ) continue;
			Look look = Looks.of(player);
			if (look != null) draw(context, mc, player, look);
		}
	}

	private void draw(WorldRenderContext context, Minecraft mc, AbstractClientPlayer player, Look look) {
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float time = (player.tickCount + partial) / 20;
		Vec3 camera = context.worldState().cameraRenderState.pos;
		Vec3 origin = player.getPosition(partial).subtract(camera);
		float yaw = Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot);
		boolean firstPerson = mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == player;
		PoseStack pose = context.matrices();
		boolean feathers = "feather".equals(look.wings());
		if (!firstPerson && (feathers || look.crown())) {
			VertexConsumer mesh = context.consumers().getBuffer(WorldFx.COSMETIC_MESH);
			if (feathers) drawWings(pose, mesh, origin, player, look, yaw, time);
			if (look.crown()) drawCrown(pose, mesh, origin, player, look.gem(), partial);
		}
		if (!firstPerson && look.halo()) drawHalo(context, origin, player, look.haloColor(), time);
		if (look.companion()) drawCompanion(context, mc, player, pose, origin, look.companionScale(), yaw, time);
	}

	private void drawWings(PoseStack pose, VertexConsumer mesh, Vec3 origin, AbstractClientPlayer player, Look look, float yaw, float time) {
		float movement = (float) Math.min(1, player.getDeltaMovement().horizontalDistance() * 3);
		float beat = (float) Math.sin(time * (3 + movement * 1.7)) * (16 + movement * 15);
		int base = look.wingsColor();
		pose.pushPose();
		pose.translate(origin.x, origin.y + player.getEyeHeight() - 0.26, origin.z);
		pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
		float scale = look.wingsScale();
		pose.scale(scale, scale, scale);
		for (int side : new int[]{-1, 1}) {
			pose.pushPose();
			pose.translate(side * 0.18, 0, 0.19);
			pose.mulPose(Axis.YP.rotationDegrees(side * (30 + beat)));
			pose.mulPose(Axis.ZP.rotationDegrees(side * (14 + beat * 0.3f)));
			pose.scale(side, 1, 1);
			for (int i = 0; i < 9; i++) {
				float reach = 0.48f + i * 0.105f;
				float root = i * 0.049f;
				float tip = -0.65f + i * 0.14f;
				int shade = Colors.mix(base, 0xFF76659F, 0.1f + i * 0.038f);
				feather(mesh, pose.last().pose(), root, -0.17f + i * 0.045f, reach, tip, i * 0.012f, shade);
			}
			for (int i = 0; i < 5; i++) {
				feather(mesh, pose.last().pose(), 0.02f + i * 0.075f, i * 0.055f, 0.40f + i * 0.092f,
						-0.18f + i * 0.10f, 0.12f, Colors.mix(base, 0xFFFFFFFF, 0.34f));
			}
			pose.popPose();
		}
		pose.popPose();
	}

	/** A glowing ring floating above the head, in the wearer's theme colour, gently bobbing. */
	private void drawHalo(WorldRenderContext context, Vec3 origin, AbstractClientPlayer player, int color, float time) {
		float y = (float) (origin.y + player.getBbHeight() + 0.18 + Math.sin(time * 2.2) * 0.03);
		float x = (float) origin.x, z = (float) origin.z;
		Matrix4f m = context.matrices().last().pose();
		int a = color, b = player == Minecraft.getInstance().player ? dev.nocturne.client.ui.theme.Theme.accent2() : Colors.mix(color, 0xFFFFFFFF, 0.35f);
		WorldFx.ring(context.consumers().getBuffer(WorldFx.LIGHT), m, x, y, z, 0.32f, 0.09f, 40, a, b);
		WorldFx.flat(context.consumers().getBuffer(WorldFx.GLOW), m, x, y, z, 0.42f, Colors.fade(a, 0.35f));
	}

	private void drawCrown(PoseStack pose, VertexConsumer mesh, Vec3 origin, AbstractClientPlayer player, int gemColor, float partial) {
		pose.pushPose();
		pose.translate(origin.x, origin.y + player.getEyeHeight() + 0.22, origin.z);
		pose.mulPose(Axis.YP.rotationDegrees(180 - player.getYHeadRot()));
		pose.mulPose(Axis.XP.rotationDegrees(player.getXRot(partial) * 0.30f));
		Matrix4f matrix = pose.last().pose();
		float radius = 0.30f;
		for (int i = 0; i < 12; i++) {
			double a = i * Math.PI / 6;
			double b = (i + 1) * Math.PI / 6;
			double mid = (a + b) / 2;
			float x0 = (float) Math.cos(a) * radius, z0 = (float) Math.sin(a) * radius;
			float x1 = (float) Math.cos(b) * radius, z1 = (float) Math.sin(b) * radius;
			int gold = i % 2 == 0 ? 0xFFFFCF65 : 0xFFF4AE40;
			quad(mesh, matrix, x0, 0, z0, x1, 0, z1, x1, 0.08f, z1, x0, 0.08f, z0, gold);
			if (i % 2 == 0) {
				float x = (float) Math.cos(mid), z = (float) Math.sin(mid);
				quad(mesh, matrix, x0, 0.075f, z0, x1, 0.075f, z1,
						x * 0.31f, 0.20f, z * 0.31f, x * 0.31f, 0.20f, z * 0.31f, gold);
				float cx = x * 0.304f, cz = z * 0.304f;
				quad(mesh, matrix, cx, 0.065f, cz, cx - z * 0.039f, 0.113f, cz + x * 0.039f,
						cx, 0.159f, cz, cx + z * 0.039f, 0.113f, cz - x * 0.039f, gemColor);
			}
		}
		pose.popPose();
	}

	private void drawCompanion(WorldRenderContext context, Minecraft mc, AbstractClientPlayer player, PoseStack pose,
			Vec3 origin, float scale, float yaw, float time) {
		EntityModelSet current = mc.getEntityModels();
		if (current != models) {
			wide = new PlayerModel(current.bakeLayer(ModelLayers.PLAYER), false);
			slim = new PlayerModel(current.bakeLayer(ModelLayers.PLAYER_SLIM), true);
			models = current;
		}
		var skin = player.getSkin();
		PlayerModel model = skin.model() == PlayerModelType.SLIM ? slim : wide;
		model.leftArm.zRot = -0.92f + (float) Math.sin(time * 7) * 0.44f;
		model.rightArm.zRot = -model.leftArm.zRot;
		model.leftLeg.xRot = 0.13f + (float) Math.sin(time * 4) * 0.17f;
		model.rightLeg.xRot = -model.leftLeg.xRot;
		pose.pushPose();
		pose.translate(origin.x, origin.y + player.getEyeHeight() - 0.42 + Math.sin(time * 2.8) * 0.11, origin.z);
		pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
		pose.translate(-0.74, 0, -0.82);
		pose.mulPose(Axis.YP.rotationDegrees(15 + (float) Math.sin(time * 1.4) * 13));
		pose.scale(-scale, -scale, scale);
		pose.translate(0, -1.501, 0);
		VertexConsumer skinBuffer = context.consumers().getBuffer(RenderTypes.entityCutout(skin.body().texturePath()));
		model.renderToBuffer(pose, skinBuffer, 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
		pose.popPose();
	}

	private static void feather(VertexConsumer c, Matrix4f m, float x, float y, float tipX, float tipY, float z, int color) {
		float ridgeX = x + (tipX - x) * 0.56f;
		float ridgeY = y + (tipY - y) * 0.56f;
		quad(c, m, x, y, z, ridgeX, ridgeY, z + 0.045f, tipX, tipY, z,
				ridgeX, ridgeY + 0.105f, z, color);
		quad(c, m, x, y, z, ridgeX, ridgeY - 0.095f, z, tipX, tipY, z,
				ridgeX, ridgeY, z + 0.045f, Colors.mix(color, 0xFF4F3A73, 0.30f));
	}

	private static void quad(VertexConsumer c, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz,
			float cx, float cy, float cz, float dx, float dy, float dz, int color) {
		c.addVertex(m, ax, ay, az).setColor(color);
		c.addVertex(m, bx, by, bz).setColor(color);
		c.addVertex(m, cx, cy, cz).setColor(color);
		c.addVertex(m, dx, dy, dz).setColor(color);
	}
}
