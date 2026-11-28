package pifini20bit.dominanceambitionbookofdragons.client.gui.book;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import com.wildminds.liveengine.variant.CreatureVariant;
import com.wildminds.liveengine.variant.CreatureVariants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.data.RiderManual;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.DragonListSpread;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.DragonNotesSpread;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.DragonPageSpread;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.DragonRelationsSpread;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.DragonSpeciesSpread;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.EditableBookSpread;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.IBookSpread;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.IndexSpread;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.PaintedListSpread;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.RiderManualSpread;
import pifini20bit.dominanceambitionbookofdragons.client.gui.book.spread.SpeciesPagesSpread;
import pifini20bit.dominanceambitionbookofdragons.datagen.data.DragonDiscoveryData;
import pifini20bit.dominanceambitionbookofdragons.discovery.DiscoveryStore;
import pifini20bit.dominanceambitionbookofdragons.entity.base.dragon.DragonClass;
import pifini20bit.dominanceambitionbookofdragons.entity.data.DragonType;
import pifini20bit.dominanceambitionbookofdragons.network.ControlNetwork;
import pifini20bit.dominanceambitionbookofdragons.network.message.SaveNotesMessage;
import pifini20bit.dominanceambitionbookofdragons.network.message.SyncTamedDragonsMessage;

public class BookManager {
   private final List<IBookSpread> spreads = new ArrayList<>();
   private final List<String> keys = new ArrayList<>();
   private final List<BookTabs.Tab> tabs = new ArrayList<>();
   private final Map<DragonType, NotesPad> pads = new EnumMap<>(DragonType.class);
   private final Map<UUID, NotesPad> dragonPads = new HashMap<>();
   private final Set<String> shifted = new HashSet<>();
   private UUID openDragon;
   private UUID pending;
   private int currentIndex = 0;
   private int builtFor = -1;
   private int paintedFor = -1;
   private IBookSpread turningFrom;
   private int turnFromIndex;
   private boolean turnForward;
   private final List<Long> turnStarts = new ArrayList<>();
   private final List<Integer> turnFronts = new ArrayList<>();
   private final List<Integer> turnBacks = new ArrayList<>();
   private double turnClock;
   private double turnSpeed = 1.0;
   private long turnTicked;
   private int turnPassed;

   private String notesKey(String prefix, int first) {
      return (this.shifted.contains(prefix) ? ":pages:" : ":notes:") + first;
   }

   public void init() {
      if (!this.spreads.isEmpty()) {
         this.build();
      } else {
         Minecraft mc = Minecraft.getInstance();
         DragonDiscoveryData data = mc.player == null ? new DragonDiscoveryData() : DiscoveryStore.get(mc.player).orElse(new DragonDiscoveryData());

         for (DragonType type : DragonType.values()) {
            this.pads.put(type, new NotesPad(data.notes(type), () -> this.pagesChanged(type.name(), this.pads.get(type)), clean -> {
               ControlNetwork.sendToServer(SaveNotesMessage.species(type, clean));
               keep(stored -> stored.setNotes(type, clean));
            }));
         }

         this.currentIndex = 0;
         this.build();
      }
   }

   private void build() {
      String at = this.keys.isEmpty() ? null : this.keys.get(this.currentIndex);
      this.spreads.clear();
      this.keys.clear();
      this.tabs.clear();
      this.add("index", new IndexSpread(this));
      List<RiderManual.Page> manual = RiderManual.pages();

      for (int first = 0; first < manual.size(); first += 2) {
         this.add("manual:" + first, new RiderManualSpread(manual, first));
      }

      for (DragonClass dragonClass : ClassProgress.present()) {
         this.tabs.add(BookTabs.Tab.of(dragonClass, this.spreads.size()));

         for (DragonType type : ClassProgress.species(dragonClass)) {
            NotesPad pad = this.pads.get(type);
            this.add(type.name() + ":identity", new DragonSpeciesSpread(type));
            List<CreatureVariant> deviants = seenVariants(type);
            this.add(type.name() + ":notes:0", SpeciesPagesSpread.nature(type, pad, deviants));
            if (deviants.isEmpty()) {
               this.shifted.remove(type.name());
            } else {
               this.shifted.add(type.name());
            }

            for (int first = deviants.isEmpty() ? 1 : 0; first < pad.pageCount(); first += 2) {
               this.add(type.name() + this.notesKey(type.name(), first), SpeciesPagesSpread.notes(type, pad, first));
            }
         }
      }

      this.builtFor = ClientDragonRegistry.version();
      this.paintedFor = ClientPaintedDragons.version();
      int lists = Math.max(1, (ClientDragonRegistry.getDragons().size() + 10 - 1) / 10);

      for (int i = 0; i < lists; i++) {
         this.add("dragons:" + i, new DragonListSpread(this, i));
      }

      int painted = Math.max(1, (PaintedListSpread.rows().size() + 10 - 1) / 10);

      for (int i = 0; i < painted; i++) {
         this.add("painted:" + i, new PaintedListSpread(i));
      }

      if (this.keys.contains("manual:0")) {
         this.tabs.add(new BookTabs.Tab("MANUAL", null, this.keys.indexOf("manual:0")));
      }

      this.tabs.add(new BookTabs.Tab("ALBUM", null, this.keys.indexOf("dragons:0")));
      this.tabs.add(new BookTabs.Tab("TRACKED", null, this.keys.indexOf("painted:0")));
      if (this.openDragon != null && owned(this.openDragon)) {
         String key = "dragon:" + this.openDragon;
         NotesPad pad = this.dragonPad(this.openDragon);
         this.add(key + ":main", new DragonPageSpread(this.openDragon));
         this.add(key + ":relations", new DragonRelationsSpread(this.openDragon));
         this.shifted.add(key);

         for (int first = 0; first < pad.pageCount(); first += 2) {
            this.add(key + this.notesKey(key, first), new DragonNotesSpread(pad, first));
         }
      }

      this.currentIndex = at == null ? 0 : Math.max(0, this.keys.indexOf(at));
   }

