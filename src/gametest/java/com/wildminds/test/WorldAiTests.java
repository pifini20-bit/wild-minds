package com.wildminds.test;

import com.wildminds.ai.LocalModel;
import com.wildminds.village.Realm;
import com.wildminds.world.Bard;
import com.wildminds.world.Storyteller;
import com.wildminds.world.Telling;
import com.wildminds.world.WorldMinds;
import com.wildminds.worldengine.Drives;
import com.wildminds.worldengine.Representation;
import com.wildminds.worldengine.WorldMind;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The World Engine told by a language model (2.10), against a stand-in Ollama server (its own environment: the model
 * settings are the whole server's). With no model, the world's own telling stands, unasked. With one, the world asks it,
 * ahead, to tell the event it foresees (as JSON, with its draft, its bounds and the facts): its name and lines are used,
 * what it says of the event's shape is kept within bounds, and the event, begun, goes as the model told it. A line that
 * loses a placeholder, or a name of the wrong sort, is left as the world drew it.
 */
public class WorldAiTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   static final String TELLING = "{\\\"name\\\":\\\"the Kind Spring\\\",\\\"kind\\\":\\\"\\\",\\\"params\\\":{\\\"strength\\\":7,\\\"reach\\\":30},"
      + "\\\"lines\\\":{\\\"begin\\\":\\\"Green shoots burst from the soil of {place}!\\\",\\\"cry\\\":\\\"A miracle in the fields!\\\","
      + "\\\"end\\\":\\\"{place} will eat well this winter.\\\"}}";

   @GameTest(environment = "wildminds-test:ai2", maxTicks = 600)
   public void aLocalModelTellsTheWorldsEventsWithinTheirBounds(GameTestHelper helper) throws Exception {
      ServerLevel level = helper.getLevel();
      FakeModel ollama = new FakeModel();
      ollama.answers.put("/api/tags", "{\"models\":[{\"name\":\"world-voice:latest\"}]}");
      ollama.answers.put("/api/chat", "{\"message\":{\"role\":\"assistant\",\"content\":\"<think>A kind season.</think>" + TELLING + "\"},\"done\":true}");
      BlockPos c = RealmLifeTests.far(helper, 220000, 0);
      Runnable release = RealmLifeTests.hold(level, c.getX() - 40, c.getZ() - 40, c.getX() + 40, c.getZ() + 40);
      int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, c.getX(), c.getZ());
      BlockPos bell = new BlockPos(c.getX(), ground, c.getZ());
      level.setBlock(bell, Blocks.BELL.defaultBlockState(), 3);
      Realm.Settlement s = Realm.foundAs(level, bell, Realm.Kingdom.ALDERMERE);
      List<BlockPos> wheat = new ArrayList<>();
      for (int x = 5; x <= 7; x++) {
         BlockPos soil = bell.offset(x, -1, 0);
         level.setBlock(soil, Blocks.FARMLAND.defaultBlockState(), 3);
         level.setBlock(soil.above(), Blocks.WHEAT.defaultBlockState(), 3);
         wheat.add(soil.above());
      }

      ServerPlayer p = TestPlayers.inLevel(helper, GameType.CREATIVE, 0.5, 2.0, 0.5, "harvester");
      p.snapTo(bell.getX() + 2.5, bell.getY(), bell.getZ() + 0.5);
      WorldMind mind = WorldMinds.fresh(level, WorldTests.EVEN);
      mind.permits = Drives.QUIET::equals;
      Representation r = mind.look(p);
      r.site(Drives.BELL, bell);
      r.where(s.id(), s.name(), true, true, "");
      Runnable done = () -> {
         mind.reset();
         ollama.close();
         AiTests.restore();
         wheat.forEach(w -> {
            level.setBlock(w, Blocks.AIR.defaultBlockState(), 3);
            level.setBlock(w.below(), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
         });
         level.setBlock(bell, Blocks.AIR.defaultBlockState(), 3);
         Realm.unfound(level, s.id());
         release.run();
      };

      // with no model: the world's own telling, the model unasked
      AiTests.use("ollama", "http://127.0.0.1:1", "world-voice", "");
      Telling own = WorldMinds.foresee(mind, Drives.HARVEST, r, bell);
      check(helper, !own.imagined() && !Bard.on() && !own.name().isEmpty(), "with no model, the world tells it itself: " + own);
      // a line that loses its placeholder, a name of numbers: left as drawn
      Telling checked = Storyteller.draw(mind, Drives.STAR, r, bell);
      String landed = checked.lines().get("landed");
      String name = checked.name();
      Bard.apply(checked, "{\"name\":\"Star 42\",\"params\":{\"size\":-5,\"richness\":\"lots\"},\"lines\":{\"landed\":\"It fell somewhere.\",\"begin\":\"A {colour} light!\"}}");
      check(helper, checked.lines().get("landed").equals(landed) && checked.name().equals(name) && checked.num("size") == 1.0
         && checked.lines().get("begin").indexOf("{colour}") < 0, "what would not do is left as it was drawn, and its shape kept within bounds: " + checked);
      // what a small model (llama3.2, tried for real) gets wrong, put right or left out: the prompt's words copied in, a direction
      // written outright, a chief renamed with the old name left in its lines, a thunderstorm made rain, an animal the land has not
      Telling star = Storyteller.draw(mind, Drives.STAR, r, bell.offset(9, 0, 0));
      Bard.apply(star, "{\"lines\":{\"landed\":\"the draft has ...and crashes down to the North-East, smoking,\"}}");
      check(helper, star.lines().get("landed").equals("...and crashes down to the {dir}, smoking"), "copied words left out, its direction the game's again, "
         + "its trailing comma gone: " + star.lines().get("landed"));
      Telling storm = Storyteller.draw(mind, Drives.STORM, r, bell);
      double thunder = storm.num("thunder");
      Bard.apply(storm, "{\"params\":{\"thunder\":" + (1.0 - thunder) + ",\"minutes\":9}}");
      check(helper, storm.num("thunder") == thunder && storm.num("minutes") == 9.0, "what kind of storm it is stays the world's; how long, the model's: " + storm);
      Telling herd = Storyteller.draw(mind, Drives.MIGRATION, r, bell);
      String herdLine = herd.lines().get("begin");
      check(helper, List.of("minecraft:horse", "minecraft:donkey", "minecraft:sheep").contains(herd.kind()), "a herd of the plains: " + herd);
      Bard.apply(herd, "{\"kind\":\"minecraft:llama\",\"lines\":{\"begin\":\"A herd of llamas comes by to the {dir}.\"}}");
      check(helper, !herd.kind().equals("minecraft:llama") && herd.lines().get("begin").equals(herdLine), "an animal the plains have not, and what was said of it, left: "
         + herd);
      Telling led = null;
      for (int i = 0; i < 60 && (led == null || !led.flag("chief")); i++) {
         led = Storyteller.draw(mind, Drives.RAID, r, bell.offset(i * 13, 0, 0));
      }

      String old = led.name();
      Bard.apply(led, "{\"name\":\"Grimbold Ironfist\",\"lines\":{\"cry\":\"" + old + "! Run!\"}}");
      check(helper, led.name().equals("Grimbold Ironfist") && led.lines().get("cry").equals("{name}! Run!") && led.line("cry").equals("Grimbold Ironfist! Run!"),
         "a chief renamed is named so in every line: " + led);
      int[] stage = new int[1];
      Telling[] asked = new Telling[1];
      HerdTests.poll(helper, 2, 590, () -> {
         switch (stage[0]) {
            case 0 -> {
               AiTests.use("ollama", ollama.url(), "world-voice", "");
               stage[0] = 1;
            }
            case 1 -> {
               if (LocalModel.state() == LocalModel.State.READY) {
                  // foreseen: drawn ahead, the model asked to tell it
                  asked[0] = WorldMinds.foresee(mind, Drives.HARVEST, r, bell);
                  stage[0] = 2;
               }
            }
            case 2 -> {
               if (asked[0].imagined()) {
                  Telling t = asked[0];
                  String sent = ollama.bodies.stream().filter(b -> b.contains("\"messages\"")).reduce((a, b) -> b).orElse("");
                  check(helper, sent.contains("\"format\":\"json\"") && sent.contains("draft") && sent.contains("harvest") && sent.contains(s.name()),
                     "the model is asked for JSON, given the facts and the world's draft: " + sent);
                  check(helper, t.name().equals("the Kind Spring") && t.num("strength") == 3.0 && t.num("reach") == 30.0,
                     "its name used, its shape kept within bounds (strength 7 kept to 3): " + t);
                  check(helper, t.line("begin").equals("Green shoots burst from the soil of " + s.name() + "!"), "its words used: " + t.line("begin"));
                  check(helper, mind.force(Drives.HARVEST, r), "the harvest begins: " + mind.describe());
                  check(helper, WorldMinds.told(mind, Drives.HARVEST) == t, "as it was foreseen");
                  stage[0] = 3;
               }
            }
            default -> {
               mind.tick();
               boolean grown = wheat.stream().allMatch(w -> level.getBlockState(w).getBlock() instanceof CropBlock crop && crop.isMaxAge(level.getBlockState(w)));
               if (grown) {
                  try {
                     WorldMind.Happening h = mind.history().stream().filter(x -> x.what().equals(Drives.HARVEST)).findFirst().orElseThrow();
                     check(helper, h.name().equals("the Kind Spring") && h.said().equals("Green shoots burst from the soil of " + s.name() + "!"),
                        "it is remembered as the model told it: " + h);
                  } finally {
                     done.run();
                  }

                  helper.succeed();
                  return true;
               }
            }
         }

         return false;
      });
      helper.runAfterDelay(595, () -> {
         String state = "stage " + stage[0] + ", model " + LocalModel.state() + ", told " + asked[0] + ", sent " + ollama.paths;
         done.run();
         check(helper, false, "the model tells the harvest: " + state);
      });
   }
}
