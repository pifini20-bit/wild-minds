package com.wildminds.liveengine.fauna.nature;

import com.wildminds.liveengine.fauna.behavior.Escort;
import com.wildminds.liveengine.fauna.drive.FriendDrive;
import com.wildminds.liveengine.fauna.know.Representation;

public final class EscortHandoff implements Handoff {
   private final Escort escort;

   public EscortHandoff(Escort escort) {
      this.escort = escort;
   }

   @Override
   public void brief(HandoffContext ctx) {
      Representation friend = FriendDrive.bestFriend(ctx.drives());
      this.escort.accompany(friend == null ? null : friend.id(), friend == null ? null : ctx.knowledge().estimate(friend, ctx.age(), ctx.handle().species()));
   }
}
