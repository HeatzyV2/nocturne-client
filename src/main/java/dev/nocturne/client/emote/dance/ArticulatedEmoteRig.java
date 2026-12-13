package dev.nocturne.client.emote.dance;

import dev.nocturne.client.mixin.EmoteModelPartAccessor;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.core.Direction;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import com.mojang.math.Axis;

public final class ArticulatedEmoteRig {
   public static final String UPPER = "nocturne_emote_upper";
   public static final String LOWER = "nocturne_emote_lower";
   private static final Map<HumanoidModel<?>, ArticulatedEmoteRig> RIGS = new WeakHashMap();
   private final Limb rightArm;
   private final Limb leftArm;
   private final Limb rightLeg;
   private final Limb leftLeg;

   private ArticulatedEmoteRig(HumanoidModel<?> model) {
      this.rightArm = new Limb(model.rightArm, 4.0F);
      this.leftArm = new Limb(model.leftArm, 4.0F);
      this.rightLeg = new Limb(model.rightLeg, 6.0F);
      this.leftLeg = new Limb(model.leftLeg, 6.0F);
   }

   public static void bend(HumanoidModel<?> model, float rightElbow, float leftElbow, float rightKnee, float leftKnee) {
      bend(model, rightElbow, leftElbow, rightKnee, leftKnee, 0.0F, 0.0F);
   }

   public static void bend(HumanoidModel<?> model, float rightElbow, float leftElbow, float rightKnee, float leftKnee, float rightRoll, float leftRoll) {
      ArticulatedEmoteRig rig = (ArticulatedEmoteRig)RIGS.computeIfAbsent(model, ArticulatedEmoteRig::new);
      rig.rightArm.bend(rightElbow, rightRoll);
      rig.leftArm.bend(leftElbow, leftRoll);
      rig.rightLeg.bend(rightKnee, 0.0F);
      rig.leftLeg.bend(leftKnee, 0.0F);
   }

   public static void showLGesture(HumanoidModel<?> model, boolean visible) {
      if (model instanceof PlayerModel) {
         ArticulatedEmoteRig rig = (ArticulatedEmoteRig)RIGS.get(model);
         if (rig != null) {
            rig.rightArm.showGesture(visible);
         }
      }
   }

   public static void reset(HumanoidModel<?> model) {
      ArticulatedEmoteRig rig = (ArticulatedEmoteRig)RIGS.get(model);
      if (rig != null) {
         rig.rightArm.reset();
         rig.leftArm.reset();
         rig.rightLeg.reset();
         rig.leftLeg.reset();
      }
   }

   public static void translateHand(HumanoidModel<?> model, HumanoidArm arm, PoseStack stack) {
      ArticulatedEmoteRig rig = (ArticulatedEmoteRig)RIGS.get(model);
      if (rig != null) {
         Limb limb = arm == HumanoidArm.RIGHT ? rig.rightArm : rig.leftArm;
         if (limb.active) {
            stack.translate(0.0F, limb.hinge / 16.0F, 0.0F);
            stack.mulPose(Axis.ZP.rotation(limb.roll));
            stack.mulPose(Axis.XP.rotation(limb.angle));
            stack.translate(0.0F, -limb.hinge / 16.0F, 0.0F);
         }
      }
   }

   private static ModelPart.Cube handUV(ModelPart.Cube cube) {
      for(int i = 0; i < cube.polygons.length; ++i) {
         ModelPart.Polygon face = cube.polygons[i];
         ModelPart.Vertex[] vertices = new ModelPart.Vertex[face.vertices().length];

         for(int j = 0; j < vertices.length; ++j) {
            ModelPart.Vertex v = face.vertices()[j];
            vertices[j] = new ModelPart.Vertex(v.x(), v.y(), v.z(), (44.0F + (v.u() * 64.0F - 44.0F) * 0.35F) / 64.0F, (28.0F + (v.v() * 64.0F - 28.0F) * 0.55F) / 64.0F);
         }

         cube.polygons[i] = new ModelPart.Polygon(vertices, face.normal());
      }

      return cube;
   }

   private static ModelPart.Cube slice(ModelPart.Cube source, float hinge, boolean bottom) {
      float min = Float.POSITIVE_INFINITY;
      float max = Float.NEGATIVE_INFINITY;

      for(ModelPart.Polygon face : source.polygons) {
         for(ModelPart.Vertex vertex : face.vertices()) {
            min = Math.min(min, vertex.y());
            max = Math.max(max, vertex.y());
         }
      }

      if (bottom) {
         if (max <= hinge) {
            return null;
         }
      } else if (min >= hinge) {
         return null;
      }

      float lo = bottom ? Math.max(min, hinge) : min;
      float hi = bottom ? max : Math.min(max, hinge);
      float origin = bottom ? hinge : 0.0F;
      EmoteSkinCube sliced = new EmoteSkinCube(0, 0, source.minX, lo - origin, source.minZ, source.maxX - source.minX, hi - lo, source.maxZ - source.minZ, 0.0F, 0.0F, 0.0F, false, 64.0F, 64.0F, EnumSet.allOf(Direction.class));

      for(int i = 0; i < source.polygons.length; ++i) {
         ModelPart.Polygon face = source.polygons[i];
         ModelPart.Vertex[] vertices = new ModelPart.Vertex[face.vertices().length];

         for(int j = 0; j < vertices.length; ++j) {
            ModelPart.Vertex v = face.vertices()[j];
            float y = Math.clamp(v.y(), lo, hi);
            float u = v.u();
            float texV = v.v();
            if (Math.abs(y - v.y()) > 1.0E-4F && Math.abs(face.normal().y()) < 0.5F) {
               for(ModelPart.Vertex other : face.vertices()) {
                  if (Math.abs(other.x() - v.x()) < 1.0E-4F && Math.abs(other.z() - v.z()) < 1.0E-4F && Math.abs(other.y() - v.y()) > 1.0E-4F) {
                     float t = (y - v.y()) / (other.y() - v.y());
                     u += (other.u() - v.u()) * t;
                     texV += (other.v() - v.v()) * t;
                     break;
                  }
               }
            }

            vertices[j] = new ModelPart.Vertex(v.x(), y - origin, v.z(), u, texV);
         }

         sliced.polygons[i] = new ModelPart.Polygon(vertices, face.normal());
      }

      return sliced;
   }

