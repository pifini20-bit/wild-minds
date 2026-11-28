package com.wildminds.liveengine.fauna.nature;

import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.AnimalHandle;
import com.wildminds.liveengine.fauna.api.Ladder;
import com.wildminds.liveengine.fauna.behavior.Bout;
import com.wildminds.liveengine.fauna.behavior.Fighter;
import com.wildminds.liveengine.fauna.drive.DriveContext;
import com.wildminds.liveengine.fauna.identity.Temper;
import com.wildminds.liveengine.fauna.know.Knowledge;
import com.wildminds.liveengine.fauna.know.Representation;
import com.wildminds.liveengine.fauna.maneuver.Subject;

public interface HandoffContext {
   AnimalHandle handle();

   Knowledge knowledge();

   DriveContext drives();

   long age();

   boolean routeFailed();

   boolean routeProvedUnreachable();

   Fighter fighter();

   Bout boutAgainst(@Nullable Representation var1);

   @Nullable
   Subject subjectOf(UUID var1);

   ToDoubleFunction<Vec3> regard();

   int ambientRange();

   boolean aloft();

   @Nullable
   Predicate<BlockPos> withinReach();

   @Nullable
   Vec3 patrolHeading(Vec3 var1);

   Ladder ladderFor();

   double standoffFor(Representation var1);

   Temper temper();
}
