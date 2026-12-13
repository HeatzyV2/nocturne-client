package dev.nocturne.client.emote.dance;

import dev.nocturne.client.mixin.EmoteModelPartAccessor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.core.Direction;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BendableEmoteRig {
   private final HumanoidModel<?> model;
   private final List<Joint> joints = new ArrayList();
   private final Quaternionf[] rotations = new Quaternionf[10];
   private final Quaternionf next = new Quaternionf();
   private final Quaternionf blend = new Quaternionf();
   private final Quaternionf relative = new Quaternionf();
   private final Vector3f angles = new Vector3f();
   private final Vector3f offset = new Vector3f();
   private boolean active;

   public BendableEmoteRig(HumanoidModel<?> model) {
      this.model = model;

      for(int i = 0; i < this.rotations.length; ++i) {
         this.rotations[i] = new Quaternionf();
      }

      this.attach(model.rightArm, 4.0F, 2);
      this.attach(model.leftArm, 4.0F, 4);
      this.attach(model.rightLeg, 6.0F, 6);
      this.attach(model.leftLeg, 6.0F, 8);
   }

   private void attach(ModelPart part, float hinge, int rotation) {
      EmoteModelPartAccessor access = (EmoteModelPartAccessor)(Object)part;

      for(String overlay : new String[]{"right_sleeve", "left_sleeve", "right_pants", "left_pants"}) {
         if (part.hasChild(overlay)) {
            this.attach(part.getChild(overlay), hinge, rotation);
         }
      }

      if (!access.nocturne$emoteCubes().isEmpty()) {
         List<ModelPart.Cube> upper = new ArrayList();
         List<ModelPart.Cube> lower = new ArrayList();

         for(ModelPart.Cube cube : access.nocturne$emoteCubes()) {
            upper.add(half(cube, hinge, false));
            lower.add(half(cube, hinge, true));
         }

         ModelPart top = new ModelPart(upper, new HashMap());
         ModelPart bottom = new ModelPart(lower, new HashMap());
         bottom.setInitialPose(PartPose.offset(0.0F, hinge, 0.0F));
         bottom.resetPose();
         top.visible = bottom.visible = false;
         HashMap<String, ModelPart> children = new HashMap(access.nocturne$emoteChildren());
         children.put("sixsevenclient_upper", top);
         children.put("sixsevenclient_lower", bottom);
         access.nocturne$emoteChildren(children);
         this.joints.add(new Joint(part, top, bottom, rotation));
      }
   }

   public void restore() {
      if (this.active) {
         for(Joint joint : this.joints) {
            joint.parent.skipDraw = joint.previousSkipDraw;
            joint.upper.visible = joint.lower.visible = false;
         }

         this.active = false;
      }
   }

   public void apply(float[] a, float[] b, float fraction, float mix) {
      for(int i = 0; i < this.rotations.length; ++i) {
         int c = 3 + i * 4;
         this.rotations[i].set(a[c], a[c + 1], a[c + 2], a[c + 3]);
         this.next.set(b[c], b[c + 1], b[c + 2], b[c + 3]);
         this.rotations[i].slerp(this.next, fraction);
      }

      ModelPart var10000 = this.model.root();
      var10000.x += lerp(a[0], b[0], fraction) * mix;
      var10000 = this.model.root();
      var10000.y += lerp(a[1], b[1], fraction) * mix;
      var10000 = this.model.root();
      var10000.z += lerp(a[2], b[2], fraction) * mix;
      this.pose(this.model.body, this.rotations[0], mix);
      this.offset.set(0.0F, -12.0F, 0.0F).rotate(this.rotations[0]);
      var10000 = this.model.body;
      var10000.x += this.offset.x * mix;
      var10000 = this.model.body;
      var10000.y += (12.0F + this.offset.y) * mix;
      var10000 = this.model.body;
      var10000.z += this.offset.z * mix;
      var10000 = this.model.head;
      var10000.x += this.offset.x * mix;
      var10000 = this.model.head;
      var10000.y += (12.0F + this.offset.y) * mix;
      var10000 = this.model.head;
      var10000.z += this.offset.z * mix;
      this.pose(this.model.head, this.rotations[1], mix);
      this.shoulder(this.model.rightArm, -5.0F, mix);
      this.shoulder(this.model.leftArm, 5.0F, mix);
      this.pose(this.model.rightArm, this.rotations[2], mix);
      this.pose(this.model.leftArm, this.rotations[4], mix);
      this.pose(this.model.rightLeg, this.rotations[6], mix);
      this.pose(this.model.leftLeg, this.rotations[8], mix);

      for(Joint joint : this.joints) {
         if (!this.active) {
            joint.previousSkipDraw = joint.parent.skipDraw;
         }

         joint.parent.skipDraw = true;
         joint.upper.visible = joint.lower.visible = true;
         joint.lower.resetPose();
         this.relative.set(this.rotations[joint.rotation]).conjugate().mul(this.rotations[joint.rotation + 1]);
         this.pose(joint.lower, this.relative, mix);
      }

      this.active = true;
   }

   private void shoulder(ModelPart arm, float side, float mix) {
      this.offset.set(side, -10.0F, 0.0F).rotate(this.rotations[0]);
      arm.x += (this.offset.x - side) * mix;
      arm.y += (12.0F + this.offset.y - 2.0F) * mix;
      arm.z += this.offset.z * mix;
   }

   private void pose(ModelPart part, Quaternionf target, float mix) {
      this.blend.rotationZYX(part.zRot, part.yRot, part.xRot).slerp(target, mix);
      this.blend.getEulerAnglesZYX(this.angles);
      part.setRotation(this.angles.x, this.angles.y, this.angles.z);
   }

   private static float lerp(float a, float b, float k) {
      return a + (b - a) * k;
   }

   public void translateHand(HumanoidArm arm, PoseStack poses) {
      if (this.active) {
         ModelPart part = arm == HumanoidArm.RIGHT ? this.model.rightArm : this.model.leftArm;

         for(Joint joint : this.joints) {
            if (joint.parent == part) {
               poses.translate(0.0F, joint.lower.y / 16.0F, 0.0F);
               poses.mulPose(this.blend.rotationZYX(joint.lower.zRot, joint.lower.yRot, joint.lower.xRot));
               poses.translate(0.0F, -joint.lower.y / 16.0F, 0.0F);
               break;
            }
         }

      }
   }

   private static ModelPart.Cube half(ModelPart.Cube source, float hinge, boolean lower) {
      ModelPart.Cube cube = new EmoteSkinCube(0, 0, source.minX, lower ? 0.0F : source.minY, source.minZ, source.maxX - source.minX, lower ? source.maxY - hinge : hinge - source.minY, source.maxZ - source.minZ, 0.0F, 0.0F, 0.0F, false, 64.0F, 64.0F, Set.of(Direction.values()));

      for(int i = 0; i < source.polygons.length; ++i) {
         ModelPart.Polygon polygon = source.polygons[i];
         if (polygon == null) {
            cube.polygons[i] = null;
         } else {
            ModelPart.Vertex[] original = polygon.vertices();
            ModelPart.Vertex[] vertices = new ModelPart.Vertex[original.length];

            for(int j = 0; j < original.length; ++j) {
               ModelPart.Vertex v = original[j];
               float y = lower ? Math.max(v.y(), hinge) : Math.min(v.y(), hinge);
               float u = v.u();
               float textureV = v.v();
               if (y != v.y()) {
                  for(ModelPart.Vertex other : original) {
                     if (Math.abs(other.y() - v.y()) > 1.0E-4F && Math.abs(other.x() - v.x()) < 1.0E-4F && Math.abs(other.z() - v.z()) < 1.0E-4F) {
                        float fraction = (y - v.y()) / (other.y() - v.y());
                        u = lerp(v.u(), other.u(), fraction);
                        textureV = lerp(v.v(), other.v(), fraction);
                        break;
                     }
                  }
               }

               vertices[j] = new ModelPart.Vertex(v.x(), y - (lower ? hinge : 0.0F), v.z(), u, textureV);
            }

            cube.polygons[i] = new ModelPart.Polygon(vertices, polygon.normal());
         }
      }

      return cube;
   }

   private static final class Joint {
      final ModelPart parent;
      final ModelPart upper;
      final ModelPart lower;
      final int rotation;
      boolean previousSkipDraw;

      Joint(ModelPart parent, ModelPart upper, ModelPart lower, int rotation) {
         this.parent = parent;
         this.upper = upper;
         this.lower = lower;
         this.rotation = rotation;
      }
   }
}
