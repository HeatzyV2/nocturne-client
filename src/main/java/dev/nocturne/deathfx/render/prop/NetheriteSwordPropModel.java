package dev.nocturne.deathfx.render.prop;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

public final class NetheriteSwordPropModel {
   public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/netherite_sword.png");
   private final ModelPart root = createModelData().bakeRoot();

   public static LayerDefinition createModelData() {
      MeshDefinition data = new MeshDefinition();
      PartDefinition root = data.getRoot();
      root.addOrReplaceChild("blade_core", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, -17.5F, -0.6F, 3.0F, 16.0F, 1.2F), PartPose.ZERO);
      root.addOrReplaceChild("blade_fuller", CubeListBuilder.create().texOffs(10, 0).addBox(-0.5F, -16.5F, -0.85F, 1.0F, 13.0F, 1.7F), PartPose.ZERO);
      root.addOrReplaceChild("tip_shoulder", CubeListBuilder.create().texOffs(18, 0).addBox(-1.0F, -1.5F, -0.5F, 2.0F, 3.0F, 1.0F), PartPose.ZERO);
      root.addOrReplaceChild("tip_point", CubeListBuilder.create().texOffs(26, 0).addBox(-0.5F, 1.5F, -0.5F, 1.0F, 2.0F, 1.0F), PartPose.ZERO);
      root.addOrReplaceChild("blade_collar", CubeListBuilder.create().texOffs(18, 6).addBox(-2.0F, -17.5F, -1.0F, 4.0F, 2.0F, 2.0F), PartPose.ZERO);
      root.addOrReplaceChild("guard_center", CubeListBuilder.create().texOffs(0, 20).addBox(-4.5F, -19.5F, -1.25F, 9.0F, 2.0F, 2.5F), PartPose.ZERO);
      root.addOrReplaceChild("guard_tip_left", CubeListBuilder.create().texOffs(26, 20).addBox(-5.5F, -18.5F, -1.0F, 1.0F, 2.0F, 2.0F), PartPose.ZERO);
      root.addOrReplaceChild("guard_tip_right", CubeListBuilder.create().texOffs(26, 20).addBox(4.5F, -18.5F, -1.0F, 1.0F, 2.0F, 2.0F), PartPose.ZERO);
      root.addOrReplaceChild("grip", CubeListBuilder.create().texOffs(0, 28).addBox(-1.0F, -24.5F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.ZERO);
      root.addOrReplaceChild("pommel", CubeListBuilder.create().texOffs(10, 28).addBox(-2.0F, -27.0F, -1.5F, 4.0F, 2.5F, 3.0F), PartPose.ZERO);
      return LayerDefinition.create(data, 64, 64);
   }

   public RenderType getRenderLayer() {
      return RenderTypes.entityTranslucent(TEXTURE);
   }

   public void render(PoseStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
      this.root.render(matrices, vertices, light, overlay, color);
   }
}
