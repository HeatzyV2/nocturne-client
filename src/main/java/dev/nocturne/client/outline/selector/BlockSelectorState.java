package dev.nocturne.client.outline.selector;

import java.util.List;
import net.minecraft.client.renderer.state.BlockOutlineRenderState;
import dev.nocturne.client.module.visual.BlockOutlineModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.BlockHitResult;

public final class BlockSelectorState {
   private Target current;
   private Target outgoing;
   private Object world;
   private long lastFrame;
   private double time;

   public Target current() {
      return this.current;
   }

   public Target outgoing() {
      return this.outgoing;
   }

   public double time() {
      return this.time;
   }

   public void clear() {
      this.current = this.outgoing = null;
      this.world = null;
      this.lastFrame = 0L;
      this.time = (double)0.0F;
   }

   public void update(BlockOutlineRenderState source, BlockHitResult hit, Object level, long now, BlockOutlineModule module) {
      if (this.world != level) {
         this.clear();
         this.world = level;
      }

      double dt = this.lastFrame == 0L ? 0.016666666666666666 : Math.clamp((double)(now - this.lastFrame) / (double)1.0E9F, (double)0.0F, 0.1);
      this.lastFrame = now;
      boolean animated = !(module.animation.value() == BlockOutlineModule.SelectorAnimation.STATIC) && module.animationSpeed.value() > (double)0.0F;
      boolean blend = animated && module.transitions.value();
      if (animated) {
         this.time += dt * module.animationSpeed.value();
      }

      if (source != null && !source.shape().isEmpty()) {
         if (this.current == null || !this.current.pos.equals(source.pos())) {
            Target reuse = this.outgoing != null && this.outgoing.pos.equals(source.pos()) ? this.outgoing : null;
            this.outgoing = this.current;
            this.current = reuse == null ? new Target(source) : reuse;
         }

         this.current.refresh(source, hit);
         this.current.visibility = blend ? Math.min((double)1.0F, this.current.visibility + dt / 0.2) : (double)1.0F;
      } else if (this.current != null) {
         this.outgoing = this.current;
         this.current = null;
      }

      if (this.outgoing != null) {
         this.outgoing.visibility = blend ? Math.max((double)0.0F, this.outgoing.visibility - dt / 0.16) : (double)0.0F;
         if (this.outgoing.visibility <= (double)0.0F) {
            this.outgoing = null;
         }
      }

   }

   public static final class Target {
      public final BlockPos pos;
      private VoxelShape shape;
      private List<AABB> boxes;
      private AABB bounds;
      private AABB faceBox;
      private Direction face;
      private double visibility;

      private Target(BlockOutlineRenderState source) {
         this.face = Direction.UP;
         this.pos = source.pos().immutable();
         this.refresh(source, (BlockHitResult)null);
      }

      public AABB bounds() {
         return this.bounds;
      }

      public AABB faceBox() {
         return this.faceBox;
      }

      public Direction face() {
         return this.face;
      }

      public double visibility() {
         return this.visibility;
      }

      public double easedVisibility() {
         return (double)1.0F - Math.pow((double)1.0F - this.visibility, (double)3.0F);
      }

      private void refresh(BlockOutlineRenderState source, BlockHitResult hit) {
         if (this.shape != source.shape()) {
            this.shape = source.shape();
            this.boxes = this.shape.toAabbs();
            this.bounds = this.shape.bounds();
            this.faceBox = this.bounds;
         }

         if (hit != null && hit.getBlockPos().equals(this.pos)) {
            this.face = hit.getDirection();
            Vec3 point = hit.getLocation().subtract((double)this.pos.getX(), (double)this.pos.getY(), (double)this.pos.getZ());
            double best = Double.POSITIVE_INFINITY;

            for(AABB box : this.boxes) {
               double x = Math.clamp(point.x, box.minX, box.maxX);
               double y = Math.clamp(point.y, box.minY, box.maxY);
               double z = Math.clamp(point.z, box.minZ, box.maxZ);
               switch (this.face) {
                  case DOWN -> y = box.minY;
                  case UP -> y = box.maxY;
                  case NORTH -> z = box.minZ;
                  case SOUTH -> z = box.maxZ;
                  case WEST -> x = box.minX;
                  case EAST -> x = box.maxX;
               }

               double distance = point.distanceToSqr(x, y, z);
               if (distance < best) {
                  best = distance;
                  this.faceBox = box;
               }
            }

         }
      }
   }
}
