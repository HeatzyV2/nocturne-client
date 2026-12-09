package dev.nocturne.deathfx.render.prop;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import dev.nocturne.deathfx.animation.engine.Easing;
import java.io.InputStream;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;

public final class RubyTreePropModel {
   public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/ruby_tree.png");
   private static final int FULL_BRIGHT_LIGHT = 15728880;
   private static final float GROUND_Y_UNITS = 24.0F;
   private static final float CANOPY_PIVOT_Y_UNITS = -22.0F;
   private static final float TWO_PI = (float) (Math.PI * 2);
   private static final float VFX_U0 = 0.65625F;
   private static final float VFX_U1 = 0.96875F;
   private static final float VFX_V0 = 0.03125F;
   private static final float VFX_V1 = 0.46875F;
   private static final float VFX_TIP_V = 0.046875F;
   public static final Identifier TRUE_3D_TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/ruby_tree_true3d.png");
   private final True3dMesh trunkMesh;
   private final True3dMesh crownMesh;
   private final ModelPart root = createModelData().bakeRoot();
   private final ModelPart rootsGroup = this.root.getChild("roots_group");
   private final ModelPart trunkGroup = this.root.getChild("trunk_group");
   private final ModelPart canopyGroup = this.root.getChild("canopy_group");

   public RubyTreePropModel() {
      this.trunkMesh = null;
      this.crownMesh = null;
   }

   private static True3dMesh loadMesh(String path) {
      try (InputStream in = RubyTreePropModel.class.getResourceAsStream(path)) {
         if (in != null) {
            return True3dMesh.load(in);
         }
      } catch (Throwable var6) {
      }

      return null;
   }

