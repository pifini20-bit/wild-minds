package com.wildminds.test;

import com.wildminds.Config;
import com.wildminds.ai.LocalModel;
import com.wildminds.villager.ChatTalk;
import com.wildminds.villager.Names;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.GameType;

/**
 * Villagers answering through a local language model (LocalModel), against a stand-in server: with Ollama, the
 * villager's own persona and the player's words go to it, and its answer comes back said (its thinking and marks taken
 * out), the marks acted on (it follows); a missing model is downloaded by itself; an OpenAI-style server is asked as
 * those are (a key sent if set); with no server at all, it answers in its own words. One test at a time (each in an
 * environment of its own, run one after another: the model settings are the server's own).
 */
public class AiTests {
   static void check(GameTestHelper helper, boolean ok, String what) {
      HerdTests.check(helper, ok, what);
   }

   static void use(String provider, String url, String model, String key) {
      Config.get.ai.provider = provider;
      Config.get.ai.url = url;
      Config.get.ai.model = model;
      Config.get.ai.apiKey = key;
      LocalModel.reset();
      LocalModel.check();
   }

   static void restore() {
      use("ollama", "http://127.0.0.1:11434", "llama3.2", "");
   }

   static List<String> answers(GameTestHelper helper, Villager v, int until) {
      // (its answers in a conversation only, not its other words: greetings and the like)
      List<String> heard = new java.util.concurrent.CopyOnWriteArrayList<>();
      java.util.function.BiConsumer<Villager, String> ear = (who, text) -> {
         if (who == v) {
            heard.add(text);
         }
      };
      ChatTalk.ANSWERED.add(ear);
      helper.runAfterDelay(until, () -> ChatTalk.ANSWERED.remove(ear));
      return heard;
   }

   /**
    * The model settings are the whole server's: so one test, its scenes one after another. 1: through Ollama, it answers
    * as itself, its marks acted on; 2: a missing model is downloaded; 3: an OpenAI-style server is asked as those are,
    * with its key; 4: with no server, it answers in its own words.
    */
   @GameTest(environment = "wildminds-test:ai1", maxTicks = 900)
   public void aLocalModelAnswersForThem(GameTestHelper helper) throws Exception {
      FakeModel ollama = new FakeModel();
      ollama.answers.put("/api/tags", "{\"models\":[{\"name\":\"village-brain:latest\"}]}");
      ollama.answers.put("/api/chat", "{\"message\":{\"role\":\"assistant\",\"content\":\"<think>They want me along.</think>The sea? "
         + "Oh, I'd love to see it! Lead the way. [FOLLOW] [LIKE]\"},\"done\":true}");
      FakeModel fresh = new FakeModel();
      fresh.answers.put("/api/tags", "{\"models\":[]}");
      fresh.answers.put("/api/pull", "{\"status\":\"pulling manifest\"}\n{\"status\":\"downloading\",\"total\":100,\"completed\":50}\n{\"status\":\"success\"}\n");
      FakeModel openai = new FakeModel();
      openai.answers.put("/v1/models", "{\"data\":[{\"id\":\"local\"}]}");
      openai.answers.put("/v1/chat/completions", "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"Hmm, a ship? I have never seen one, traveller.\"}}]}");
      Runnable close = () -> {
         ollama.close();
         fresh.close();
         openai.close();
         restore();
      };
      Arena a = new Arena(helper, 30);
      Villager v = a.put(EntityTypes.VILLAGER, 0, 0, m -> true);
      ServerPlayer p = ChatTests.facing(helper, a, v, 0, 3, "sailor");
      v.getGossips().add(p.getUUID(), GossipType.MINOR_POSITIVE, 25);
      List<String> heard = answers(helper, v, 890);
      int[] scene = new int[1];
      String sea = "The sea? Oh, I'd love to see it! Lead the way.";
      String ship = "Hmm, a ship? I have never seen one, traveller.";
      HerdTests.poll(helper, 2, 880, () -> {
         p.lookAt(EntityAnchorArgument.Anchor.EYES, v.getEyePosition());
         switch (scene[0]) {
            case 0 -> {
               use("ollama", ollama.url(), "village-brain", "");
               scene[0] = 1;
            }
            case 1 -> {
               if (LocalModel.state() == LocalModel.State.READY) {
                  ChatTalk.heard(p, "Would you come with me to see the sea?");
                  scene[0] = 2;
               }
            }
            case 2 -> {
               if (heard.contains(sea)) {
                  String sent = ollama.bodies.stream().filter(b -> b.contains("\"messages\"")).findFirst().orElse("");
                  check(helper, ChatTalk.following(v), "its [FOLLOW] done");
                  check(helper, sent.contains("\"model\":\"village-brain\"") && sent.contains(Names.of(v)) && sent.contains("see the sea"),
                     "its persona and the player's words were sent: " + sent);
                  use("ollama", fresh.url(), "village-brain", "");
                  scene[0] = 3;
               }
            }
            case 3 -> {
               if (LocalModel.state() == LocalModel.State.READY) {
                  check(helper, fresh.paths.contains("/api/pull") && fresh.bodies.stream().anyMatch(b -> b.contains("village-brain")), "downloaded: " + fresh.paths);
                  use("openai", openai.url(), "local", "test-key");
                  scene[0] = 4;
               }
            }
            case 4 -> {
               if (LocalModel.state() == LocalModel.State.READY) {
                  ChatTalk.heard(p, "have you ever sailed a ship?");
                  scene[0] = 5;
               }
            }
            case 5 -> {
               if (heard.contains(ship)) {
                  check(helper, openai.paths.contains("/v1/chat/completions") && openai.keys.contains("Bearer test-key"), "asked as OpenAI-style servers are, with the key: "
                     + openai.paths + " " + openai.keys);
                  use("ollama", "http://127.0.0.1:1", "village-brain", "");
                  scene[0] = 6;
               }
            }
            case 6 -> {
               if (LocalModel.state() == LocalModel.State.UNREACHABLE) {
                  ChatTalk.heard(p, "what is 6 times 7?");
                  scene[0] = 7;
               }
            }
            case 7 -> {
               if (heard.stream().anyMatch(l -> l.contains("42"))) {
                  close.run();
                  v.discard();
                  a.done();
                  helper.succeed();
                  return true;
               }
            }
            default -> {
            }
         }

         return false;
      });
      helper.runAfterDelay(885, () -> {
         close.run();
         check(helper, false, "scene " + scene[0] + " never finished: heard " + heard + ", state " + LocalModel.state());
      });
   }
}
