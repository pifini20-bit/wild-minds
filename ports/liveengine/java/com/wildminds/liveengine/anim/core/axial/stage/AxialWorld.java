package com.wildminds.liveengine.anim.core.axial.stage;

import java.util.List;
import com.wildminds.liveengine.anim.core.axial.AxialChain;
import com.wildminds.liveengine.anim.core.math.Box;
import com.wildminds.liveengine.anim.core.math.Vec3;
import com.wildminds.liveengine.anim.core.world.GatherCache;
import com.wildminds.liveengine.anim.core.world.Penetration;
import com.wildminds.liveengine.anim.core.world.VoxelView;

final class AxialWorld {
   private AxialWorld() {
   }

   static AxialChain.World of(AxialBranch b, final Box bodyBox, final boolean[] bodyOwn, final double[] radii) {
      final GatherCache gathers = b.gathers;
      final GatherCache.Source blocks = b.blocks;
      return new AxialChain.World() {
         @Override
         public Vec3 apply(Vec3 centre, double r) {
            return AxialWorld.pushOut(blocks, centre, r, null, gathers, -1);
         }

         @Override
         public double depth(Vec3 at, double r, int particle) {
            Box query = Penetration.sphereQuery(at, 2.0 * r);
            VoxelView grid = gathers.voxels(particle, query, blocks);
            double deep = grid != null
               ? Penetration.signedDepth(at, r, r, grid)
               : Penetration.signedDepth(at, r, r, AxialWorld.boxes(blocks, gathers, particle, query));
            if (bodyBox != null && !bodyOwn[particle]) {
               deep = Math.max(deep, Penetration.sideways(at, r, bodyBox).length());
            }

            return deep;
         }

         @Override
         public void reach(Vec3 at, double radius, int particle) {
            gathers.reach(particle, Penetration.sphereQuery(at, radius + radii[particle] + 0.25).inflate(0.5), blocks);
         }

         @Override
         public boolean crosses(Vec3 from, Vec3 to, int particle) {
            Box query = new Box(from, to);
            VoxelView grid = gathers.voxels(particle, query, blocks);
            return grid != null
               ? Penetration.segmentCrosses(from, to, grid)
               : Penetration.segmentCrosses(from, to, AxialWorld.boxes(blocks, gathers, particle, query));
         }

         @Override
         public boolean clear(Vec3 at, double r, int particle) {
            Box query = Penetration.sphereQuery(at, 2.0 * r);
            VoxelView grid = gathers.voxels(particle, query, blocks);
            return (grid != null ? Penetration.clear(at, r, grid) : Penetration.clear(at, r, AxialWorld.boxes(blocks, gathers, particle, query)))
               ? bodyBox == null || bodyOwn[particle] || Penetration.sideways(at, r, bodyBox).length() <= 0.0
               : false;
         }
      };
   }

   static Vec3 pushOut(GatherCache.Source world, Vec3 centre, double r, Box bodyBox, GatherCache gathers, int particle) {
      Penetration.Push push = Penetration.sphere(null, centre, r, 0, query -> boxes(world, gathers, particle, query));
      Vec3 out = push.push();
      if (bodyBox != null) {
         out = out.add(Penetration.sideways(centre.add(out), r, bodyBox));
      }

      return out;
   }

   static List<Box> boxes(GatherCache.Source world, GatherCache gathers, int particle, Box query) {
      return particle < 0 ? world.gather(GatherCache.view(query)) : gathers.boxes(particle, query, world);
   }
}
