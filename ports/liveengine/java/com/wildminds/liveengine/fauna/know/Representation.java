package com.wildminds.liveengine.fauna.know;

import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.wildminds.liveengine.fauna.api.Check;
import com.wildminds.liveengine.fauna.api.Kind;
import com.wildminds.liveengine.fauna.api.Relation;
import com.wildminds.liveengine.fauna.api.RelationType;

public final class Representation {
   private final UUID id;
   private final String typeKey;
   private Relation relation = Relation.NONE;
   private final Relation staticRelation;
   @Nullable
   private final Relation satedRelation;
   private boolean hungry = true;
   private Vec3 lastKnownPos;
   private Vec3 lastVelocity = Vec3.ZERO;
   private boolean visible;
   private float alarmSpike;
   private float alarmEnvelope;
   private long lastFixTick;
   private long lastSeenTick;
   private final long firstKnownTick;
   private float findScale = 1.0F;
   private float salience;
   private float lastSightScore;
   private float pressure;
   private float crowding;
   private float offering;
   private float provided;
   private float loom;
   private float armament;
   private float defending;
   @Nullable
   private Check asked;
   private float armorFraction;
   private boolean sneakingSeen;
   private boolean playfulSeen;
   private boolean answersSeen = true;
   private boolean pressingSeen;
   private boolean afloat;
   private float width;
   private float height;
   private boolean ownedSeen;
   @Nullable
   private UUID leashHolder;
   private boolean tethered;
   @Nullable
   private UUID providedBy;
   private List<Kind> leads = List.of();
   private float apparentSize;
   private long unreachableSince = Long.MIN_VALUE;
   private final boolean sameSpecies;
   @Nullable
   private Relation quietRaw;
   @Nullable
   private Relation quietWorn;
   private float feltFear;
   private float feltAnger;
   private boolean ritual;
   private boolean tooClose;
   private float heat;
   private float fearStir;
   private float angerStir;
   private boolean pressedIn;
   private boolean atLine;
   private long lastScanSerial = Long.MIN_VALUE;
   private long lastLookTick = Long.MIN_VALUE;
   private long lastStartledTick = Long.MIN_VALUE;
   private boolean fleeing;
   private float presenceEnvelope;
   private long challengedTick = Long.MIN_VALUE;
   private int challengeWindow;
   private float word;
   private long lastHurtTick = Long.MIN_VALUE;
   private long lastFedTick = Long.MIN_VALUE;
   private long searchedSince = Long.MIN_VALUE;

   Representation(UUID id, String typeKey, boolean sameSpecies, Relation relation, Vec3 position, long now) {
      this(id, typeKey, sameSpecies, relation, relation, position, now);
   }

   Representation(UUID id, String typeKey, boolean sameSpecies, Relation relation, Relation staticRelation, Vec3 position, long now) {
      this.id = id;
      this.typeKey = typeKey;
      this.sameSpecies = sameSpecies;
      this.relation = relation.plain();
      this.staticRelation = staticRelation.plain();
      this.satedRelation = staticRelation.whenSated();
      this.feltFear = relation.type() == RelationType.AFRAID ? relation.intensity() : 0.0F;
      this.feltAnger = Bend.isFighting(relation.type()) ? relation.intensity() : 0.0F;
      this.ritual = relation.type() == RelationType.RIVAL;
      this.lastKnownPos = position;
      this.firstKnownTick = now;
      this.lastFixTick = now;
      this.lastSeenTick = now;
   }

   public boolean sameSpecies() {
      return this.sameSpecies;
   }

   public UUID id() {
      return this.id;
   }

   public String typeKey() {
      return this.typeKey;
   }

   public boolean isPlayer() {
      return "minecraft:player".equals(this.typeKey);
   }

   public Relation relation() {
      return this.relation;
   }

   public Relation staticRelation() {
      return this.satedRelation != null && !this.hungry ? this.satedRelation : this.staticRelation;
   }

   void hungry(boolean hungry) {
      this.hungry = hungry;
   }

   private void unquiet() {
      if (this.quietWorn != null && this.relation.equals(this.quietWorn)) {
         this.relation = this.quietRaw;
      }

      this.quietRaw = null;
      this.quietWorn = null;
   }

