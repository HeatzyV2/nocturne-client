package dev.nocturne.client.cosmetic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.module.Hooks;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Hats, back katanas and textured wings, attached to the player model. */
public final class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final Set<String> HATS = Set.of("crown", "straw_hat", "santa_hat", "headset", "witch_hat", "mace_head", "elytra_head", "crystal_head", "sword_head");
	private static final Set<String> FLOATING = Set.of("mace_head", "elytra_head", "crystal_head", "sword_head");
	private static final Set<String> BLADES = Set.of("kuro", "shiro", "chi", "kin", "odachi", "kori", "hono", "neon", "jade", "sakura");
	private static final Map<String, ItemStack> STACKS = new HashMap<>();
	private static final int SEGMENTS = 6;

	/** Size, height above the shoulders, flap speed and angles (rest, beat, curl) of a wing style. */
	private record Wing(float size, float height, float top, float speed, float rest, float beat, float curl, RenderType type) {
	}

	private static final Map<String, Wing> WINGS = Map.of(
			"angel", wing("angel", 1.15f, 1.15f, 0.12f, 1.7f, 28, 13, 5),
			"demon", wing("demon", 1.05f, 1.05f, 0.16f, 2.1f, 30, 16, 6),
			"dragon", wing("dragon", 1.45f, 1.45f, 0.16f, 1.5f, 27, 14, 6),
			"butterfly", wing("butterfly", 0.95f, 1.0f, 0.2f, 5, 38, 30, 0));

	private static Wing wing(String name, float size, float height, float top, float speed, float rest, float beat, float curl) {
		return new Wing(size, height, top, speed, rest, beat, curl,
				RenderTypes.entityTranslucent(Identifier.fromNamespaceAndPath("nocturne", "textures/wings/" + name + ".png"), true));
	}

	private CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	public static void register() {
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new CosmeticLayer(avatar));
		});
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, float yRot, float xRot) {
		if (state.isInvisible || PerformanceMode.active()) return;
		Look look = Looks.of(state.id);
		if (look == null) return;
		PlayerModel model = getParentModel();
		if (look.hat() != null && HATS.contains(look.hat())) {
			pose.pushPose();
			model.head.translateAndRotate(pose);
			pose.mulPose(Axis.ZP.rotationDegrees(180));
			pose.translate(0, 0.5, 0);
			hat(pose, out, light, state, look.hat());
			pose.popPose();
		}
		if (look.blade() != null && BLADES.contains(look.blade())) {
			float length = look.blade().equals("odachi") ? 1.75f : 1.3f;
			pose.pushPose();
			model.body.translateAndRotate(pose);
			pose.mulPose(Axis.ZP.rotationDegrees(180));
			pose.translate(0, -0.36, 0.22);
			pose.mulPose(Axis.ZP.rotationDegrees(38 - 45 + 180));
			pose.scale(length, length, 1.4f);
			item(pose, Hooks.cosmos == null ? out : Hooks.cosmos.katana(out, state.id), light, state, "katana_" + look.blade());
			pose.popPose();
		}
		Wing wing = look.wings() == null ? null : WINGS.get(look.wings());
		if (wing != null) {
			pose.pushPose();
			model.body.translateAndRotate(pose);
			wings(pose, out, light, wing, look, state.id);
			pose.popPose();
		}
	}

	private static double seconds() {
		return System.nanoTime() % 3_600_000_000_000L / 1e9;
	}

	private static void hat(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, String id) {
		if (FLOATING.contains(id)) {
			double t = seconds() + state.id % 17 * 0.37;
			pose.translate(0, 0.43 + Math.sin(t * 2.2) * 0.045 + Math.sin(t * 4.4) * 0.01, 0);
			pose.mulPose(Axis.XP.rotationDegrees((float) Math.sin(t * 1.3) * 7));
			pose.mulPose(Axis.ZP.rotationDegrees((float) Math.cos(t * 1.1) * 7));
			pose.mulPose(Axis.YP.rotationDegrees((float) ((t * 95 + Math.sin(t * 0.9) * 40) % 360)));
			if (id.equals("mace_head") || id.equals("sword_head")) pose.mulPose(Axis.ZP.rotationDegrees(45));
			float scale = id.equals("elytra_head") ? 0.6f : 0.55f;
			pose.scale(scale, scale, scale);
			light = 0xF000F0;
		}
		item(pose, out, light, state, id);
	}

	private static void item(PoseStack pose, SubmitNodeCollector out, int light, AvatarRenderState state, String model) {
		ItemStack stack = STACKS.computeIfAbsent(model, k -> {
			ItemStack s = new ItemStack(Items.STICK);
			s.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("nocturne", "cos/" + k));
			return s;
		});
		Minecraft mc = Minecraft.getInstance();
		ItemStackRenderState item = new ItemStackRenderState();
		mc.getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.NONE, mc.level, null, 0);
		item.submit(pose, out, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
	}

	private static void wings(PoseStack pose, SubmitNodeCollector out, int light, Wing w, Look look, int id) {
		double t = seconds() + id % 13 * 0.41;
		double beat = Math.sin(t * w.speed), late = Math.sin(t * w.speed - 0.9);
		float scale = look.wingsScale();
		// The wing's cross-section, from the back outwards: x and z of each joint.
		float[] xs = new float[SEGMENTS + 1], zs = new float[SEGMENTS + 1];
		xs[0] = 0.06f;
		zs[0] = 0.135f;
		for (int i = 0; i < SEGMENTS; i++) {
			double angle = Math.toRadians(w.rest + w.beat * beat + w.curl * i * late);
			xs[i + 1] = xs[i] + w.size * scale / SEGMENTS * (float) Math.cos(angle);
			zs[i + 1] = zs[i] + w.size * scale / SEGMENTS * (float) Math.sin(angle);
		}
		float top = w.top - w.height * scale / 2, bottom = top + w.height * scale;
		int color = 0xFF000000 | look.wingsColor();
		out.submitCustomGeometry(pose, w.type, (last, c) -> {
			Matrix4f m = last.pose();
			for (int side = -1; side <= 1; side += 2) {
				for (int i = 0; i < SEGMENTS; i++) {
					float u0 = i / (float) SEGMENTS, u1 = (i + 1f) / SEGMENTS;
					vertex(m, c, xs[i] * side, top, zs[i], u0, 0, color, light);
					vertex(m, c, xs[i + 1] * side, top, zs[i + 1], u1, 0, color, light);
					vertex(m, c, xs[i + 1] * side, bottom, zs[i + 1], u1, 1, color, light);
					vertex(m, c, xs[i] * side, bottom, zs[i], u0, 1, color, light);
				}
			}
		});
	}

	/** Normal along z, like a cape: an upward one leaves one wing dark, as the shader flips it on back faces. */
	private static void vertex(Matrix4f m, VertexConsumer c, float x, float y, float z, float u, float v, int color, int light) {
		c.addVertex(m, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
	}
}
