package com.wildminds.liveengine.chassis.component.qte;

import javax.annotation.Nullable;
import com.wildminds.liveengine.chassis.FaunaBase;
import com.wildminds.liveengine.chassis.component.IFaunaComponent;
import com.wildminds.liveengine.network.FaunaNetwork;
import com.wildminds.liveengine.network.SyncQtePacket;
import com.wildminds.liveengine.qte.QteMinigame;
import com.wildminds.liveengine.qte.QteOutcome;

public class FaunaQteComponent implements IFaunaComponent {
   private FaunaBase body;
   @Nullable
   private QteMinigame session;
   @Nullable
   private QteHandler handler;

   @Override
   public void onAttach(FaunaBase host) {
      this.body = host;
   }

   public boolean isActive() {
      return this.session != null;
   }

   public void begin(QteMinigame game, QteHandler handler) {
      if (!this.body.level().isClientSide()) {
         this.session = game;
         this.handler = handler;
         game.start(this.body.getRandom());
         this.body.setQteActive(true);
         this.sync();
      }
   }

   @Override
   public void serverTick() {
      if (this.session != null) {
         QteOutcome outcome = this.session.tick(QteInputSource.read(this.body));
         this.sync();
         if (outcome != QteOutcome.RUNNING) {
            QteHandler finished = this.handler;
            float score = this.session.score();
            this.end();
            if (finished != null) {
               finished.accept(outcome, score);
            }
         }
      }
   }

   private void end() {
      this.session = null;
      this.handler = null;
      this.body.setQteActive(false);
      FaunaNetwork.sendToClientsTracking(new SyncQtePacket(this.body.getId(), false, null), this.body);
   }

   private void sync() {
      if (this.session != null) {
         FaunaNetwork.sendToClientsTracking(new SyncQtePacket(this.body.getId(), true, this.session.renderState()), this.body);
      }
   }
}