   private static final class Limb {
      private final ModelPart original;
      private final ModelPart upper;
      private final ModelPart lower;
      private final List<Limb> overlays = new ArrayList();
      private final float hinge;
      private boolean active;
      private boolean previousSkip;
      private float angle;
      private float roll;
      private ModelPart gesture;

      Limb(ModelPart original, float hinge) {
         this.original = original;
         this.hinge = hinge;
         EmoteModelPartAccessor access = (EmoteModelPartAccessor)(Object)original;
         LinkedHashMap<String, ModelPart> children = new LinkedHashMap(access.nocturne$emoteChildren());

         for(Map.Entry<String, ModelPart> entry : children.entrySet()) {
            if (((String)entry.getKey()).endsWith("_sleeve") || ((String)entry.getKey()).endsWith("_pants")) {
               this.overlays.add(new Limb((ModelPart)entry.getValue(), hinge - ((ModelPart)entry.getValue()).y));
            }
         }

         List<ModelPart.Cube> tops = new ArrayList();
         List<ModelPart.Cube> bottoms = new ArrayList();

         for(ModelPart.Cube cube : access.nocturne$emoteCubes()) {
            if (cube.polygons.length != 6) {
               tops.add(cube);
            } else {
               ModelPart.Cube top = ArticulatedEmoteRig.slice(cube, hinge, false);
               ModelPart.Cube bottom = ArticulatedEmoteRig.slice(cube, hinge, true);
               if (top != null) {
                  tops.add(top);
               }

               if (bottom != null) {
                  bottoms.add(bottom);
               }
            }
         }

         this.upper = new ModelPart(tops, Map.of());
         this.lower = new ModelPart(bottoms, Map.of());
         this.lower.y = hinge;
         this.upper.visible = this.lower.visible = false;
         children.put("nocturne_emote_upper", this.upper);
         children.put("nocturne_emote_lower", this.lower);
         access.nocturne$emoteChildren(children);
      }

      void bend(float value, float z) {
         if (!this.active) {
            this.previousSkip = this.original.skipDraw;
         }

         this.active = true;
         this.angle = value;
         this.roll = z;
         this.original.skipDraw = true;
         this.upper.visible = this.lower.visible = !this.previousSkip;
         this.lower.y = this.hinge;
         this.lower.xRot = value;
         this.lower.zRot = z;
         this.overlays.forEach((overlay) -> overlay.bend(value, z));
      }

      void reset() {
         if (this.active) {
            this.original.skipDraw = this.previousSkip;
         }

         this.active = false;
         this.angle = this.roll = 0.0F;
         this.upper.visible = this.lower.visible = false;
         this.lower.xRot = this.lower.zRot = 0.0F;
         if (this.gesture != null) {
            this.gesture.visible = false;
         }

         this.overlays.forEach(Limb::reset);
      }

      void showGesture(boolean visible) {
         if (this.gesture == null) {
            List<ModelPart.Cube> cubes = ((EmoteModelPartAccessor)(Object)this.original).nocturne$emoteCubes();
            if (cubes.isEmpty()) {
               return;
            }

            float wristX = ((ModelPart.Cube)cubes.getFirst()).maxX - 1.0F;
            this.gesture = new ModelPart(List.of(ArticulatedEmoteRig.handUV(new EmoteSkinCube(44, 28, -0.5F, 0.0F, -0.7F, 1.0F, 4.0F, 1.4F, 0.0F, 0.0F, 0.0F, false, 64.0F, 64.0F, EnumSet.allOf(Direction.class))), ArticulatedEmoteRig.handUV(new EmoteSkinCube(44, 28, -2.5F, 0.0F, -0.7F, 3.0F, 1.0F, 1.4F, 0.0F, 0.0F, 0.0F, false, 64.0F, 64.0F, EnumSet.allOf(Direction.class)))), Map.of());
            this.gesture.setPos(wristX, 6.1F, 0.0F);
            this.gesture.xRot = 0.786F;
            this.gesture.zRot = -0.76F;
            EmoteModelPartAccessor access = (EmoteModelPartAccessor)(Object)this.lower;
            LinkedHashMap<String, ModelPart> children = new LinkedHashMap(access.nocturne$emoteChildren());
            children.put("sixseven_l_gesture", this.gesture);
            access.nocturne$emoteChildren(children);
         }

         this.gesture.visible = visible;
      }
   }
}
