package dev.nocturne.client.cosmos;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.List;

/**
 * Stands between Minecraft and its render queue while one weapon, one armour piece or one body is submitted, and
 * gives what passes the matter of a planet. The shapes go through untouched.
 */
public class CosmicCollector implements SubmitNodeCollector {
	/** What changes: the item only, the models only (armour), the custom shapes only (knives), or everything (a body). */
	public enum Part { ITEM, ARMOR, KNIFE, BODY }

	private final OrderedSubmitNodeCollector out;
	private final CosmosWorld world;
	private final Part part;
	private final int state;

	CosmicCollector(OrderedSubmitNodeCollector out, CosmosWorld world, Part part, int state) {
		this.out = out;
		this.world = world;
		this.part = part;
		this.state = state;
	}

	/** Called with the pose of a flat or 3D item once it is in the hand. */
	protected void onItem(PoseStack pose) {
	}

	private RenderType matter(RenderType type, boolean wanted) {
		return wanted ? CosmicMatter.like(world, type) : null;
	}

	@Override
	public OrderedSubmitNodeCollector order(int i) {
		return out instanceof SubmitNodeCollector root ? new CosmicCollector(root.order(i), world, part, state) : this;
	}

	@Override
	public void submitItem(PoseStack pose, ItemDisplayContext context, int light, int overlay, int outline, int[] tints, List<BakedQuad> quads, RenderType type, ItemStackRenderState.FoilType foil) {
		// A glowing item keeps its own look: the outline is information.
		if (part != Part.ITEM && part != Part.BODY || quads.isEmpty() || outline != 0) {
			out.submitItem(pose, context, light, overlay, outline, tints, quads, type, foil);
			return;
		}
		int flags = state | CosmicMatter.ITEM;
		// The bottom of a sword is only known for sure when it is Minecraft's flat model.
		if ((flags & CosmicMatter.SWORD) != 0 && !flat(quads)) flags &= ~CosmicMatter.SWORD;
		int color = flags;
		out.submitCustomGeometry(pose, CosmicMatter.type(world, quads.getFirst().sprite().atlasLocation(), false), (last, c) -> {
			Vector3f at = new Vector3f(), normal = new Vector3f();
			for (BakedQuad quad : quads) {
				last.transformNormal(quad.direction().getUnitVec3f(), normal);
				for (int i = 0; i < 4; i++) {
					Vector3fc p = quad.position(i);
					long uv = quad.packedUV(i);
					last.pose().transformPosition(p, at);
					c.addVertex(at.x, at.y, at.z).setColor(color).setUv(UVPair.unpackU(uv), UVPair.unpackV(uv))
							.setUv1(Math.round(p.x() * 4096), Math.round(p.y() * 4096)).setLight(light).setNormal(normal.x, normal.y, normal.z);
				}
			}
		});
		onItem(pose);
	}

	private static boolean flat(List<BakedQuad> quads) {
		for (BakedQuad quad : quads) {
			for (int i = 0; i < 4; i++) if (Math.abs(quad.position(i).z() - 0.5f) > 0.04f) return false;
		}
		return true;
	}

	@Override
	public <S> void submitModel(Model<? super S> model, S object, PoseStack pose, RenderType type, int light, int overlay, int color, TextureAtlasSprite sprite, int outline, ModelFeatureRenderer.CrumblingOverlay crumbling) {
		// Trims come from an atlas and stay on top of the armour.
		RenderType matter = matter(type, part == Part.BODY || part == Part.ARMOR && sprite == null);
		if (matter != null) out.submitModel(model, object, pose, matter, light, overlay, state, sprite, outline, crumbling);
		else if (part != Part.BODY) out.submitModel(model, object, pose, type, light, overlay, color, sprite, outline, crumbling);
	}

	@Override
	public void submitModelPart(ModelPart model, PoseStack pose, RenderType type, int light, int overlay, TextureAtlasSprite sprite, boolean sheeted, boolean foil, int color, ModelFeatureRenderer.CrumblingOverlay crumbling, int outline) {
		RenderType matter = matter(type, part == Part.BODY || part == Part.ITEM && outline == 0);
		if (matter != null) out.submitModelPart(model, pose, matter, light, overlay, sprite, false, false, state, crumbling, outline);
		else if (part != Part.BODY) out.submitModelPart(model, pose, type, light, overlay, sprite, sheeted, foil, color, crumbling, outline);
	}

	@Override
	public void submitCustomGeometry(PoseStack pose, RenderType type, CustomGeometryRenderer renderer) {
		RenderType matter = matter(type, part == Part.BODY || part == Part.KNIFE && type.pipeline().getBlendFunction().isEmpty());
		if (matter != null) out.submitCustomGeometry(pose, matter, (last, c) -> renderer.render(last, new Repainted(c, state)));
		else if (part != Part.BODY) out.submitCustomGeometry(pose, type, renderer);
	}

	@Override
	public void submitShadow(PoseStack pose, float radius, List<EntityRenderState.ShadowPiece> pieces) {
		if (part != Part.BODY) out.submitShadow(pose, radius, pieces);
	}

	@Override
	public void submitNameTag(PoseStack pose, Vec3 at, int i, Component text, boolean b, int j, double d, CameraRenderState camera) {
		if (part != Part.BODY) out.submitNameTag(pose, at, i, text, b, j, d, camera);
	}

	@Override
	public void submitText(PoseStack pose, float x, float y, FormattedCharSequence text, boolean shadow, Font.DisplayMode mode, int i, int j, int k, int l) {
		if (part != Part.BODY) out.submitText(pose, x, y, text, shadow, mode, i, j, k, l);
	}

	@Override
	public void submitFlame(PoseStack pose, EntityRenderState entity, Quaternionf rotation) {
		if (part != Part.BODY) out.submitFlame(pose, entity, rotation);
	}

	@Override
	public void submitLeash(PoseStack pose, EntityRenderState.LeashState leash) {
		if (part != Part.BODY) out.submitLeash(pose, leash);
	}

	@Override
	public void submitBlock(PoseStack pose, BlockState block, int i, int j, int k) {
		if (part != Part.BODY) out.submitBlock(pose, block, i, j, k);
	}

	@Override
	public void submitMovingBlock(PoseStack pose, MovingBlockRenderState block) {
		if (part != Part.BODY) out.submitMovingBlock(pose, block);
	}

	@Override
	public void submitBlockModel(PoseStack pose, RenderType type, BlockStateModel model, float r, float g, float b, int i, int j, int k) {
		if (part != Part.BODY) out.submitBlockModel(pose, type, model, r, g, b, i, j, k);
	}

	@Override
	public void submitParticleGroup(ParticleGroupRenderer particles) {
		if (part != Part.BODY) out.submitParticleGroup(particles);
	}

	/** Vertices whose colour is replaced by the state the shader reads. */
	private record Repainted(VertexConsumer out, int state) implements VertexConsumer {
		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			out.addVertex(x, y, z);
			return this;
		}

		@Override
		public VertexConsumer setColor(int r, int g, int b, int a) {
			out.setColor(state);
			return this;
		}

		@Override
		public VertexConsumer setColor(int color) {
			out.setColor(state);
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			out.setUv(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			out.setUv1(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			out.setUv2(u, v);
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			out.setNormal(x, y, z);
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float width) {
			out.setLineWidth(width);
			return this;
		}
	}
}
