package dev.nocturne.client.emote.dance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.util.RandomSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext;

public final class EmoteConfetti {
   public static final double START_SECONDS = (double)11.2F;
   public static final int PIECES = 64;
   private final List<Piece> pieces = new ArrayList();
   private final List<Piece> view;
   private ClientLevel level;

   public EmoteConfetti() {
      this.view = Collections.unmodifiableList(this.pieces);
   }

   public List<Piece> pieces() {
      return this.view;
   }

   public void clear() {
      this.pieces.clear();
      this.level = null;
   }

   public void burst(Minecraft mc) {
      this.clear();
      if (mc.level != null && mc.player != null) {
         this.level = mc.level;
         double yaw = Math.toRadians((double)mc.player.yBodyRot);
         Vec3 forward = new Vec3(-Math.sin(yaw), (double)0.0F, Math.cos(yaw));
         Vec3 side = new Vec3(forward.z, (double)0.0F, -forward.x);
         RandomSource random = this.level.random;

         for(int i = 0; i < 64; ++i) {
            double spread = (random.nextDouble() - (double)0.5F) * 0.27;
            Vec3 start = mc.player.position().add((double)0.0F, 1.45 + random.nextDouble() * 0.22, (double)0.0F).add(forward.scale(0.4)).add(side.scale(i % 2 == 0 ? -0.32 : 0.32));
            Vec3 speed = forward.scale(0.28 + random.nextDouble() * 0.22).add(side.scale(spread)).add((double)0.0F, 0.12 + random.nextDouble() * 0.12, (double)0.0F);
            this.pieces.add(new Piece(start, speed, 0.055F + random.nextFloat() * 0.04F, 0.023F + random.nextFloat() * 0.02F, random.nextFloat() * 6.283185F, (random.nextFloat() - 0.5F) * 0.8F, 80 + random.nextInt(21)));
         }

      }
   }

   public void tick(Minecraft mc) {
      if (mc.level == this.level && mc.player != null && mc.player.isAlive()) {
         if (!mc.isPaused()) {
            for(Piece piece : this.pieces) {
               piece.tick(mc);
            }

            this.pieces.removeIf((piecex) -> piecex.age >= piecex.lifetime);
         }
      } else {
         this.clear();
      }
   }

   public static final class Piece {
      public Vec3 previous;
      public Vec3 position;
      public final float halfLength;
      public final float halfWidth;
      public final float phase;
      public float previousRoll;
      public float roll;
      public float previousTilt;
      public float tilt;
      public int age;
      public int bounces;
      public final int lifetime;
      private Vec3 velocity;
      private float spin;
      private float restingTilt;
      private boolean resting;

      private Piece(Vec3 start, Vec3 speed, float length, float width, float phase, float spin, int lifetime) {
         this.previous = this.position = start;
         this.velocity = speed;
         this.halfLength = length;
         this.halfWidth = width;
         this.phase = phase;
         this.spin = spin;
         this.lifetime = lifetime;
         this.previousRoll = this.roll = phase;
         this.previousTilt = this.tilt = phase * 0.6F;
      }

      private void tick(Minecraft mc) {
         this.previous = this.position;
         this.previousRoll = this.roll;
         this.previousTilt = this.tilt;
         ++this.age;
         if (this.resting) {
            this.tilt += (this.restingTilt - this.tilt) * 0.35F;
            this.spin *= 0.6F;
            this.roll += this.spin;
         } else {
            this.velocity = this.velocity.multiply(0.97, 0.985, 0.97).add(Math.sin((double)this.age * 0.45 + (double)this.phase) * 0.002, -0.024, Math.cos((double)this.age * 0.37 + (double)this.phase) * 0.002);
            Vec3 next = this.position.add(this.velocity);
            BlockHitResult hit = mc.level.clip(new ClipContext(this.position, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() == HitResult.Type.BLOCK) {
               Vec3 normal = Vec3.atLowerCornerOf(hit.getDirection().getUnitVec3i());
               this.position = hit.getLocation().add(normal.scale(0.015));
               double impact = this.velocity.dot(normal);
               this.velocity = this.velocity.subtract(normal.scale(1.42 * impact)).scale(0.68);
               this.spin *= -0.62F;
               ++this.bounces;
               if (normal.y > (double)0.5F && (Math.abs(impact) < 0.06 || this.bounces >= 4)) {
                  this.resting = true;
                  this.velocity = Vec3.ZERO;
                  this.restingTilt = (float)((Math.PI / 2D) + Math.rint(((double)this.tilt - (Math.PI / 2D)) / Math.PI) * Math.PI);
               }
            } else {
               this.position = next;
            }

            if (!this.resting) {
               this.roll += this.spin;
               this.tilt += 0.16F + 0.07F * (float)Math.sin((double)this.age * 0.31 + (double)this.phase);
            }

         }
      }

      public float alpha(float partial) {
         float remaining = ((float)(this.lifetime - this.age) - partial) / 20.0F;
         float t = Math.clamp(remaining, 0.0F, 1.0F);
         return t * t * (3.0F - 2.0F * t);
      }
   }
}
