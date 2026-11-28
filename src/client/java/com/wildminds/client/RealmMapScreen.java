package com.wildminds.client;

import com.wildminds.village.Realm;
import com.wildminds.village.RealmMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The realm's map, drawn as a mapmaker would on parchment: the sea pale blue and edged in ink; mountains, forests, sand
 * and snow in their washes; each kingdom's country tinted in its colour, the land its settlements hold coloured deeper
 * and bordered; settlements marked by their rank (a dot for a hamlet, a house for a village, a tower for a town, walls
 * for a city), the capital crowned; trade routes dotted along their roads (faint where not yet laid); camps, ruins and
 * landmarks; and you. Scroll to zoom, drag to look about, hover over a mark to read it.
 */
public final class RealmMapScreen extends Screen {
   static final int PARCHMENT = 0xFFE9D9B0;
   static final int PARCHMENT_DARK = 0xFFC9B486;
   static final int FRAME = 0xFF6B4A2B;
   static final int INK = 0xFF3B2A1A;
   static final int INK_SOFT = 0xFF7A6447;
   static final int[] LAND = {
      0xFFE6D5A8, // plain
      0xFF9DBFCB, // water
      0xFFB3A48C, // mountain
      0xFFBFC38E, // forest
      0xFFEFD69B, // sand
      0xFFF4F1E8, // snow
   };
   /** The kingdoms' colours, muted as inks are: Aldermere, Thornwald, Whitecrest, Sunreach, Ambervale. */
   static final int[] KINGDOM = {0xFFD8B640, 0xFF4E7864, 0xFF9088C4, 0xFFE07A2E, 0xFFA8323C};
   static final String[] RANKS = {"hamlet", "village", "town", "city"};

   final RealmMap.Data data;
   int zoom = 1;
   double panX;
   double panZ;
   int left;
   int top;
   int side;

   RealmMapScreen(RealmMap.Data data) {
      super(Component.literal("The Realm"));
      this.data = data;
   }

   /** The map the server sent: opened (or, open already, drawn anew). */
   static void opened(RealmMap.Data d) {
      Minecraft.getInstance().gui.setScreen(new RealmMapScreen(d));
   }

   @Override
   protected void init() {
      // (room below for the legend, on as many lines as the kingdoms' names take at this width)
      int side = Math.max(128, Math.min(this.width - 40, this.height - 58));
      for (int i = 0; i < 3; i++) {
         side = Math.max(128, Math.min(this.width - 40, this.height - 22 - this.below(side) - 4));
      }

      this.side = side;
      this.left = (this.width - this.side) / 2;
      this.top = 22;
   }

   @Override
   public boolean isPauseScreen() {
      return false;
   }

   // ---- where things are

   /** Blocks a pixel of the map is at this zoom. */
   double blocksPerPixel() {
      return (double)(this.data.w() * RealmMap.CELL) / this.side / this.zoom;
   }

   /** The block at the map's middle. */
   double middleX() {
      return this.data.px() + this.panX;
   }

   double middleZ() {
      return this.data.pz() + this.panZ;
   }

   int screenX(double x) {
      return this.left + this.side / 2 + (int)Math.floor((x - this.middleX()) / this.blocksPerPixel());
   }

   int screenY(double z) {
      return this.top + this.side / 2 + (int)Math.floor((z - this.middleZ()) / this.blocksPerPixel());
   }

   double blockX(double sx) {
      return this.middleX() + (sx - this.left - this.side / 2.0) * this.blocksPerPixel();
   }

   double blockZ(double sy) {
      return this.middleZ() + (sy - this.top - this.side / 2.0) * this.blocksPerPixel();
   }

   boolean inside(int sx, int sy) {
      return sx >= this.left && sy >= this.top && sx < this.left + this.side && sy < this.top + this.side;
   }

