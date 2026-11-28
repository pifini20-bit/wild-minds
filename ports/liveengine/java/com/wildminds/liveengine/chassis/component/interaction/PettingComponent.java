package com.wildminds.liveengine.chassis.component.interaction;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.body.touch.TouchState;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.FaunaMultipartComponent;
import com.wildminds.liveengine.chassis.component.IFaunaComponent;
import com.wildminds.liveengine.fauna.api.Check;
import com.wildminds.liveengine.fauna.api.Ladder;
import com.wildminds.liveengine.fauna.api.Touch;
import com.wildminds.liveengine.fauna.api.Valence;
import com.wildminds.liveengine.fauna.core.FaunaMind;
import com.wildminds.liveengine.fauna.core.PairSession;
import com.wildminds.liveengine.fauna.know.Courtship;
import com.wildminds.liveengine.fauna.know.Knowledge;
import com.wildminds.liveengine.network.FaunaNetwork;
import com.wildminds.liveengine.network.HoldMarkMessage;
import com.wildminds.liveengine.network.TouchGestureMessage;
import com.wildminds.liveengine.platform.part.PartBody;

public class PettingComponent implements IFaunaComponent {
   private FaunaBase body;
   private final Map<UUID, PettingComponent.Hold> holds = new HashMap<>();
   private final Set<UUID> marked = new HashSet<>();

   @Override
   public void onAttach(FaunaBase host) {
      this.body = host;
   }

   public void hold(Player player, boolean on) {
      if (!on) {
         if (this.holds.remove(player.getUUID()) != null) {
            TouchGestureMessage.show(player, TouchState.Gesture.NONE);
         }
      } else if (!this.holds.containsKey(player.getUUID())) {
         HoldMark mode = this.body.isTame() ? HoldMark.PET : this.markFor(player.getUUID());
         if (mode != HoldMark.NONE && this.keeps(player, mode)) {
            this.holds.put(player.getUUID(), new PettingComponent.Hold(mode, this.body.level().getGameTime()));
            TouchGestureMessage.show(player, mode == HoldMark.HAND ? TouchState.Gesture.REACH : TouchState.Gesture.STROKE);
         }
      }
   }

   public boolean handOut(UUID player) {
      PettingComponent.Hold hold = this.holds.get(player);
      return hold != null && hold.mode == HoldMark.HAND;
   }

   public HoldMark markFor(UUID courter) {
      FaunaMind mind = this.body.faunaMind();
      if (!this.body.isTame() && mind != null) {
         Knowledge knowledge = mind.knowledge();
         Courtship courtship = knowledge.courtship();
         Ladder.StageDef stage = mind.ladderFor().stageOf(Check.Engagement.TOUCH);
         Check asked = courtship.asking(courter);
         PairSession bout = PairSession.find(this.body.faunaId(), courter);
         return HoldMark.of(
            knowledge.courting(this.body, knowledge.about(courter)),
            courtship.rung(courter),
            courtship.touched(courter),
            asked != null && asked.engages() == Check.Engagement.TOUCH,
            Courtship.handOut(stage),
            this.body.tamingMatrix().act("groom") == Valence.HATES,
            bout != null && "play".equals(bout.kind())
         );
      } else {
         return HoldMark.NONE;
      }
   }

   @Override
   public void serverTick() {
      long now = this.body.level().getGameTime();
      if (now % 10L == 0L) {
         this.mark();
      }

      if (!this.holds.isEmpty()) {
         Iterator<Entry<UUID, PettingComponent.Hold>> it = this.holds.entrySet().iterator();

         while (it.hasNext()) {
            Entry<UUID, PettingComponent.Hold> entry = it.next();
            PettingComponent.Hold hold = entry.getValue();
            Player player = this.body.level().getPlayerByUUID(entry.getKey());
            if (player != null && this.keeps(player, hold.mode)) {
               FaunaMind mind = this.body.faunaMind();
               if (mind != null) {
                  if (hold.mode == HoldMark.HAND) {
                     hold.inReach = this.within(player, 6.0) ? hold.inReach + 1 : 0;
                     if (hold.inReach != 0 && hold.inReach % 4 == 0) {
                        this.feel(mind, player, hold.inReach, Touch.Hand.HELD_OUT);
                     }
                  } else if (now >= hold.next) {
                     hold.next = now + 60L;
                     this.feel(mind, player, (int)(now - hold.since) + 10, Touch.Hand.STROKE);
                  }
               }
            } else {
               it.remove();
               if (player != null) {
                  TouchGestureMessage.show(player, TouchState.Gesture.NONE);
               } else {
                  TouchState.set(entry.getKey(), false, TouchState.Gesture.NONE);
               }
            }
         }
      }
   }

   private void feel(FaunaMind mind, Player player, int heldTicks, Touch.Hand hand) {
      mind.perception()
         .deliver(this.body, new Touch(player.getUUID(), this.body.kindOfAttacker(player), player.position(), mind.age(), heldTicks, true, hand));
   }

   private void mark() {
      Set<UUID> now = new HashSet<>();
      if (!this.body.isTame() && this.body.faunaMind() != null) {
         double range = 1024.0;

         for (Player player : this.body.level().players()) {
            if (player instanceof ServerPlayer server && !(player.distanceToSqr(this.body) > range)) {
               HoldMark mark = this.markFor(player.getUUID());
               if (mark != HoldMark.NONE) {
                  now.add(player.getUUID());
                  FaunaNetwork.sendToPlayer(new HoldMarkMessage(this.body.getId(), mark), server);
               }
            }
         }
      }

      for (UUID gone : this.marked) {
         if (!now.contains(gone) && this.body.level().getPlayerByUUID(gone) instanceof ServerPlayer serverx) {
            FaunaNetwork.sendToPlayer(new HoldMarkMessage(this.body.getId(), HoldMark.NONE), serverx);
         }
      }

      this.marked.clear();
      this.marked.addAll(now);
   }

   private boolean keeps(Player player, HoldMark mode) {
      if (!this.body.isAlive()
         || !player.isAlive()
         || player.isSpectator()
         || player.isPassenger()
         || player.isShiftKeyDown()
         || !player.getMainHandItem().isEmpty()
         || player.level() != this.body.level()) {
         return false;
      } else if (this.body.isTame()) {
         return mode == HoldMark.PET && this.within(player, 6.0);
      } else if (this.markFor(player.getUUID()) != mode) {
         return false;
      } else {
         return mode == HoldMark.PET ? this.within(player, 6.0) : player.getOffhandItem().isEmpty() && player.distanceToSqr(this.body) <= 1024.0;
      }
   }

   private boolean within(Player player, double reach) {
      Vec3 eye = player.getEyePosition();
      double limit = reach * reach;
      if (this.body.getBoundingBox().distanceToSqr(eye) < limit) {
         return true;
      } else {
         FaunaMultipartComponent multipart = this.body.componentRegistry.get(FaunaMultipartComponent.class);
         if (multipart == null) {
            return false;
         } else {
            for (PartBody<?> part : multipart.getParts()) {
               if (part.getBoundingBox().distanceToSqr(eye) < limit) {
                  return true;
               }
            }

            return false;
         }
      }
   }

   private static final class Hold {
      final HoldMark mode;
      final long since;
      long next;
      int inReach;

      Hold(HoldMark mode, long since) {
         this.mode = mode;
         this.since = since;
         this.next = since;
      }
   }
}