   void quiet(Relation worn) {
      if (!worn.equals(this.relation)) {
         this.quietRaw = this.relation;
         this.quietWorn = worn;
         this.relation = worn;
      }
   }

   void bendTo(Relation value) {
      if (value.type() != this.relation.type() && (!Bend.isNegative(value.type()) || !Bend.isNegative(this.relation.type()))) {
         this.alarmSpike = 0.0F;
         this.alarmEnvelope = 0.0F;
      }

      this.relation = value;
      this.feltFear = value.type() == RelationType.AFRAID ? value.intensity() : 0.0F;
      this.feltAnger = Bend.isFighting(value.type()) ? value.intensity() : 0.0F;
      this.ritual = value.type() == RelationType.RIVAL;
   }

   void feel(float fear, float anger, boolean ritual, float heat) {
      this.feltFear = fear;
      this.feltAnger = anger;
      this.ritual = ritual;
      this.heat = heat;
   }

   public float fearStir() {
      return this.fearStir;
   }

   public float angerStir() {
      return this.angerStir;
   }

   void stir(float fear, float anger) {
      this.stirTo(this.fearStir + fear, this.angerStir + anger);
   }

   void stirTo(float fear, float anger) {
      this.fearStir = Mth.clamp(fear, -2.0F, 2.0F);
      this.angerStir = Mth.clamp(anger, -2.0F, 2.0F);
   }

   void calm(double keepFear, double keepAnger) {
      this.fearStir = (float)(this.fearStir * keepFear);
      this.angerStir = (float)(this.angerStir * keepAnger);
   }

   public boolean tooClose() {
      return this.tooClose;
   }

   public boolean pressedIn() {
      return this.pressedIn;
   }

   public boolean atLine() {
      return this.atLine;
   }

   void noteLine(double gap, double respect, double band, boolean closing, boolean pressing) {
      if (gap < respect) {
         this.tooClose = true;
      } else if (gap >= respect + band) {
         this.tooClose = false;
      }

      this.pressedIn = this.tooClose && (this.pressedIn || closing || pressing);
      if (gap < respect + band) {
         this.atLine = true;
      } else if (gap >= respect + 2.0 * band) {
         this.atLine = false;
      }
   }

   public float heat() {
      return this.heat;
   }

   public float fear() {
      return this.feltFear;
   }

   public float anger() {
      return this.feltAnger;
   }

   public boolean ritual() {
      return this.ritual;
   }

   public boolean provoked() {
      return this.heat > 0.005F;
   }

   public float fearShare() {
      float lead = Math.max(this.feltFear, this.feltAnger);
      return lead <= 0.0F ? 0.0F : this.feltFear / lead;
   }

   public float angerShare() {
      float lead = Math.max(this.feltFear, this.feltAnger);
      return lead <= 0.0F ? 0.0F : this.feltAnger / lead;
   }

   public Vec3 lastKnownPos() {
      return this.lastKnownPos;
   }

   public Vec3 lastVelocity() {
      return this.lastVelocity;
   }

   public boolean visible() {
      return this.visible;
   }

   public long lastSeenTick() {
      return this.lastSeenTick;
   }

   public float lastSightScore() {
      return this.lastSightScore;
   }

   public boolean startledWithin(long now, int window) {
      return this.lastStartledTick != Long.MIN_VALUE && now - this.lastStartledTick <= window;
   }

   public boolean fleeing() {
      return this.fleeing;
   }

   void seenFleeing(boolean running) {
      this.fleeing = running;
   }

   public float apparentSize() {
      return this.apparentSize;
   }

   public long age(long now) {
      return Math.max(0L, now - this.lastFixTick);
   }

   public long sinceLook(long now) {
      return this.lastLookTick == Long.MIN_VALUE ? 0L : Math.max(0L, now - this.lastLookTick);
   }

   public float find(long now) {
      return this.visible ? 1.0F : Mth.clamp(this.findScale * curve(this.age(now)), 0.0F, 1.0F);
   }

   public float alarm() {
      return Math.max(this.alarmSpike, this.alarmEnvelope);
   }

   public float presence() {
      return this.presenceEnvelope;
   }

   void updatePresence(float live, long elapsed, double retentionPerTick) {
      this.presenceEnvelope = Alarm.envelope(this.presenceEnvelope, live, elapsed, retentionPerTick);
   }