   private void add(String key, IBookSpread spread) {
      this.keys.add(key);
      this.spreads.add(spread);
   }

   public void refresh() {
      if (this.builtFor != ClientDragonRegistry.version() || this.paintedFor != ClientPaintedDragons.version()) {
         this.build();
         if (this.pending != null) {
            this.openOn(this.pending);
         }
      }
   }

   private static boolean owned(UUID dragon) {
      for (SyncTamedDragonsMessage.TamedDragonRecord record : ClientDragonRegistry.getDragons()) {
         if (record.uuid().equals(dragon)) {
            return true;
         }
      }

      return false;
   }

   private static void keep(Consumer<DragonDiscoveryData> change) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         DiscoveryStore.get(mc.player).ifPresent(change);
      }
   }

   private static List<CreatureVariant> seenVariants(DragonType type) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player == null) {
         return List.of();
      } else {
         DragonDiscoveryData data = DiscoveryStore.get(mc.player).orElse(null);
         if (data == null) {
            return List.of();
         } else {
            List<CreatureVariant> seen = new ArrayList<>();

            for (String id : data.seenVariants()) {
               ResourceLocation location = ResourceLocation.tryParse(id);
               CreatureVariant variant = location == null ? null : CreatureVariants.get(location);
               if (variant != null && variant.type() == type.getEntityType()) {
                  seen.add(variant);
               }
            }

            return seen;
         }
      }
   }

   private NotesPad dragonPad(UUID dragon) {
      return this.dragonPads.computeIfAbsent(dragon, id -> {
         Minecraft mc = Minecraft.getInstance();
         List<String> saved = mc.player == null ? List.of() : DiscoveryStore.get(mc.player).map(data -> data.dragonNotes(id)).orElse(List.of());
         return new NotesPad(saved, () -> this.pagesChanged("dragon:" + id, this.dragonPads.get(id)), clean -> {
            ControlNetwork.sendToServer(SaveNotesMessage.dragon(id, clean));
            keep(stored -> stored.setDragonNotes(id, clean));
         });
      });
   }

   public void openDragon(UUID dragon) {
      if (owned(dragon)) {
         this.openDragon = dragon;
         this.build();
         int at = this.keys.indexOf("dragon:" + dragon + ":main");
         if (at >= 0) {
            this.navigateTo(at);
         }
      }
   }

   public void openOn(UUID dragon) {
      if (!owned(dragon)) {
         this.pending = dragon;
      } else {
         this.pending = null;
         this.openDragon = dragon;
         this.build();
         int at = this.keys.indexOf("dragon:" + dragon + ":main");
         if (at >= 0) {
            this.currentIndex = at;
         }
      }
   }

   private void pagesChanged(String prefix, NotesPad pad) {
      int page = pad.focusedPage();
      this.build();
      int first = this.shifted.contains(prefix) ? page - Math.floorMod(page, 2) : (page <= 0 ? 0 : (page % 2 == 1 ? page : page - 1));
      int at = this.keys.indexOf(prefix + this.notesKey(prefix, first));
      if (at >= 0) {
         this.currentIndex = at;
      }

      this.currentIndex = Math.min(this.currentIndex, this.spreads.size() - 1);
   }

   public IBookSpread getCurrent() {
      return this.spreads.get(this.currentIndex);
   }

   public List<BookTabs.Tab> tabs() {
      return this.tabs;
   }

   public boolean canGoNext() {
      return this.currentIndex < this.spreads.size() - 1;
   }

   public boolean canGoPrev() {
      return this.currentIndex > 0;
   }

   public void next() {
      if (this.canGoNext()) {
         this.navigateTo(this.currentIndex + 1);
      }
   }

   public void prev() {
      if (this.canGoPrev()) {
         this.navigateTo(this.currentIndex - 1);
      }
   }

   public void navigateTo(int index) {
      if (index >= 0 && index < this.spreads.size() && index != this.currentIndex) {
         IBookSpread from = this.spreads.get(this.currentIndex);
         from.left();
         boolean forward = index > this.currentIndex;
         int sheets = PageTurn.sheetsFor(Math.abs(index - this.currentIndex));
         long gap = PageTurn.gap(sheets);
         this.turningFrom();
         if (this.turningFrom != null && forward == this.turnForward) {
            this.turnSpeed = Math.min(3.0, this.turnSpeed * 1.5);
            long next = Math.max((long)this.turnClock, this.turnStarts.get(this.turnStarts.size() - 1) + 60L);

            for (int i = 0; i < sheets; i++) {
               this.turnStarts.add(next + i * Math.max(gap, 60L));
            }

            this.addPages(this.currentIndex, index, sheets);

            while (this.turnStarts.size() > 8 && this.turnStarts.get(0) + 480L <= this.turnClock) {
               this.turnStarts.remove(0);
               this.turnFronts.remove(0);
               this.turnBacks.remove(0);
            }
         } else {
            this.turningFrom = from;
            this.turnFromIndex = this.currentIndex;
            this.turnForward = forward;
            this.turnStarts.clear();
            this.turnFronts.clear();
            this.turnBacks.clear();

            for (int i = 0; i < sheets; i++) {
               this.turnStarts.add(i * gap);
            }

            this.addPages(this.currentIndex, index, sheets);
            this.turnClock = 0.0;
            this.turnSpeed = 1.0;
            this.turnPassed = 0;
            this.turnTicked = Util.getMillis();
         }

         this.currentIndex = index;
      }
   }

   private void addPages(int from, int to, int sheets) {
      for (int i = 0; i < sheets; i++) {
         this.turnFronts.add(from + (int)Math.round((double)((to - from) * i) / sheets));
         this.turnBacks.add(from + (int)Math.round((double)((to - from) * (i + 1)) / sheets));
      }
   }

   @Nullable
   public IBookSpread turningFrom() {
      if (this.turningFrom == null) {
         return null;
      } else {
         long now = Util.getMillis();
         this.turnClock = this.turnClock + (now - this.turnTicked) * this.turnSpeed;
         this.turnTicked = now;
         if (this.turnClock >= this.turnStarts.get(this.turnStarts.size() - 1) + 480L) {
            this.turningFrom = null;
         }

         return this.turningFrom;
      }
   }

   public boolean turnsForward() {
      return this.turnForward;
   }

   public long[] turnStarts() {
      long[] out = new long[this.turnStarts.size()];

      for (int i = 0; i < out.length; i++) {
         out[i] = this.turnStarts.get(i);
      }

      return out;
   }

   public int[] turnFronts() {
      return this.turnFronts.stream().mapToInt(Integer::intValue).toArray();
   }

   public int[] turnBacks() {
      return this.turnBacks.stream().mapToInt(Integer::intValue).toArray();
   }

   public int turnFromIndex() {
      return this.turnFromIndex;
   }

   public long turnClock() {
      return (long)this.turnClock;
   }

   @Nullable
   public IBookSpread spreadAt(int index) {
      return index >= 0 && index < this.spreads.size() ? this.spreads.get(index) : null;
   }

   public int shownIndex() {
      if (this.turningFrom() == null) {
         return this.currentIndex;
      } else {
         int spreads = this.currentIndex - this.turnFromIndex;
         double length = this.turnStarts.get(this.turnStarts.size() - 1) + 480L;
         int passed = (int)Math.floor(Math.abs(spreads) * Math.min(1.0, this.turnClock / length));
         this.turnPassed = Math.max(this.turnPassed, Math.min(passed, Math.abs(spreads) - 1));
         return this.turnFromIndex + Integer.signum(spreads) * this.turnPassed;
      }
   }

   public void endTurn() {
      this.turningFrom = null;
   }

   public void saveAll() {
      List<NotesPad> all = new ArrayList<>(this.pads.values());
      all.addAll(this.dragonPads.values());

      for (NotesPad pad : all) {
         pad.unfocus();
         pad.save();
      }
   }

   public int getCurrentIndex() {
      return this.currentIndex;
   }

   public int size() {
      return this.spreads.size();
   }

   public int manualStart() {
      return this.keys.indexOf("manual:0");
   }

   public int getTamedDragonsChapterIndex() {
      return Math.max(0, this.keys.indexOf("dragons:0"));
   }

   public int paintedStart() {
      return Math.max(0, this.keys.indexOf("painted:0"));
   }

   public int classStart(DragonClass dragonClass) {
      for (BookTabs.Tab tab : this.tabs) {
         if (tab.dragonClass() == dragonClass) {
            return tab.start();
         }
      }

      return -1;
   }

   public void dumpAllEditors() {
      IdentityHashMap<BookLayoutEditor, Boolean> seen = new IdentityHashMap<>();

      for (IBookSpread spread : this.spreads) {
         if (spread instanceof EditableBookSpread editable) {
            BookLayoutEditor editor = editable.getLayoutEditor();
            if (seen.putIfAbsent(editor, Boolean.TRUE) == null) {
               editor.dump();
            }
         }
      }
   }
}