   /** The cell at block (x, z), or -1 off the map. */
   int cell(double x, double z) {
      int i = (int)Math.floor((x - this.data.x0()) / RealmMap.CELL);
      int j = (int)Math.floor((z - this.data.z0()) / RealmMap.CELL);
      return i < 0 || j < 0 || i >= this.data.w() || j >= this.data.h() ? -1 : this.data.cells()[j * this.data.w() + i] & 0xFF;
   }

   static int blend(int a, int b, float t) {
      int r = (int)Mth.lerp(t, a >> 16 & 255, b >> 16 & 255);
      int g = (int)Mth.lerp(t, a >> 8 & 255, b >> 8 & 255);
      int bl = (int)Mth.lerp(t, a & 255, b & 255);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }

   static int darker(int c, float by) {
      return blend(c, 0xFF000000, by);
   }

   /** A cell's colour on the map: its land, washed in the colour of the kingdom whose country (or held land) it is. */
   static int colour(int c) {
      if (c < 0) {
         return PARCHMENT_DARK;
      }

      int land = LAND[Math.min(LAND.length - 1, c & 7)];
      int k = c >> 3 & 7;
      if (k == 0 || k > KINGDOM.length) {
         return land;
      }

      return blend(land, KINGDOM[k - 1], (c & 64) != 0 ? 0.6F : 0.34F);
   }

   // ---- drawing

   @Override
   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      super.extractBackground(g, mouseX, mouseY, partialTick);
      int l = this.left;
      int t = this.top;
      int s = this.side;
      // the sheet and its frame
      int below = this.below(s);
      g.fill(l - 8, t - 18, l + s + 8, t + s + below + 2, FRAME);
      g.fill(l - 6, t - 16, l + s + 6, t + s + below, PARCHMENT);
      g.fill(l - 1, t - 1, l + s + 1, t + s + 1, INK);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
      super.extractRenderState(g, mouseX, mouseY, partialTick);
      int l = this.left;
      int t = this.top;
      int s = this.side;
      g.centeredText(this.font, this.title, l + s / 2, t - 12, INK);
      this.land(g);
      this.reserved.clear();
      this.countries(g);
      this.roads(g);
      this.marks(g);
      String tip = this.places(g, mouseX, mouseY);
      this.names(g);
      this.you(g);
      this.compass(g, l + s - 14, t + 14);
      this.legend(g, l, t + s + 5);
      if (tip == null) {
         tip = this.markAt(mouseX, mouseY);
      }

      if (this.inside(mouseX, mouseY)) {
         String where = (int)Math.floor(this.blockX(mouseX)) + ", " + (int)Math.floor(this.blockZ(mouseY));
         g.text(this.font, where, l + s - this.font.width(where), t + s + this.below(s) - 11, INK_SOFT, false);
         int c = this.cell(this.blockX(mouseX), this.blockZ(mouseY));
         if (tip == null && c >= 0 && (c >> 3 & 7) > 0) {
            Realm.Kingdom k = Realm.Kingdom.values()[(c >> 3 & 7) - 1];
            tip = ((c & 64) != 0 ? "Held land of " : "The country of ") + k.said;
         }
      }