   public float attribution() {
      return this.pressure;
   }

   public float defending() {
      return this.defending;
   }

   @Nullable
   public Check asked() {
      return this.asked;
   }

   void ask(@Nullable Check check) {
      this.asked = check;
   }

   void sawDefend() {
      this.defending = 1.0F;
   }

   void coolDefending(long elapsed, double retentionPerTick) {
      if (!(this.defending <= 0.0F) && elapsed > 0L) {
         this.defending = (float)(this.defending * Math.pow(retentionPerTick, elapsed));
      }
   }

   public float manner() {
      return Manner.of(this.pressure, this.armament * (1.0F - this.defending), this.armorFraction, this.sneakingSeen);
   }

   void updatePressure(float next) {
      this.pressure = next;
   }

   void roaredAt(long now, float strength) {
      float heard = Mth.clamp(strength, 0.0F, 1.0F);
      this.challengedTick = now;
      this.challengeWindow = Math.round(MannerTuning.PRESS_HALF_LIFE_TICKS.i() * heard);
      float spiked = Manner.spiked(this.attribution(), KnowTuning.ROAR_PRESS.f() * heard);
      this.updatePressure(spiked);
   }

   public boolean challengedWithin(long now) {
      return this.challengedTick != Long.MIN_VALUE && now - this.challengedTick <= this.challengeWindow;
   }

   public float crowding() {
      return this.crowding;
   }

   void updateCrowding(float next) {
      this.crowding = next;
   }

   void updateOffering(float shade) {
      this.offering = shade;
   }

   void noteOwnersWord(float word) {
      this.word = word;
   }

   public float word() {
      return this.word;
   }

   void updateProvision(float provided, float loom) {
      this.provided = provided;
      this.loom = loom;
   }

   public float offering() {
      return this.offering;
   }

   public float provided() {
      return this.provided;
   }

   public float loom() {
      return this.loom;
   }

   public float armament() {
      return this.armament;
   }

   public float armorFraction() {
      return this.armorFraction;
   }

   public boolean owned() {
      return this.ownedSeen;
   }

   public boolean sneakingSeen() {
      return this.sneakingSeen;
   }

   public boolean playful() {
      return this.visible() && this.playfulSeen;
   }

   public boolean answers() {
      return this.answersSeen;
   }

   public boolean pressing() {
      return this.pressingSeen;
   }

   public boolean afloat() {
      return this.afloat;
   }

   public float width() {
      return this.width;
   }

   public float height() {
      return this.height;
   }

   @Nullable
   public UUID leashHolder() {
      return this.leashHolder;
   }

   public boolean tethered() {
      return this.tethered;
   }

   @Nullable
   public UUID providedBy() {
      return this.providedBy;
   }

   public List<Kind> leads() {
      return this.leads;
   }

   public float alarmSpike() {
      return this.alarmSpike;
   }

   public float alarmEnvelope() {
      return this.alarmEnvelope;
   }

   void updateAlarm(float spike, long elapsed, double retentionPerTick) {
      this.alarmEnvelope = Alarm.envelope(this.alarmEnvelope, spike, elapsed, retentionPerTick);
      this.alarmSpike = spike;
   }

   public static float curve(long age) {
      if (age <= 0L) {
         return 1.0F;
      } else {
         float fast = (float)Math.exp((float)(-age) / 40.0F);
         if (age <= 80L) {
            return fast;
         } else {
            float atHandover = (float)Math.exp(-2.0);
            return atHandover * 80.0F / (float)age;
         }
      }
   }

   float evictionScore(long now, float familiarity) {
      return this.salience * memoryShare(familiarity) / (float)Math.max(1L, now - this.firstKnownTick);
   }

   public static float memoryShare(float familiarity) {
      return 1.0F + 9.0F * familiarity * familiarity;
   }

   void sighted(
      Vec3 position,
      long now,
      float sightScore,
      float visualSize,
      boolean startled,
      long scanSerial,
      float armament,
      float armorFraction,
      boolean sneaking,
      boolean owned
   ) {
      this.sighted(
         position,
         now,
         sightScore,
         visualSize,
         startled,
         scanSerial,
         armament,
         armorFraction,
         sneaking,
         owned,
         null,
         false,
         null,
         false,
         0.0F,
         0.0F,
         false,
         List.of(),
         true,
         false
      );
   }

