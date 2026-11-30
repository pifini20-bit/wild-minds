package com.wildminds.client;

import com.wildminds.smithing.Rune;
import com.wildminds.smithing.RuneEngraving;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class EngravingScreen extends Screen {
   private final ItemStack gear;
   private final long token;
   private final List<Integer> marks;
   private final Button[] choices = new Button[8];
   private List<Rune> matches = Rune.ALL;
   private int first, second, page;
   private boolean choosingFirst;
   private Button lead, tail, back, next;
   private EditBox search;
   private ItemStack preview;

   EngravingScreen(ItemStack gear, long token) {
      super(Component.literal("Engraving Anvil"));
      this.gear = gear.copy();
      this.token = token;
      marks = RuneEngraving.marks(gear);
      first = marks.isEmpty() ? 0 : marks.getLast();
      second = Rune.ALL.stream().mapToInt(Rune::id).filter(id -> id != first && !marks.contains(id)).findFirst().orElseThrow();
      choosingFirst = marks.isEmpty();
   }

   private Button button(String label, int x, int y, int w, Runnable action) {
      return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x,y,w,18).build());
   }
   @Override protected void init() {
      int x = width / 2 - 149, y = height / 2 - 103;
      lead = button("", x+8,y+25,138,() -> selectRole(true));
      tail = button("", x+152,y+25,138,() -> selectRole(false));
      search = addRenderableWidget(new EditBox(font,x+8,y+47,282,16,Component.literal("Search runes")));
      search.setHint(Component.literal("Search name or effect"));
      search.setResponder(value -> { page = 0; refresh(); });
      for (int i=0; i<choices.length; i++) {
         final int index = i;
         choices[i] = button("",x+8+142*(i%2), y+67+19*(i/2),140,() -> {
            int id = matches.get(page*choices.length+index).id();
            if (choosingFirst) {
               if (id == second) second = first;
               first = id;
               selectRole(false);
            }
            else { second = id; refresh(); }
         });
      }
      back = button("<",x+8,y+145,24,() -> { page--; refresh(); });
      next = button(">",x+119,y+145,24,() -> { page++; refresh(); });
      button("Cut · 1 amethyst",x+8,y+183,150,() -> {
         ClientPlayNetworking.send(new RuneEngraving.Cut(token,first,second));
         onClose();
      });
      button("Cancel",x+164,y+183,126,this::onClose);
      refresh();
   }
   private void selectRole(boolean firstRole) {
      choosingFirst = firstRole;
      page = 0;
      search.setValue("");
      refresh();
   }
   private void refresh() {
      String query = search.getValue().strip().toLowerCase(Locale.ROOT);
      matches = Rune.ALL.stream().filter(r -> r.name().toLowerCase(Locale.ROOT).contains(query) || r.affinity(choosingFirst).contains(query)).toList();
      lead.setMessage(Component.literal("From · " + Rune.ALL.get(first).name()));
      lead.active = marks.isEmpty() && !choosingFirst;
      tail.setMessage(Component.literal("To · " + Rune.ALL.get(second).name()));
      tail.active = choosingFirst;
      for (int i=0; i<choices.length; i++) {
         int index = page*choices.length+i;
         Button choice = choices[i];
         choice.visible = index < matches.size();
         if (choice.visible) {
            Rune rune = matches.get(index);
            choice.setMessage(Component.empty().append(rune.glyph()).append("  "+rune.name()));
            choice.active = !marks.contains(rune.id()) && (choosingFirst || rune.id() != first);
         }
      }
      back.active = page > 0;
      next.active = (page+1)*choices.length < matches.size();
      preview = gear.copy();
      RuneEngraving.preview(preview,first,second);
   }
   @Override public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float tick) {
      int x = width/2-149, y = height/2-103, link = Math.max(0,marks.size()-1);
      g.fill(x,y,x+298,y+206,0xff211f29);
      g.item(preview,x+8,y+5);
      g.text(font,title,x+29,y+9,0xfff1dcaa,false);
      g.text(font, RuneEngraving.marks(preview).size()+" / "+RuneEngraving.limit(gear)+" runes",x+204,y+9,0xffe7c6ff,false);
      g.text(font,(page+1)+" / "+Math.max(1,(matches.size()+7)/8),x+55,y+150,0xffe7c6ff,false);
      g.text(font,choosingFirst ? "Choose the leading rune" : "Choose the following rune",x+153,y+150,0xffe7c6ff,false);
      g.text(font,Rune.ALL.get(first).effect(true,link),x+8,y+169,0xffc4e4d4,false);
      g.text(font,Rune.ALL.get(second).effect(false,link),x+152,y+169,0xffc4e4d4,false);
      super.extractRenderState(g,mx,my,tick);
   }
   @Override public boolean isPauseScreen() { return false; }
}
