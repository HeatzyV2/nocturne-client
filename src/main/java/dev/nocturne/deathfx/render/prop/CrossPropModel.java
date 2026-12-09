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

public final class CrossPropModel {
   public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/cross.png");
   private final ModelPart root = createModelData().bakeRoot();

   public static LayerDefinition createModelData() {
      MeshDefinition data = new MeshDefinition();
      PartDefinition root = data.getRoot();
      root.addOrReplaceChild("vertical_beam", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -18.0F, -2.0F, 4.0F, 42.0F, 4.0F), PartPose.ZERO);
      root.addOrReplaceChild("left_crossbar", CubeListBuilder.create().texOffs(16, 0).addBox(-16.0F, -9.0F, -2.0F, 15.0F, 4.0F, 4.0F), PartPose.ZERO);
      root.addOrReplaceChild("right_crossbar", CubeListBuilder.create().texOffs(16, 9).addBox(1.0F, -9.0F, -2.0F, 15.0F, 4.0F, 4.0F), PartPose.ZERO);
      root.addOrReplaceChild("base_plinth", CubeListBuilder.create().texOffs(16, 18).addBox(-5.0F, 20.0F, -4.0F, 10.0F, 4.0F, 8.0F), PartPose.ZERO);
      root.addOrReplaceChild("iron_bracket", CubeListBuilder.create().texOffs(16, 31).addBox(-2.5F, -9.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
      return LayerDefinition.create(data, 64, 64);
   }

   public RenderType getRenderLayer() {
      return RenderTypes.entityTranslucent(TEXTURE);
   }

   public void render(PoseStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
      this.root.render(matrices, vertices, light, overlay, color);
   }
}