      if (tip != null) {
         List<FormattedCharSequence> lines = new ArrayList<>();
         for (String line : tip.split("\n")) {
            lines.add(Component.literal(line).getVisualOrderText());
         }

         g.setTooltipForNextFrame(lines, mouseX, mouseY);
      }
   }

   /** The land, row by row: runs of one colour as one stroke; then the coasts and the borders of held land inked. */
   void land(GuiGraphicsExtractor g) {
      int l = this.left;
      int t = this.top;
      int s = this.side;
      double bpp = this.blocksPerPixel();
      // the pixels a row of the map is, at most a cell; at least one
      int step = Math.max(1, (int)Math.floor(RealmMap.CELL / bpp));
      for (int y = t; y < t + s; y += step) {
         int h = Math.min(step, t + s - y);
         double z = this.blockZ(y + h / 2.0);
         int runStart = l;
         int runColour = colour(this.cell(this.blockX(l + 0.5), z));
         for (int x = l + step; ; x += step) {
            boolean end = x >= l + s;
            int c = end ? 0 : colour(this.cell(this.blockX(x + step / 2.0), z));
            if (end || c != runColour) {
               g.fill(runStart, y, Math.min(x, l + s), y + h, runColour);
               runStart = x;
               runColour = c;
            }

            if (end) {
               break;
            }
         }
      }

      // coasts and borders, where a cell meets another of another kind; and where each kingdom's country lies
      for (int y = t; y < t + s; y += step) {
         for (int x = l; x < l + s; x += step) {
            int here = this.cell(this.blockX(x + step / 2.0), this.blockZ(y + step / 2.0));
            if (here < 0) {
               continue;
            }


            int right = x + step < l + s ? this.cell(this.blockX(x + step * 1.5), this.blockZ(y + step / 2.0)) : here;
            int below = y + step < t + s ? this.cell(this.blockX(x + step / 2.0), this.blockZ(y + step * 1.5)) : here;
            if (right >= 0) {
               int ink = this.edge(here, right);
               if (ink != 0) {
                  g.fill(x + step - 1, y, x + step, Math.min(y + step, t + s), ink);
               }
            }

            if (below >= 0) {
               int ink = this.edge(here, below);
               if (ink != 0) {
                  g.fill(x, y + step - 1, Math.min(x + step, l + s), y + step, ink);
               }
            }
         }
      }
   }

   /** The ink between two cells: the coast, a border of held land, or none. */
   int edge(int a, int b) {
      boolean wa = (a & 7) == RealmMap.WATER;
      boolean wb = (b & 7) == RealmMap.WATER;
      if (wa != wb) {
         return 0xFF4F6E7A;
      }

      boolean ha = (a & 64) != 0;
      boolean hb = (b & 64) != 0;
      if (ha || hb) {
         int ka = ha ? a >> 3 & 7 : 0;
         int kb = hb ? b >> 3 & 7 : 0;
         if (ka != kb) {
            int k = Math.max(ka, kb);
            return darker(KINGDOM[Math.min(KINGDOM.length, k) - 1], 0.45F);
         }
      }

      // the border between two kingdoms' countries, in brown ink
      if (!wa && (a >> 3 & 7) != (b >> 3 & 7) && (a >> 3 & 7) > 0 && (b >> 3 & 7) > 0) {
         return 0xFF7A5634;
      }

      return 0;
   }

   /** Where the kingdoms' names are written (settlements' names keep off them): x, y, width, kingdom. */
   final List<int[]> reserved = new ArrayList<>();

   /** The kingdoms' names, on their labels, over all else on the land. */
   void names(GuiGraphicsExtractor g) {
      for (int[] r : this.reserved) {
         int k = r[3];
         String name = Realm.Kingdom.values()[k].said.toUpperCase(java.util.Locale.ROOT);
         int x0 = r[0] + 1;
         int y0 = r[1] + 1;
         int w = r[2] - 2;
         g.fill(x0 - 1, y0 - 1, x0 + w + 1, y0 + 13, darker(KINGDOM[k], 0.5F));
         g.fill(x0, y0, x0 + w, y0 + 12, 0xF2EFE3C2);
         g.text(this.font, name, x0 + 4, y0 + 2, INK, false);
      }
   }

   /**
    * Each kingdom's name on its country, as a mapmaker letters it: in capitals, on a label, about the middle of each
    * sizeable piece of it on the map (a kingdom whose land is in two pieces here is named on each).
    */
   void countries(GuiGraphicsExtractor g) {
      int l = this.left;
      int t = this.top;
      int s = this.side;
      double bpp = this.blocksPerPixel();
      int step = Math.max(1, (int)Math.floor(RealmMap.CELL / bpp));
      int gw = (s + step - 1) / step;
      int[] grid = new int[gw * gw];
      int land = 0;
      for (int gy = 0; gy < gw; gy++) {
         for (int gx = 0; gx < gw; gx++) {
            int c = this.cell(this.blockX(l + gx * step + step / 2.0), this.blockZ(t + gy * step + step / 2.0));
            int k = c >= 0 && (c & 7) != RealmMap.WATER ? c >> 3 & 7 : 0;
            grid[gy * gw + gx] = k >= 1 && k <= KINGDOM.length ? k : 0;
            land += grid[gy * gw + gx] > 0 ? 1 : 0;
         }
      }

      boolean[] seen = new boolean[grid.length];
      List<int[]> pieces = new ArrayList<>();
      java.util.ArrayDeque<Integer> todo = new java.util.ArrayDeque<>();
      List<Integer> members = new ArrayList<>();
      for (int i = 0; i < grid.length; i++) {
         if (seen[i] || grid[i] == 0) {
            continue;
         }

         // (one piece of a kingdom's land: its cells joined side to side)
         int k = grid[i];
         members.clear();
         seen[i] = true;
         todo.add(i);
         long sx = 0;
         long sy = 0;
         while (!todo.isEmpty()) {
            int c = todo.poll();
            members.add(c);
            sx += c % gw;
            sy += c / gw;
            int cx = c % gw;
            int cy = c / gw;
            for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
               int nx = cx + d[0];
               int ny = cy + d[1];
               int n = ny * gw + nx;
               if (nx >= 0 && ny >= 0 && nx < gw && ny < gw && !seen[n] && grid[n] == k) {
                  seen[n] = true;
                  todo.add(n);
               }
            }
         }

         if (members.size() < Math.max(12, land / 25)) {
            continue;
         }

         // (its middle; if that is not its own land, the cell of it nearest the middle)
         double mx = (double)sx / members.size();
         double my = (double)sy / members.size();
         int best = members.getFirst();
         double bd = Double.MAX_VALUE;
         for (int c : members) {
            double d = (c % gw - mx) * (c % gw - mx) + (c / gw - my) * (c / gw - my);
            if (d < bd) {
               bd = d;
               best = c;
            }
         }

         pieces.add(new int[] {members.size(), k, l + (best % gw) * step + step / 2, t + (best / gw) * step + step / 2});
      }

      // (the biggest pieces lettered first; a smaller one's name only where there is room for it)
      pieces.sort((a, b) -> Integer.compare(b[0], a[0]));
      Minecraft mc = Minecraft.getInstance();
      int px = this.screenX(mc.player != null ? mc.player.getX() : this.data.px());
      int py = this.screenY(mc.player != null ? mc.player.getZ() : this.data.pz());
      for (int[] piece : pieces) {
         int k = piece[1] - 1;
         String name = Realm.Kingdom.values()[k].said.toUpperCase(java.util.Locale.ROOT);
         int w = this.font.width(name) + 8;
         int x0 = Mth.clamp(piece[2] - w / 2, l + 2, l + s - w - 2);
         int y0 = Mth.clamp(piece[3] - 6, t + 2, t + s - 14);
         // (not over where you stand: a little below you, or above near the bottom)
         if (px >= x0 - 8 && px <= x0 + w + 8 && py >= y0 - 10 && py <= y0 + 22) {
            y0 = Mth.clamp(py + 24 + 12 < t + s ? py + 24 : py - 36, t + 2, t + s - 14);
         }

         boolean room = true;
         for (int[] o : this.reserved) {
            if (x0 - 1 < o[0] + o[2] + 4 && o[0] < x0 + w + 5 && y0 - 1 < o[1] + 18 && o[1] < y0 + 17) {
               room = false;
               break;
            }
         }

         if (!room) {
            continue;
         }

         this.reserved.add(new int[] {x0 - 1, y0 - 1, w + 2, k});
      }
   }

   /** The trade routes, dotted along their roads: dark where laid all the way, faint where still being laid. */
   void roads(GuiGraphicsExtractor g) {
      double bpp = this.blocksPerPixel();
      double gap = Math.max(3.0, 4.0 * bpp);
      for (RealmMap.Road r : this.data.roads()) {
         int[] p = r.trail();
         int colour = r.done() ? 0xFF6E4A24 : 0x996E4A24;
         double carry = 0.0;
         for (int k = 0; k + 3 < p.length; k += 2) {
            double x1 = p[k];
            double z1 = p[k + 1];
            double x2 = p[k + 2];
            double z2 = p[k + 3];
            double len = Math.sqrt((x2 - x1) * (x2 - x1) + (z2 - z1) * (z2 - z1));
            for (double d = carry; d < len; d += gap) {
               double f = len == 0 ? 0 : d / len;
               int sx = this.screenX(x1 + (x2 - x1) * f);
               int sy = this.screenY(z1 + (z2 - z1) * f);
               if (this.inside(sx, sy)) {
                  g.fill(sx, sy, sx + 1, sy + 1, colour);
               }

               carry = d + gap - len;
            }
         }
      }
   }

   /** Camps (crossed blades in red), ruins (a broken tower in grey) and landmarks (a standing stone in blue); faded once cleared. */
   void marks(GuiGraphicsExtractor g) {
      for (RealmMap.Mark m : this.data.marks()) {
         int x = this.screenX(m.x());
         int y = this.screenY(m.z());
         if (!this.inside(x, y)) {
            continue;
         }

         int a = m.cleared() ? 0x77000000 : 0xFF000000;
         switch (m.kind()) {
            case 1 -> {
               int c = a | 0xA02020;
               for (int i = -2; i <= 2; i++) {
                  g.fill(x + i, y + i, x + i + 1, y + i + 1, c);
                  g.fill(x + i, y - i, x + i + 1, y - i + 1, c);
               }
            }
            case 2 -> {
               int c = a | 0x4A4A4A;
               g.fill(x - 2, y - 3, x + 2, y + 3, c);
               g.fill(x - 1, y - 3, x, y - 2, a | 0xC9B486);
               g.fill(x - 1, y, x + 1, y + 2, a | 0x1A1A1A);
            }
            default -> {
               int c = a | 0x3A5A8A;
               g.fill(x - 1, y - 3, x + 1, y + 2, c);
               g.fill(x - 2, y + 2, x + 2, y + 3, c);
            }
         }
      }
   }

   /** What a camp, ruin or landmark under the mouse is, or null. */
   String markAt(int mx, int my) {
      for (RealmMap.Mark m : this.data.marks()) {
         int x = this.screenX(m.x());
         int y = this.screenY(m.z());
         if (Math.abs(mx - x) <= 3 && Math.abs(my - y) <= 3) {
            String what = switch (m.kind()) {
               case 1 -> "Bandit camp";
               case 2 -> "Ruin";
               default -> "Landmark";
            };
            return what + (m.cleared() ? (m.kind() == 0 ? "" : " (cleared)") : "") + "\n" + m.x() + ", " + m.z();
         }
      }

      return null;
   }

   /** The settlements, marked by rank, the bigger ones named (the greater first, none written over another); what the one
    * under the mouse is, or null. */
   String places(GuiGraphicsExtractor g, int mx, int my) {
      String tip = null;
      List<RealmMap.Place> ordered = new ArrayList<>(this.data.places());
      ordered.sort((a, b) -> Integer.compare(a.rank(), b.rank()));
      List<int[]> labels = new ArrayList<>();
      for (RealmMap.Place p : ordered) {
         int x = this.screenX(p.x());
         int y = this.screenY(p.z());
         if (!this.inside(x, y)) {
            continue;
         }

         int k = p.kingdom() >= 1 && p.kingdom() <= KINGDOM.length ? KINGDOM[p.kingdom() - 1] : INK_SOFT;
         int r = this.mark(g, x, y, p.rank(), k);
         if (p.capital()) {
            // a crown above it
            int cy = y - r - 4;
            g.fill(x - 3, cy + 1, x + 4, cy + 3, 0xFFE0B020);
            g.fill(x - 3, cy, x - 2, cy + 1, 0xFFE0B020);
            g.fill(x, cy - 1, x + 1, cy + 1, 0xFFE0B020);
            g.fill(x + 3, cy, x + 4, cy + 1, 0xFFE0B020);
         }

         boolean named = p.capital() || p.rank() >= 2 || p.rank() == 1 && this.zoom >= 2 || this.zoom >= 4;
         if (named) {
            int w = this.font.width(p.name());
            int tx = Mth.clamp(x - w / 2, this.left + 1, this.left + this.side - w - 1);
            int ty = y + r + 2;
            if (ty + 9 < this.top + this.side) {
               labels.add(new int[] {(p.capital() ? 100 : 0) + p.rank(), tx, ty, w, ordered.indexOf(p)});
            }
         }

         if (Math.abs(mx - x) <= r + 1 && Math.abs(my - y) <= r + 1) {
            String rank = RANKS[Mth.clamp(p.rank(), 0, RANKS.length - 1)];
            String kingdom = p.kingdom() >= 1 && p.kingdom() <= 5 ? Realm.Kingdom.values()[p.kingdom() - 1].said : "no kingdom";
            tip = p.name() + "\n" + (p.capital() ? "The capital of " + kingdom : Character.toUpperCase(rank.charAt(0)) + rank.substring(1) + " of " + kingdom)
               + "\n" + p.x() + ", " + p.z();
         }
      }

      labels.sort((a, b) -> Integer.compare(b[0], a[0]));
      List<int[]> written = new ArrayList<>(this.reserved);
      for (int[] lb : labels) {
         boolean clear = true;
         for (int[] o : written) {
            if (lb[1] < o[0] + o[2] + 2 && o[0] < lb[1] + lb[3] + 2 && lb[2] < o[1] + 10 && o[1] < lb[2] + 10) {
               clear = false;
               break;
            }
         }

         if (clear) {
            RealmMap.Place p = ordered.get(lb[4]);
            g.text(this.font, p.name(), lb[1], lb[2], p.capital() ? 0xFF5A1E0A : INK, false);
            written.add(new int[] {lb[1], lb[2], lb[3]});
         }
      }

      return tip;
   }

   /** A settlement's mark by its rank, in its kingdom's colour, edged in ink; how far it reaches from its middle. */
   int mark(GuiGraphicsExtractor g, int x, int y, int rank, int colour) {
      switch (rank) {
         case 0 -> {
            g.fill(x - 2, y - 2, x + 2, y + 2, INK);
            g.fill(x - 1, y - 1, x + 1, y + 1, colour);
            return 2;
         }
         case 1 -> {
            // a house: a square under a roof
            g.fill(x - 3, y - 1, x + 4, y + 4, INK);
            g.fill(x - 2, y, x + 3, y + 3, colour);
            g.fill(x - 2, y - 2, x + 3, y - 1, INK);
            g.fill(x - 1, y - 3, x + 2, y - 2, INK);
            g.fill(x, y - 4, x + 1, y - 3, INK);
            return 4;
         }
         case 2 -> {
            // a town: a wall with a tower
            g.fill(x - 5, y - 1, x + 6, y + 5, INK);
            g.fill(x - 4, y, x + 5, y + 4, colour);
            g.fill(x - 2, y - 5, x + 3, y, INK);
            g.fill(x - 1, y - 4, x + 2, y, colour);
            g.fill(x - 2, y - 6, x - 1, y - 5, INK);
            g.fill(x + 2, y - 6, x + 3, y - 5, INK);
            return 6;
         }
         default -> {
            // a city: walls and three towers
            g.fill(x - 7, y - 3, x + 8, y + 6, INK);
            g.fill(x - 6, y - 2, x + 7, y + 5, colour);
            for (int tx : new int[] {-7, -1, 5}) {
               g.fill(x + tx, y - 7, x + tx + 3, y - 2, INK);
               g.fill(x + tx + 1, y - 6, x + tx + 2, y - 2, colour);
            }

            g.fill(x - 1, y + 1, x + 2, y + 5, INK);
            return 8;
         }
      }
   }

   /** Where you stand, and the way you face. */
   void you(GuiGraphicsExtractor g) {
      Minecraft mc = Minecraft.getInstance();
      double x = mc.player != null ? mc.player.getX() : this.data.px();
      double z = mc.player != null ? mc.player.getZ() : this.data.pz();
      int sx = this.screenX(x);
      int sy = this.screenY(z);
      if (!this.inside(sx, sy)) {
         return;
      }

      g.fill(sx - 3, sy - 3, sx + 4, sy + 4, INK);
      g.fill(sx - 2, sy - 2, sx + 3, sy + 3, 0xFFFFFFFF);
      g.fill(sx - 1, sy - 1, sx + 2, sy + 2, 0xFFC02020);
      if (mc.player != null) {
         float yaw = mc.player.getYRot() * (float)(Math.PI / 180.0);
         for (int i = 4; i <= 7; i++) {
            int dx = Math.round(-Mth.sin(yaw) * i);
            int dz = Math.round(Mth.cos(yaw) * i);
            g.fill(sx + dx, sy + dz, sx + dx + 1, sy + dz + 1, 0xFFC02020);
         }
      }
   }

   /** North, as a map shows it. */
   void compass(GuiGraphicsExtractor g, int x, int y) {
      g.fill(x - 7, y - 7, x + 8, y + 8, 0xAAE9D9B0);
      g.fill(x, y - 6, x + 1, y + 7, INK_SOFT);
      g.fill(x - 6, y, x + 7, y + 1, INK_SOFT);
      g.fill(x - 1, y - 5, x + 2, y - 1, 0xFFA02020);
      g.centeredText(this.font, "N", x + 1, y - 17, INK);
   }

   /** The kingdoms' colours, and what the marks mean. */
   void legend(GuiGraphicsExtractor g, int x, int y) {
      int at = x;
      int line = y;
      for (int k = 0; k < KINGDOM.length; k++) {
         String name = Realm.Kingdom.values()[k].said;
         int w = 10 + this.font.width(name);
         if (at > x && at + w > x + this.side) {
            at = x;
            line += 11;
         }

         g.fill(at, line + 1, at + 7, line + 8, INK);
         g.fill(at + 1, line + 2, at + 6, line + 7, KINGDOM[k]);
         g.text(this.font, name, at + 10, line, INK, false);
         at += w + 8;
      }

      String help = this.side >= 260 ? "Scroll to zoom, drag to look about" : "Scroll: zoom; drag: look";
      g.text(this.font, help, x, line + 12, INK_SOFT, false);
   }

   /** How many lines the kingdoms' names take under a map {@code side} wide. */
   int legendLines(int side) {
      int lines = 1;
      int at = 0;
      for (Realm.Kingdom k : Realm.Kingdom.values()) {
         int w = 10 + this.font.width(k.said);
         if (at > 0 && at + w > side) {
            at = 0;
            lines++;
         }

         at += w + 8;
      }

      return lines;
   }

   /** The parchment below a map {@code side} wide: the legend's lines, the help and the coordinates. */
   int below(int side) {
      return 5 + this.legendLines(side) * 11 + 14;
   }

   // ---- moving about

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      int before = this.zoom;
      if (scrollY > 0 && this.zoom < 8) {
         this.zoom *= 2;
      } else if (scrollY < 0 && this.zoom > 1) {
         this.zoom /= 2;
      }

      double limit = RealmMap.RADIUS * (1.0 - 1.0 / this.zoom);
      this.panX = Mth.clamp(this.panX, -limit, limit);
      this.panZ = Mth.clamp(this.panZ, -limit, limit);

      return before != this.zoom || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (this.zoom > 1) {
         double limit = RealmMap.RADIUS * (1.0 - 1.0 / this.zoom);
         this.panX = Mth.clamp(this.panX - dx * this.blocksPerPixel(), -limit, limit);
         this.panZ = Mth.clamp(this.panZ - dy * this.blocksPerPixel(), -limit, limit);
         return true;
      }

      return super.mouseDragged(event, dx, dy);
   }
}
