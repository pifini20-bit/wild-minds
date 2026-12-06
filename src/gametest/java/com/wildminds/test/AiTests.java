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
 * those are (a key sent if set); with no server at all, it answers in its own words; Raon-1 Nano's preset asks its
 * llama.cpp server as its makers advise (thinking off, its sampling), and with thinking on, its thoughts are not said
 * (nor anything when it ran out of room while thinking); Ollama is told not to think. One test at a time (each in an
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
      Config.Ai d = new Config.Ai();
      Config.get.ai.thinking = d.thinking;
      Config.get.ai.thinkingTokens = d.thinkingTokens;
      Config.get.ai.presencePenalty = d.presencePenalty;
      Config.get.ai.temperature = d.temperature;
      use("off", "", "", "");
   }

   /** The last chat request {@code server} was sent. */
   static String lastAsked(FakeModel server) {
      String last = "";
      for (String b : server.bodies) {
         if (b.contains("\"messages\"")) {
            last = b;
         }
      }

      return last;
   }

   /** An OpenAI-style server's answer, as llama.cpp's gives it (its thinking, if told apart, in "reasoning_content"). */
   static String completion(String content, String reasoning, String end) {
      return "{\"choices\":[{\"index\":0,\"finish_reason\":\"" + end + "\",\"message\":{\"role\":\"assistant\",\"content\":\"" + content + "\""
         + (reasoning == null ? "" : ",\"reasoning_content\":\"" + reasoning + "\"") + "}}]}";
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
    * with its key; 4: with no server, it answers in its own words; 5: Raon-1 Nano's preset, as its makers advise; 6: with
    * thinking on, a thought before a closing mark alone is not said, and one cut off is not said at all; 7: Ollama told not
    * to think.
    */
   @GameTest(environment = "wildminds-test:ai1", maxTicks = 1200)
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
      FakeModel raon = new FakeModel();
      raon.answers.put("/v1/models", "{\"object\":\"list\",\"data\":[{\"id\":\"Raon-1-nano\",\"object\":\"model\"}]}");
      String stars = "The stars? My grandmother named every one of them.";
      raon.answers.put("/v1/chat/completions", completion(stars, "The traveller asks about the stars.", "stop"));
      Runnable close = () -> {
         ollama.close();
         fresh.close();
         openai.close();
         raon.close();
         restore();
      };
      Arena a = new Arena(helper, 30);
      Villager v = a.put(com.wildminds.folk.Folk.WILD_FOLK, 0, 0, m -> true);
      ServerPlayer p = ChatTests.facing(helper, a, v, 0, 3, "sailor");
      v.getGossips().add(p.getUUID(), GossipType.MINOR_POSITIVE, 25);
      List<String> heard = answers(helper, v, 1190);
      int[] scene = new int[1];
      String sea = "The sea? Oh, I'd love to see it! Lead the way.";
      String ship = "Hmm, a ship? I have never seen one, traveller.";
      String song = "The one the shepherd hums at dusk, I think.";
      String dream = "Most nights I dream of flying over the fields.";
      HerdTests.poll(helper, 2, 1180, () -> {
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
                  // Raon-1 Nano's preset, on (a stand-in for) KRAFTON's llama.cpp server
                  check(helper, Config.get.ai.preset("raon"), "the raon preset");
                  check(helper, !Config.get.ai.preset("gpt-9"), "no such preset");
                  Config.get.ai.url = raon.url();
                  LocalModel.reset();
                  LocalModel.check();
                  scene[0] = 8;
               }
            }
            case 8 -> {
               if (LocalModel.state() == LocalModel.State.READY) {
                  ChatTalk.heard(p, "do you ever look at the stars?");
                  scene[0] = 9;
               }
            }
            case 9 -> {
               if (heard.contains(stars)) {
                  String sent = lastAsked(raon);
                  check(helper, raon.paths.contains("/v1/chat/completions") && sent.contains("\"model\":\"Raon-1-nano\"")
                     && sent.contains("\"chat_template_kwargs\":{\"enable_thinking\":false}") && sent.contains("\"presence_penalty\":1.5")
                     && sent.contains("\"temperature\":0.1") && !sent.contains("\"think\""), "asked as Raon-1 Nano's makers advise: " + sent);
                  check(helper, heard.stream().noneMatch(l -> l.contains("traveller asks")), "its thinking not said: " + heard);
                  // thinking on: its chat template began the thinking, so the answer holds only the closing mark
                  Config.get.ai.thinking = "on";
                  raon.answers.put("/v1/chat/completions", completion("They ask which song I like best.</think>" + song, null, "stop"));
                  ChatTalk.heard(p, "what is your favourite song?");
                  scene[0] = 10;
               }
            }
            case 10 -> {
               if (heard.contains(song)) {
                  String sent = lastAsked(raon);
                  int room = Math.max(32, Config.get.ai.maxWords * 3) + Config.get.ai.thinkingTokens;
                  check(helper, sent.contains("\"enable_thinking\":true") && sent.contains("\"max_tokens\":" + room), "room to think: " + sent);
                  check(helper, heard.stream().noneMatch(l -> l.contains("which song I like")), "a thought before a closing mark alone not said: " + heard);
                  // cut off while still thinking: nothing of it said (its own words instead)
                  raon.answers.put("/v1/chat/completions", completion("Six sevens, carry the", null, "length"));
                  ChatTalk.heard(p, "what is 6 times 7?");
                  scene[0] = 11;
               }
            }
            case 11 -> {
               if (heard.stream().filter(l -> l.contains("42")).count() >= 2L) {
                  check(helper, heard.stream().noneMatch(l -> l.contains("carry the")), "a thought cut off not said: " + heard);
                  // Ollama, told not to think
                  check(helper, Config.get.ai.preset("ollama"), "the ollama preset");
                  check(helper, Config.get.ai.presencePenalty == 0.0 && "default".equals(Config.get.ai.thinking), "the ollama preset is the defaults");
                  Config.get.ai.thinking = "off";
                  ollama.answers.put("/api/chat", "{\"message\":{\"role\":\"assistant\",\"content\":\"" + dream + "\"},\"done\":true}");
                  use("ollama", ollama.url(), "village-brain", "");
                  scene[0] = 12;
               }
            }
            case 12 -> {
               if (LocalModel.state() == LocalModel.State.READY) {
                  ChatTalk.heard(p, "do you dream at night?");
                  scene[0] = 13;
               }
            }
            case 13 -> {
               if (heard.contains(dream)) {
                  String sent = lastAsked(ollama);
                  check(helper, sent.contains("\"think\":false") && !sent.contains("presence_penalty") && !sent.contains("chat_template_kwargs"),
                     "Ollama told not to think: " + sent);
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
      helper.runAfterDelay(1185, () -> {
         close.run();
         check(helper, false, "scene " + scene[0] + " never finished: heard " + heard + ", state " + LocalModel.state());
      });
   }
}