   public static LayerDefinition createModelData() {
      MeshDefinition data = new MeshDefinition();
      PartDefinition modelRoot = data.getRoot();
      PartDefinition roots = modelRoot.addOrReplaceChild("roots_group", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
      roots.addOrReplaceChild(
         "root_front_left",
         CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -23.5F, -2.0F, 4.0F, 24.0F, 4.0F),
         PartPose.offsetAndRotation(8.5F, 0.8F, -7.5F, -0.82F, -0.45F, -0.52F)
      );
      roots.addOrReplaceChild(
         "root_front_right",
         CubeListBuilder.create().texOffs(16, 0).addBox(-2.0F, -23.5F, -2.0F, 4.0F, 24.0F, 4.0F),
         PartPose.offsetAndRotation(-8.5F, 0.8F, -7.5F, -0.8F, 0.45F, 0.52F)
      );
      roots.addOrReplaceChild(
         "root_back_left",
         CubeListBuilder.create().texOffs(32, 0).addBox(-2.0F, -23.5F, -2.0F, 4.0F, 24.0F, 4.0F),
         PartPose.offsetAndRotation(8.8F, 0.8F, 9.2F, 0.74F, 0.5F, -0.46F)
      );
      roots.addOrReplaceChild(
         "root_back_right",
         CubeListBuilder.create().texOffs(48, 0).addBox(-2.0F, -23.5F, -2.0F, 4.0F, 24.0F, 4.0F),
         PartPose.offsetAndRotation(-8.8F, 0.8F, 9.2F, 0.72F, -0.5F, 0.46F)
      );
      roots.addOrReplaceChild(
         "root_side_left",
         CubeListBuilder.create().texOffs(8, 28).addBox(-1.75F, -21.5F, -1.75F, 3.5F, 22.0F, 3.5F),
         PartPose.offsetAndRotation(14.5F, 0.6F, 2.0F, 0.08F, 0.16F, -0.98F)
      );
      roots.addOrReplaceChild(
         "root_side_right",
         CubeListBuilder.create().texOffs(24, 30).addBox(-1.75F, -21.5F, -1.75F, 3.5F, 22.0F, 3.5F),
         PartPose.offsetAndRotation(-14.5F, 0.6F, 2.0F, 0.08F, -0.16F, 0.98F)
      );
      roots.addOrReplaceChild(
         "root_front_spine",
         CubeListBuilder.create().texOffs(36, 30).addBox(-1.75F, -19.5F, -1.75F, 3.5F, 20.0F, 3.5F),
         PartPose.offsetAndRotation(0.0F, 0.8F, -11.5F, -0.96F, 0.0F, 0.04F)
      );
      roots.addOrReplaceChild(
         "root_back_buttress",
         CubeListBuilder.create().texOffs(0, 0).addBox(-2.25F, -23.5F, -2.25F, 4.5F, 24.0F, 4.5F),
         PartPose.offsetAndRotation(0.0F, 0.8F, 13.5F, 0.78F, 0.05F, 0.0F)
      );
      roots.addOrReplaceChild(
         "root_tendril_fl",
         CubeListBuilder.create().texOffs(12, 36).addBox(-1.5F, -17.5F, -1.5F, 3.0F, 18.0F, 3.0F),
         PartPose.offsetAndRotation(16.0F, 0.8F, -11.0F, -1.1F, -0.65F, -0.62F)
      );
      roots.addOrReplaceChild(
         "root_tendril_fr",
         CubeListBuilder.create().texOffs(48, 30).addBox(-1.5F, -17.5F, -1.5F, 3.0F, 18.0F, 3.0F),
         PartPose.offsetAndRotation(-16.0F, 0.8F, -11.0F, -1.1F, 0.65F, 0.62F)
      );
      PartDefinition trunk = modelRoot.addOrReplaceChild("trunk_group", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
      trunk.addOrReplaceChild(
         "trunk_base_collar",
         CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -23.5F, -4.5F, 9.0F, 24.0F, 9.0F),
         PartPose.offsetAndRotation(0.0F, 0.6F, 0.2F, 0.05F, 0.18F, 0.0F)
      );
      trunk.addOrReplaceChild(
         "trunk_mid_pillar",
         CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, -23.5F, -4.0F, 8.0F, 24.0F, 8.0F),
         PartPose.offsetAndRotation(0.0F, -17.5F, 0.6F, 0.03F, -0.2F, 0.02F)
      );
      trunk.addOrReplaceChild(
         "trunk_upper_heartwood",
         CubeListBuilder.create().texOffs(32, 0).addBox(-3.0F, -23.5F, -3.0F, 6.0F, 24.0F, 6.0F),
         PartPose.offsetAndRotation(0.0F, -36.0F, 0.3F, -0.05F, 0.14F, -0.02F)
      );
      trunk.addOrReplaceChild(
         "trunk_spiral_1",
         CubeListBuilder.create().texOffs(8, 28).addBox(-1.75F, -21.5F, -1.75F, 3.5F, 22.0F, 3.5F),
         PartPose.offsetAndRotation(4.5F, -3.0F, -3.2F, -0.1F, 0.44F, -0.22F)
      );
      trunk.addOrReplaceChild(
         "trunk_spiral_2",
         CubeListBuilder.create().texOffs(24, 30).addBox(-1.75F, -21.5F, -1.75F, 3.5F, 22.0F, 3.5F),
         PartPose.offsetAndRotation(-4.5F, -4.5F, -3.0F, -0.08F, -0.44F, 0.24F)
      );
      trunk.addOrReplaceChild(
         "trunk_spiral_3",
         CubeListBuilder.create().texOffs(36, 30).addBox(-1.75F, -21.5F, -1.75F, 3.5F, 22.0F, 3.5F),
         PartPose.offsetAndRotation(4.8F, -22.0F, -1.5F, -0.14F, -0.35F, -0.28F)
      );
      trunk.addOrReplaceChild(
         "trunk_spiral_4",
         CubeListBuilder.create().texOffs(48, 30).addBox(-1.75F, -21.5F, -1.75F, 3.5F, 22.0F, 3.5F),
         PartPose.offsetAndRotation(-4.8F, -23.0F, -1.5F, -0.14F, 0.35F, 0.28F)
      );
      PartDefinition canopy = modelRoot.addOrReplaceChild("canopy_group", CubeListBuilder.create(), PartPose.offset(0.0F, -22.0F, -4.8F));
      canopy.addOrReplaceChild(
         "bough_fl",
         CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -27.5F, -2.0F, 4.0F, 28.0F, 4.0F),
         PartPose.offsetAndRotation(2.5F, -4.5F, 3.2F, -0.48F, 0.44F, -0.78F)
      );
      canopy.addOrReplaceChild(
         "bough_fr",
         CubeListBuilder.create().texOffs(16, 0).addBox(-2.0F, -27.5F, -2.0F, 4.0F, 28.0F, 4.0F),
         PartPose.offsetAndRotation(-2.5F, -4.5F, 3.2F, -0.48F, -0.44F, 0.78F)
      );
      canopy.addOrReplaceChild(
         "bough_bl",
         CubeListBuilder.create().texOffs(32, 0).addBox(-2.0F, -27.5F, -2.0F, 4.0F, 28.0F, 4.0F),
         PartPose.offsetAndRotation(2.6F, -5.0F, 6.2F, 0.5F, -0.34F, -0.74F)
      );
      canopy.addOrReplaceChild(
         "bough_br",
         CubeListBuilder.create().texOffs(48, 0).addBox(-2.0F, -27.5F, -2.0F, 4.0F, 28.0F, 4.0F),
         PartPose.offsetAndRotation(-2.6F, -5.0F, 6.2F, 0.5F, 0.34F, 0.74F)
      );
      canopy.addOrReplaceChild(
         "bough_west",
         CubeListBuilder.create().texOffs(8, 28).addBox(-1.75F, -27.5F, -1.75F, 3.5F, 28.0F, 3.5F),
         PartPose.offsetAndRotation(-3.2F, -7.5F, 4.8F, 0.04F, 0.14F, 1.04F)
      );
      canopy.addOrReplaceChild(
         "bough_east",
         CubeListBuilder.create().texOffs(24, 30).addBox(-1.75F, -27.5F, -1.75F, 3.5F, 28.0F, 3.5F),
         PartPose.offsetAndRotation(3.2F, -7.5F, 4.8F, 0.04F, -0.14F, -1.04F)
      );
      canopy.addOrReplaceChild(
         "limb_north",
         CubeListBuilder.create().texOffs(36, 30).addBox(-1.5F, -21.5F, -1.5F, 3.0F, 22.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, -9.5F, 2.0F, -0.82F, 0.0F, 0.06F)
      );
      canopy.addOrReplaceChild(
         "limb_south",
         CubeListBuilder.create().texOffs(48, 30).addBox(-1.5F, -21.5F, -1.5F, 3.0F, 22.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, -9.5F, 7.5F, 0.78F, 0.08F, -0.04F)
      );
      canopy.addOrReplaceChild(
         "fork_fl_high",
         CubeListBuilder.create().texOffs(12, 36).addBox(-1.5F, -19.5F, -1.5F, 3.0F, 20.0F, 3.0F),
         PartPose.offsetAndRotation(13.5F, -16.5F, -5.5F, -0.24F, 0.25F, -0.45F)
      );
      canopy.addOrReplaceChild(
         "fork_fr_high",
         CubeListBuilder.create().texOffs(24, 30).addBox(-1.5F, -19.5F, -1.5F, 3.0F, 20.0F, 3.0F),
         PartPose.offsetAndRotation(-13.5F, -16.5F, -5.5F, -0.24F, -0.25F, 0.45F)
      );
      canopy.addOrReplaceChild(
         "fork_bl_high",
         CubeListBuilder.create().texOffs(36, 30).addBox(-1.5F, -19.5F, -1.5F, 3.0F, 20.0F, 3.0F),
         PartPose.offsetAndRotation(13.5F, -17.0F, 14.5F, 0.28F, -0.25F, -0.42F)
      );
      canopy.addOrReplaceChild(
         "fork_br_high",
         CubeListBuilder.create().texOffs(48, 30).addBox(-1.5F, -19.5F, -1.5F, 3.0F, 20.0F, 3.0F),
         PartPose.offsetAndRotation(-13.5F, -17.0F, 14.5F, 0.28F, 0.25F, 0.42F)
      );
      canopy.addOrReplaceChild(
         "fork_west_tip",
         CubeListBuilder.create().texOffs(12, 36).addBox(-1.25F, -17.5F, -1.25F, 2.5F, 18.0F, 2.5F),
         PartPose.offsetAndRotation(-18.5F, -16.5F, 5.2F, 0.08F, 0.2F, 0.72F)
      );
      canopy.addOrReplaceChild(
         "fork_east_tip",
         CubeListBuilder.create().texOffs(8, 28).addBox(-1.25F, -17.5F, -1.25F, 2.5F, 18.0F, 2.5F),
         PartPose.offsetAndRotation(18.5F, -16.5F, 5.2F, -0.08F, -0.2F, -0.72F)
      );
      canopy.addOrReplaceChild(
         "bough_spire_main",
         CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -25.5F, -2.0F, 4.0F, 26.0F, 4.0F),
         PartPose.offsetAndRotation(0.0F, -13.0F, 4.8F, -0.06F, 0.3F, 0.04F)
      );
      canopy.addOrReplaceChild(
         "bough_spire_crest",
         CubeListBuilder.create().texOffs(16, 0).addBox(-1.5F, -21.5F, -1.5F, 3.0F, 22.0F, 3.0F),
         PartPose.offsetAndRotation(0.5F, -25.5F, 4.5F, 0.06F, -0.28F, -0.06F)
      );
      canopy.addOrReplaceChild(
         "foliage_fl_outer",
         CubeListBuilder.create().texOffs(0, 64).addBox(-7.0F, -3.5F, -6.0F, 14.0F, 7.0F, 12.0F),
         PartPose.offsetAndRotation(22.0F, -24.5F, -11.5F, 0.14F, 0.38F, -0.12F)
      );
      canopy.addOrReplaceChild(
         "foliage_fr_outer",
         CubeListBuilder.create().texOffs(16, 84).addBox(-6.0F, -4.0F, -6.0F, 12.0F, 8.0F, 12.0F),
         PartPose.offsetAndRotation(-22.0F, -24.2F, -11.2F, -0.14F, -0.42F, 0.14F)
      );
      canopy.addOrReplaceChild(
         "foliage_bl_outer",
         CubeListBuilder.create().texOffs(0, 104).addBox(-5.5F, -3.0F, -5.0F, 11.0F, 6.0F, 10.0F),
         PartPose.offsetAndRotation(20.5F, -25.0F, 20.0F, -0.18F, 0.45F, 0.12F)
      );
      canopy.addOrReplaceChild(
         "foliage_br_outer",
         CubeListBuilder.create().texOffs(16, 84).addBox(-6.0F, -4.0F, -6.0F, 12.0F, 8.0F, 12.0F),
         PartPose.offsetAndRotation(-20.5F, -25.5F, 19.5F, 0.18F, -0.35F, -0.14F)
      );
      canopy.addOrReplaceChild(
         "foliage_west_tier",
         CubeListBuilder.create().texOffs(0, 64).addBox(-7.0F, -3.5F, -6.0F, 14.0F, 7.0F, 12.0F),
         PartPose.offsetAndRotation(-27.5F, -21.5F, 5.0F, -0.1F, 0.18F, -0.18F)
      );
      canopy.addOrReplaceChild(
         "foliage_east_tier",
         CubeListBuilder.create().texOffs(0, 104).addBox(-5.5F, -3.0F, -5.0F, 11.0F, 6.0F, 10.0F),
         PartPose.offsetAndRotation(27.5F, -21.5F, 5.2F, 0.1F, -0.18F, 0.18F)
      );
      canopy.addOrReplaceChild(
         "foliage_north_wing",
         CubeListBuilder.create().texOffs(38, 105).addBox(-5.0F, -3.0F, -4.5F, 10.0F, 6.0F, 9.0F),
         PartPose.offsetAndRotation(0.5F, -26.5F, -15.5F, -0.22F, 0.15F, 0.08F)
      );
      canopy.addOrReplaceChild(
         "foliage_south_wing",
         CubeListBuilder.create().texOffs(38, 105).addBox(-5.0F, -3.0F, -4.5F, 10.0F, 6.0F, 9.0F),
         PartPose.offsetAndRotation(-0.5F, -27.5F, 22.5F, 0.22F, -0.12F, -0.06F)
      );
      canopy.addOrReplaceChild(
         "foliage_upper_left",
         CubeListBuilder.create().texOffs(42, 64).addBox(-4.5F, -3.0F, -4.0F, 9.0F, 6.0F, 8.0F),
         PartPose.offsetAndRotation(13.5F, -35.5F, -1.5F, 0.12F, 0.32F, -0.1F)
      );
      canopy.addOrReplaceChild(
         "foliage_upper_right",
         CubeListBuilder.create().texOffs(42, 64).addBox(-4.5F, -3.0F, -4.0F, 9.0F, 6.0F, 8.0F),
         PartPose.offsetAndRotation(-13.5F, -35.8F, 9.0F, -0.12F, -0.32F, 0.1F)
      );
      canopy.addOrReplaceChild(
         "foliage_upper_back",
         CubeListBuilder.create().texOffs(44, 80).addBox(-4.0F, -2.5F, -4.0F, 8.0F, 5.0F, 8.0F),
         PartPose.offsetAndRotation(-8.5F, -36.2F, -6.5F, 0.16F, 0.4F, 0.12F)
      );
      canopy.addOrReplaceChild(
         "foliage_upper_front",
         CubeListBuilder.create().texOffs(44, 80).addBox(-4.0F, -2.5F, -4.0F, 8.0F, 5.0F, 8.0F),
         PartPose.offsetAndRotation(9.0F, -35.0F, 13.5F, -0.16F, -0.4F, -0.12F)
      );
      canopy.addOrReplaceChild(
         "foliage_crown_main",
         CubeListBuilder.create().texOffs(0, 64).addBox(-7.0F, -3.5F, -6.0F, 14.0F, 7.0F, 12.0F),
         PartPose.offsetAndRotation(0.0F, -40.5F, 4.5F, 0.08F, 0.55F, -0.06F)
      );
      canopy.addOrReplaceChild(
         "foliage_crown_cap",
         CubeListBuilder.create().texOffs(42, 64).addBox(-4.5F, -3.0F, -4.0F, 9.0F, 6.0F, 8.0F),
         PartPose.offsetAndRotation(0.4F, -46.2F, 4.2F, -0.08F, -0.35F, 0.06F)
      );
      canopy.addOrReplaceChild(
         "hanging_ruby_1",
         CubeListBuilder.create().texOffs(84, 68).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F),
         PartPose.offsetAndRotation(22.5F, -21.0F, -10.5F, 0.06F, 0.45F, -0.04F)
      );
      canopy.addOrReplaceChild(
         "hanging_ruby_2",
         CubeListBuilder.create().texOffs(98, 68).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F),
         PartPose.offsetAndRotation(-21.5F, -20.5F, -9.8F, -0.05F, -0.4F, 0.06F)
      );
      canopy.addOrReplaceChild(
         "hanging_ruby_3",
         CubeListBuilder.create().texOffs(84, 68).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F),
         PartPose.offsetAndRotation(19.5F, -21.5F, 18.5F, -0.04F, 0.35F, 0.05F)
      );
      canopy.addOrReplaceChild(
         "hanging_ruby_4",
         CubeListBuilder.create().texOffs(98, 68).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 9.0F, 4.0F),
         PartPose.offsetAndRotation(-19.5F, -22.0F, 18.0F, 0.05F, -0.3F, -0.05F)
      );
      canopy.addOrReplaceChild(
         "hanging_ruby_5",
         CubeListBuilder.create().texOffs(84, 86).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F),
         PartPose.offsetAndRotation(-28.0F, -18.0F, 5.0F, 0.02F, 0.65F, 0.08F)
      );
      canopy.addOrReplaceChild(
         "hanging_ruby_6",
         CubeListBuilder.create().texOffs(84, 86).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F),
         PartPose.offsetAndRotation(28.0F, -18.0F, 5.2F, -0.02F, -0.65F, -0.08F)
      );
      canopy.addOrReplaceChild(
         "hanging_ruby_7",
         CubeListBuilder.create().texOffs(84, 68).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F),
         PartPose.offsetAndRotation(1.0F, -23.0F, -15.5F, -0.08F, 0.2F, 0.02F)
      );
      canopy.addOrReplaceChild(
         "hanging_ruby_8",
         CubeListBuilder.create().texOffs(84, 68).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F),
         PartPose.offsetAndRotation(-1.0F, -23.5F, 22.0F, 0.08F, -0.2F, -0.02F)
      );
      return LayerDefinition.create(data, 128, 128);
   }

   public RenderType getRenderLayer() {
      return RenderTypes.entityTranslucent(TEXTURE);
   }

   public void render(PoseStack matrices, VertexConsumer vertices, int light, int overlay, int color, float growthProgress, float alpha) {
      float progress = clamp01(growthProgress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.002F)) {
         if (this.trunkMesh != null && this.crownMesh != null) {
            this.renderTrue3d(matrices, vertices, light, overlay, color, progress, effectiveAlpha);
         } else {
            matrices.pushPose();
            matrices.translate(0.0F, 1.5F, 0.0F);
            matrices.scale(1.8F, 1.8F, 1.8F);
            matrices.translate(0.0F, -1.5F, 0.0F);
            float rootScale = Easing.EASE_OUT_BACK.apply(clamp01(progress / 0.24F));
            float trunkScale = Easing.EASE_OUT_CUBIC.apply(clamp01((progress - 0.1F) / 0.32F));
            float canopyScale = Easing.EASE_OUT_BACK.apply(clamp01((progress - 0.26F) / 0.3F));
            if (rootScale > 0.01F) {
               renderScaledGroup(this.rootsGroup, 24.0F, 0.45F + 0.55F * rootScale, rootScale, matrices, vertices, light, overlay, color);
            }

            if (trunkScale > 0.01F) {
               renderScaledGroup(this.trunkGroup, 24.0F, 0.65F + 0.35F * trunkScale, trunkScale, matrices, vertices, light, overlay, color);
            }

            if (canopyScale > 0.01F) {
               int block = Math.max(light & 0xFF, 200);
               int sky = Math.max(light >>> 16 & 0xFF, 200);
               int canopyLight = sky << 16 | block;
               renderScaledGroup(this.canopyGroup, -22.0F, canopyScale, canopyScale, matrices, vertices, canopyLight, overlay, color);
            }

            matrices.popPose();
            this.renderEmissiveVfx(matrices, vertices, progress, effectiveAlpha);
         }
      }
   }

   private void renderTrue3d(PoseStack matrices, VertexConsumer vertices, int light, int overlay, int color, float progress, float alpha) {
      float trunkEmerge = Easing.EASE_OUT_CUBIC.apply(Math.min(1.0F, progress / 0.32F));
      float crownUnfurl = Easing.EASE_OUT_BACK.apply(clamp01((progress - 0.18F) / 0.38F));
      int renderLight = Math.max(light, 4194368);
      int tint = ARGB.color(toAlphaByte(alpha), 255, 255, 255);
      matrices.pushPose();
      matrices.translate(0.0F, 1.501F, 0.0F);
      float treeScale = 2.3F;
      matrices.scale(treeScale / 16.0F, -treeScale / 16.0F, treeScale / 16.0F);
      if (this.trunkMesh != null && trunkEmerge > 0.005F) {
         matrices.pushPose();
         float trunkScaleXZ = 0.45F + 0.55F * trunkEmerge;
         matrices.scale(trunkScaleXZ, trunkEmerge, trunkScaleXZ);
         this.trunkMesh.render(matrices.last(), vertices, renderLight, overlay, tint);
         matrices.popPose();
      }

      if (this.crownMesh != null && crownUnfurl > 0.005F) {
         matrices.pushPose();
         float swayYaw = (float)Math.sin(progress * Math.PI * 2.2) * 4.2F;
         float swayPitch = (float)Math.cos(progress * Math.PI * 2.8) * 3.2F;
         float breathe = 1.0F + 0.035F * (float)Math.sin(progress * Math.PI * 4.0);
         float crownBaseY = 27.02F * trunkEmerge;
         matrices.translate(0.0F, crownBaseY, 0.0F);
         matrices.mulPose(Axis.YP.rotationDegrees(swayYaw));
         matrices.mulPose(Axis.XP.rotationDegrees(swayPitch));
         matrices.scale(crownUnfurl * breathe, crownUnfurl * breathe, crownUnfurl * breathe);
         int blockLight = Math.max(light & 0xFF, 192);
         int skyLight = Math.max(light >>> 16 & 0xFF, 192);
         int crownLight = skyLight << 16 | blockLight;
         this.crownMesh.render(matrices.last(), vertices, crownLight, overlay, tint);
         matrices.popPose();
      }

      matrices.popPose();
      this.renderEmissiveVfx(matrices, vertices, progress, alpha);
   }

   private void renderCrimsonBlightSpread(Pose entry, VertexConsumer vertices, float progress, float alpha) {
      float growth = Easing.EASE_OUT_CUBIC.apply(Math.min(1.0F, progress / 0.4F));
      if (!(growth <= 0.01F)) {
         float maxRadius = 160.0F * growth;
         float groundY = 0.25F;
         float pulse = 0.5F + 0.5F * (float)Math.sin(progress * Math.PI * 5.0);
         int ringCount = 8;

         for (int r = 0; r < ringCount; r++) {
            float innerFrac = (float)r / ringCount;
            float outerFrac = (float)(r + 1) / ringCount;
            float rInner = Math.max(2.0F, maxRadius * innerFrac);
            float rOuter = maxRadius * outerFrac;
            float falloff = 1.0F - outerFrac * 0.75F;
            int coreAlpha = toAlphaByte(alpha * falloff * (0.55F + 0.25F * pulse));
            int outerAlpha = toAlphaByte(alpha * falloff * 0.2F);
            int crimsonCore = ARGB.color(coreAlpha, 215, 14, 38);
            int darkBlight = ARGB.color(outerAlpha, 98, 4, 18);
            float rotSpeed = (r % 2 == 0 ? 0.35F : -0.35F) * progress;
            this.emitDoubleSidedRing(entry, vertices, groundY + r * 0.02F, rInner, rOuter, rotSpeed, 24, crimsonCore, darkBlight);
         }

         int tendrilCount = 24;

         for (int i = 0; i < tendrilCount; i++) {
            float seed = (float)i / tendrilCount;
            float baseAngle = seed * (float) (Math.PI * 2) + (float)Math.sin(i * 1.7) * 0.25F;
            float len = maxRadius * (0.75F + 0.25F * (float)Math.cos(seed * 7.0));
            float x0 = (float)Math.cos(baseAngle) * 3.0F;
            float z0 = (float)Math.sin(baseAngle) * 3.0F;
            float x1 = (float)Math.cos(baseAngle) * len;
            float z1 = (float)Math.sin(baseAngle) * len;
            float nx = -(z1 - z0);
            float nz = x1 - x0;
            float nLen = (float)Math.sqrt(nx * nx + nz * nz);
            if (nLen > 1.0E-4) {
               nx = nx / nLen * (1.2F - 0.8F * (len / 160.0F));
               nz = nz / nLen * (1.2F - 0.8F * (len / 160.0F));
            }

            int veinColor = ARGB.color(toAlphaByte(alpha * 0.65F * (1.0F - len / 175.0F)), 255, 30, 60);
            Vector3f p0 = new Vector3f(x0 - nx, groundY + 0.05F, z0 - nz);
            Vector3f p1 = new Vector3f(x0 + nx, groundY + 0.05F, z0 + nz);
            Vector3f p2 = new Vector3f(x1 + nx * 0.4F, groundY + 0.05F, z1 + nz * 0.4F);
            Vector3f p3 = new Vector3f(x1 - nx * 0.4F, groundY + 0.05F, z1 - nz * 0.4F);
            Vector3f norm = new Vector3f(0.0F, 1.0F, 0.0F);
            this.emitQuadWithNormal(entry, vertices, p0, p1, p2, p3, norm, 0.65625F, 0.03125F, 0.96875F, 0.46875F, veinColor, veinColor, veinColor, veinColor);
            this.emitQuadWithNormal(
               entry,
               vertices,
               p3,
               p2,
               p1,
               p0,
               new Vector3f(0.0F, -1.0F, 0.0F),
               0.65625F,
               0.03125F,
               0.96875F,
               0.46875F,
               veinColor,
               veinColor,
               veinColor,
               veinColor
            );
         }
      }
   }

   private static void renderScaledGroup(
      ModelPart group, float pivotYUnits, float xzScale, float yScale, PoseStack matrices, VertexConsumer vertices, int light, int overlay, int color
   ) {
      float pivotYBlocks = pivotYUnits / 16.0F;
      matrices.pushPose();
      matrices.translate(0.0F, pivotYBlocks, 0.0F);
      matrices.scale(xzScale, yScale, xzScale);
      matrices.translate(0.0F, -pivotYBlocks, 0.0F);
      group.render(matrices, vertices, light, overlay, color);
      matrices.popPose();
   }

   private void renderEmissiveVfx(PoseStack matrices, VertexConsumer vertices, float progress, float alpha) {
      Pose entry = matrices.last();
      float crystalScale = Easing.EASE_OUT_BACK.apply(clamp01((progress - 0.2F) / 0.32F));
      if (crystalScale > 0.01F) {
         this.renderCrystalSpikes(entry, vertices, crystalScale, alpha);
      }

      float runeAppear = Easing.EASE_OUT_CUBIC.apply(clamp01(progress / 0.18F));
      if (runeAppear > 0.01F) {
         this.renderGroundRuneRing(entry, vertices, progress, runeAppear * alpha * 0.48F);
      }

      if (progress >= 0.22F && progress <= 0.8F) {
         float waveT = clamp01((progress - 0.22F) / 0.56F);
         this.renderGaiaShockwave(entry, vertices, waveT, alpha * 0.45F);
      }

      if (progress >= 0.16F) {
         float shardPhase = clamp01((progress - 0.16F) / 0.84F);
         float shardFade = progress < 0.28F ? (progress - 0.16F) / 0.12F : (progress > 0.88F ? clamp01((1.0F - progress) / 0.12F) : 1.0F);
         if (shardFade > 0.01F) {
            this.renderSpiralingShards(entry, vertices, shardPhase, alpha * shardFade * 0.72F);
         }
      }
   }

   private void renderCrystalSpikes(Pose entry, VertexConsumer vertices, float crystalScale, float alpha) {
      int a = toAlphaByte(alpha * 0.85F);
      this.emitCrystalSpike(entry, vertices, 0.78F, 1.46F, -0.68F, 0.65F, -0.74F, -0.55F, 0.96F * crystalScale, 0.145F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -0.78F, 1.46F, -0.64F, -0.65F, -0.76F, -0.5F, 0.92F * crystalScale, 0.145F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, 0.72F, 1.45F, 0.74F, 0.58F, -0.72F, 0.62F, 0.88F * crystalScale, 0.14F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -0.72F, 1.45F, 0.74F, -0.58F, -0.7F, 0.62F, 0.86F * crystalScale, 0.14F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, 1.15F, 1.46F, 0.1F, 0.85F, -0.52F, 0.08F, 0.78F * crystalScale, 0.125F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -1.15F, 1.46F, 0.1F, -0.85F, -0.52F, -0.08F, 0.78F * crystalScale, 0.125F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, 0.42F, 0.35F, -0.02F, 0.84F, -0.46F, -0.22F, 0.76F * crystalScale, 0.125F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -0.42F, 0.2F, -0.06F, -0.84F, -0.48F, 0.18F, 0.76F * crystalScale, 0.125F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, 0.34F, -0.65F, 0.22F, 0.64F, -0.58F, 0.42F, 0.7F * crystalScale, 0.115F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -0.34F, -0.78F, 0.2F, -0.64F, -0.56F, 0.42F, 0.7F * crystalScale, 0.115F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, 1.38F, -2.75F, -1.02F, 0.62F, -0.72F, -0.34F, 0.94F * crystalScale, 0.14F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -1.38F, -2.75F, -1.0F, -0.62F, -0.72F, -0.34F, 0.94F * crystalScale, 0.14F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, 1.28F, -2.85F, 0.92F, 0.56F, -0.74F, 0.46F, 0.9F * crystalScale, 0.135F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -1.28F, -2.85F, 0.9F, -0.56F, -0.74F, 0.46F, 0.9F * crystalScale, 0.135F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -1.78F, -2.65F, 0.02F, -0.82F, -0.56F, 0.08F, 0.88F * crystalScale, 0.13F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, 1.78F, -2.65F, 0.02F, 0.82F, -0.56F, -0.08F, 0.88F * crystalScale, 0.13F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, 0.04F, -2.95F, -1.32F, 0.04F, -0.76F, -0.64F, 0.84F * crystalScale, 0.13F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -0.04F, -3.0F, 1.12F, -0.04F, -0.74F, 0.66F, 0.84F * crystalScale, 0.13F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, 0.24F, -3.85F, -0.14F, 0.28F, -0.94F, -0.22F, 1.08F * crystalScale, 0.16F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -0.2F, -3.92F, 0.08F, -0.24F, -0.95F, 0.18F, 1.15F * crystalScale, 0.17F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, 0.85F, -3.55F, -0.26F, 0.56F, -0.8F, -0.18F, 0.88F * crystalScale, 0.13F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -0.85F, -3.55F, 0.26F, -0.56F, -0.8F, 0.22F, 0.88F * crystalScale, 0.13F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, 0.54F, -3.52F, 0.56F, 0.36F, -0.82F, 0.44F, 0.82F * crystalScale, 0.12F * crystalScale, a);
      this.emitCrystalSpike(entry, vertices, -0.52F, -3.56F, -0.68F, -0.34F, -0.84F, -0.42F, 0.82F * crystalScale, 0.12F * crystalScale, a);
   }

   private void emitCrystalSpike(
      Pose entry, VertexConsumer vertices, float bx, float by, float bz, float dirX, float dirY, float dirZ, float length, float radius, int alphaByte
   ) {
      if (!(length <= 0.005F) && !(radius <= 0.002F) && alphaByte > 1) {
         Vector3f axis = new Vector3f(dirX, dirY, dirZ).normalize();
         Vector3f ref = Math.abs(axis.y) < 0.85F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F);
         Vector3f u = new Vector3f(axis).cross(ref).normalize();
         Vector3f v = new Vector3f(axis).cross(u).normalize();
         if (new Vector3f(u).cross(v).dot(axis) < 0.0F) {
            v.negate();
         }

         u.mul(radius);
         v.mul(radius);
         Vector3f base = new Vector3f(bx, by, bz);
         Vector3f tip = new Vector3f(axis).mul(length).add(base);
         Vector3f b0 = new Vector3f(base).add(u).add(v);
         Vector3f b1 = new Vector3f(base).sub(u).add(v);
         Vector3f b2 = new Vector3f(base).sub(u).sub(v);
         Vector3f b3 = new Vector3f(base).add(u).sub(v);
         int baseCol = ARGB.color(alphaByte, 175, 16, 46);
         int midCol = ARGB.color(alphaByte, 246, 38, 76);
         int tipCol = ARGB.color(alphaByte, 255, 206, 220);
         this.emitLitTriangleQuad(entry, vertices, b0, b1, tip, baseCol, midCol, tipCol);
         this.emitLitTriangleQuad(entry, vertices, b1, b2, tip, midCol, baseCol, tipCol);
         this.emitLitTriangleQuad(entry, vertices, b2, b3, tip, baseCol, midCol, tipCol);
         this.emitLitTriangleQuad(entry, vertices, b3, b0, tip, midCol, baseCol, tipCol);
         Vector3f baseNormal = new Vector3f(axis).negate();
         this.emitQuadWithNormal(entry, vertices, b3, b2, b1, b0, baseNormal, 0.65625F, 0.46875F, 0.96875F, 0.03125F, baseCol, baseCol, baseCol, baseCol);
      }
   }

   private void renderGroundRuneRing(Pose entry, VertexConsumer vertices, float progress, float alpha) {
      int segments = 16;
      float y = 1.490625F;
      float pulse = 0.96F + 0.04F * (float)Math.sin(progress * 14.0F);
      float innerRadius = 1.28F * pulse;
      float outerRadius = 1.66F * pulse;
      float spin = progress * 1.4F;
      int innerCol = ARGB.color(toAlphaByte(alpha * 0.85F), 255, 86, 118);
      int outerCol = ARGB.color(toAlphaByte(alpha * 0.38F), 205, 18, 52);
      this.emitDoubleSidedRing(entry, vertices, y, innerRadius, outerRadius, spin, segments, innerCol, outerCol);
      int starSegments = 8;
      float starInner = 0.48F;
      float starOuter = 1.12F * pulse;
      int starColA = ARGB.color(toAlphaByte(alpha * 0.78F), 255, 152, 174);
      int starColB = ARGB.color(toAlphaByte(alpha * 0.26F), 228, 22, 60);
      this.emitDoubleSidedRing(entry, vertices, y - 0.004F, starInner, starOuter, -spin * 1.35F, starSegments, starColA, starColB);
   }

   private void renderGaiaShockwave(Pose entry, VertexConsumer vertices, float waveT, float alpha) {
      int segments = 24;
      float y = 1.4875F;
      float easedRadius = Easing.EASE_OUT_CUBIC.apply(waveT);
      float outerRadius = 0.45F + 3.7499998F * easedRadius;
      float bandWidth = 0.34F + 0.26F * (1.0F - waveT);
      float innerRadius = Math.max(0.08F, outerRadius - bandWidth);
      float fade = (float)Math.sin(waveT * Math.PI);
      float waveAlpha = alpha * fade * 0.88F;
      if (!(waveAlpha <= 0.01F)) {
         int trailingCol = ARGB.color(toAlphaByte(waveAlpha * 0.14F), 205, 22, 56);
         int crestCol = ARGB.color(toAlphaByte(waveAlpha), 255, 128, 155);
         this.emitDoubleSidedRing(entry, vertices, y, innerRadius, outerRadius, waveT * 0.9F, segments, trailingCol, crestCol);
      }
   }

   private void emitDoubleSidedRing(
      Pose entry, VertexConsumer vertices, float y, float innerR, float outerR, float angleOffset, int segments, int innerCol, int outerCol
   ) {
      Vector3f upNormal = new Vector3f(0.0F, -1.0F, 0.0F);
      Vector3f downNormal = new Vector3f(0.0F, 1.0F, 0.0F);

      for (int i = 0; i < segments; i++) {
         float a0 = angleOffset + (float) (Math.PI * 2) * i / segments;
         float a1 = angleOffset + (float) (Math.PI * 2) * (i + 1) / segments;
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         Vector3f in0 = new Vector3f(c0 * innerR, y, s0 * innerR);
         Vector3f out0 = new Vector3f(c0 * outerR, y, s0 * outerR);
         Vector3f out1 = new Vector3f(c1 * outerR, y, s1 * outerR);
         Vector3f in1 = new Vector3f(c1 * innerR, y, s1 * innerR);
         this.emitQuadWithNormal(
            entry, vertices, in0, out0, out1, in1, upNormal, 0.65625F, 0.46875F, 0.96875F, 0.046875F, innerCol, outerCol, outerCol, innerCol
         );
         this.emitQuadWithNormal(
            entry, vertices, in1, out1, out0, in0, downNormal, 0.65625F, 0.46875F, 0.96875F, 0.046875F, innerCol, outerCol, outerCol, innerCol
         );
      }
   }

   private void renderSpiralingShards(Pose entry, VertexConsumer vertices, float phase, float alpha) {
      int shardCount = 18;

      for (int i = 0; i < shardCount; i++) {
         float seedFrac = (float)i / shardCount;
         float orbitFrac = (phase * 1.35F + seedFrac) % 1.0F;
         float angle = orbitFrac * (float) (Math.PI * 2) * 2.1F + seedFrac * (float) (Math.PI * 2);
         float height = 1.45F - orbitFrac * 5.7F;
         float radius = 1.2F + 0.65F * (float)Math.sin(orbitFrac * Math.PI);
         float sx = (float)Math.cos(angle) * radius;
         float sz = (float)Math.sin(angle) * radius;
         float heightAlpha = (float)Math.sin(orbitFrac * Math.PI);
         float localAlpha = alpha * Math.max(0.18F, heightAlpha);
         float shardScale = i % 2 == 0 ? 0.135F : 0.105F;
         this.emitDiamondShard(entry, vertices, sx, height, sz, shardScale, angle * 1.6F, localAlpha);
      }
   }

   private void emitDiamondShard(Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float size, float spinAngle, float alpha) {
      int a = toAlphaByte(alpha * 0.96F);
      if (a > 1) {
         float cos = (float)Math.cos(spinAngle) * size * 0.55F;
         float sin = (float)Math.sin(spinAngle) * size * 0.55F;
         Vector3f top = new Vector3f(cx, cy - size * 1.25F, cz);
         Vector3f bottom = new Vector3f(cx, cy + size * 1.25F, cz);
         Vector3f r0 = new Vector3f(cx + cos, cy, cz + sin);
         Vector3f r1 = new Vector3f(cx - sin, cy, cz + cos);
         Vector3f r2 = new Vector3f(cx - cos, cy, cz - sin);
         Vector3f r3 = new Vector3f(cx + sin, cy, cz - cos);
         int tipCol = ARGB.color(a, 255, 208, 220);
         int rimCol = ARGB.color(a, 242, 36, 76);
         int botCol = ARGB.color(a, 152, 12, 38);
         this.emitLitTriangleQuad(entry, vertices, r0, r1, top, rimCol, rimCol, tipCol);
         this.emitLitTriangleQuad(entry, vertices, r1, r2, top, rimCol, rimCol, tipCol);
         this.emitLitTriangleQuad(entry, vertices, r2, r3, top, rimCol, rimCol, tipCol);
         this.emitLitTriangleQuad(entry, vertices, r3, r0, top, rimCol, rimCol, tipCol);
         this.emitLitTriangleQuad(entry, vertices, r1, r0, bottom, rimCol, rimCol, botCol);
         this.emitLitTriangleQuad(entry, vertices, r2, r1, bottom, rimCol, rimCol, botCol);
         this.emitLitTriangleQuad(entry, vertices, r3, r2, bottom, rimCol, rimCol, botCol);
         this.emitLitTriangleQuad(entry, vertices, r0, r3, bottom, rimCol, rimCol, botCol);
      }
   }

   private void emitLitTriangleQuad(Pose entry, VertexConsumer vertices, Vector3f p0, Vector3f p1, Vector3f tip, int c0, int c1, int cTip) {
      Vector3f e1 = new Vector3f(p1).sub(p0);
      Vector3f e2 = new Vector3f(tip).sub(p0);
      Vector3f normal = e1.cross(e2);
      if (!(normal.lengthSquared() < 1.0E-8F)) {
         normal.normalize();
         this.emitQuadWithNormal(entry, vertices, p0, p1, tip, tip, normal, 0.65625F, 0.46875F, 0.96875F, 0.046875F, c0, c1, cTip, cTip);
      }
   }

   private void emitQuadWithNormal(
      Pose entry,
      VertexConsumer vertices,
      Vector3f p0,
      Vector3f p1,
      Vector3f p2,
      Vector3f p3,
      Vector3f normal,
      float u0,
      float v0,
      float u1,
      float v1,
      int c0,
      int c1,
      int c2,
      int c3
   ) {
      putVertex(entry, vertices, p0, u0, v0, c0, normal);
      putVertex(entry, vertices, p1, u1, v0, c1, normal);
      putVertex(entry, vertices, p2, u1, v1, c2, normal);
      putVertex(entry, vertices, p3, u0, v1, c3, normal);
   }

   private static void putVertex(Pose entry, VertexConsumer vertices, Vector3f pos, float u, float v, int argb, Vector3f normal) {
      vertices.addVertex(entry, pos.x, pos.y, pos.z)
         .setColor(ARGB.red(argb), ARGB.green(argb), ARGB.blue(argb), ARGB.alpha(argb))
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(entry, normal.x, normal.y, normal.z);
   }

   private static float clamp01(float value) {
      return Math.max(0.0F, Math.min(1.0F, Float.isFinite(value) ? value : 0.0F));
   }

   private static int toAlphaByte(float alpha) {
      return Math.max(0, Math.min(255, Math.round(clamp01(alpha) * 255.0F)));
   }
}