   void sighted(
      Vec3 position,
      long now,
      float sightScore,
      float visualSize,
      boolean startled,
      long scanSerial,
      float armament,
      float armorFraction,
      boolean sneaking,
      boolean owned,
      @Nullable UUID leashHolder,
      boolean tethered,
      @Nullable UUID providedBy,
      boolean afloat,
      float width,
      float height,
      boolean playful,
      List<Kind> leads,
      boolean answers,
      boolean pressing
   ) {
      this.unquiet();
      this.playfulSeen = playful;
      this.answersSeen = answers;
      this.pressingSeen = pressing;
      this.leashHolder = leashHolder;
      this.tethered = tethered;
      this.providedBy = providedBy;
      this.leads = leads;
      this.afloat = afloat;
      this.width = width;
      this.height = height;
      this.apparentSize = visualSize;
      this.ownedSeen = owned;
      this.armament = armament;
      this.armorFraction = armorFraction;
      this.sneakingSeen = sneaking;
      if (startled) {
         this.lastStartledTick = now;
      }

      if (scanSerial != this.lastScanSerial) {
         long since = now - this.lastLookTick;
         if (since > 0L && this.lastLookTick != Long.MIN_VALUE) {
            this.lastVelocity = position.subtract(this.lastKnownPos).scale(1.0 / since);
         }

         this.lastScanSerial = scanSerial;
         this.lastLookTick = now;
      }

      this.lastKnownPos = position;
      this.visible = true;
      this.lastSeenTick = now;
      this.lastFixTick = now;
      this.findScale = 1.0F;
      this.lastSightScore = sightScore;
      this.note(sightScore);
   }

   void lostSight() {
      this.unquiet();
      this.visible = false;
      this.fleeing = false;
      this.lastSightScore = 0.0F;
   }

   void felt(Vec3 position, long now) {
      if (!this.visible) {
         this.lastKnownPos = position;
      }

      this.lastVelocity = Vec3.ZERO;
      this.lastFixTick = now;
      this.findScale = 1.0F;
   }

   void heard(Vec3 position, long now, float strength) {
      if (this.visible) {
         this.note(strength);
      } else {
         if (this.find(now) < 0.8F) {
            this.findScale = 0.8F;
            this.lastFixTick = now;
         }

         this.lastKnownPos = position;
         this.note(strength);
      }
   }

   void hurtBy(Vec3 position, long now, float severity) {
      this.lastKnownPos = position;
      this.lastFixTick = now;
      this.findScale = 1.0F;
      this.lastHurtTick = now;
      this.note(severity);
   }

   void fedBy(long now) {
      this.lastFedTick = now;
   }

   public boolean fedSince(long tick) {
      return this.lastFedTick != Long.MIN_VALUE && this.lastFedTick > tick;
   }

   public long hurtAt() {
      return this.lastHurtTick;
   }

   public boolean hurtWithin(long now, int window) {
      return this.lastHurtTick != Long.MIN_VALUE && now - this.lastHurtTick < window;
   }

   public boolean unreachableAt(long now, int patienceTicks) {
      return this.unreachableSince != Long.MIN_VALUE && now - this.unreachableSince < patienceTicks;
   }

   void couldNotReach(long now) {
      this.unreachableSince = now;
   }

   void canReach() {
      this.unreachableSince = Long.MIN_VALUE;
   }

   void searching(long now) {
      if (this.searchedSince == Long.MIN_VALUE) {
         this.searchedSince = now;
      }
   }

   void stopSearching() {
      this.searchedSince = Long.MIN_VALUE;
   }

   long searchedFor(long now) {
      return this.searchedSince == Long.MIN_VALUE ? 0L : now - this.searchedSince;
   }

   void searchFailed() {
      this.findScale = 0.0F;
      this.presenceEnvelope = 0.0F;
      this.searchedSince = Long.MIN_VALUE;
   }

   public boolean lost() {
      return !this.visible && this.findScale <= 0.0F;
   }

   private void note(float strength) {
      this.salience = Math.max(this.salience, strength);
   }
}
