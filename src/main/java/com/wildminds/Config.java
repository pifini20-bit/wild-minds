package com.wildminds;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Wild Minds' settings, in config/wildminds.json (written with the defaults the first time; /wildminds set changes one
 * and saves it, /wildminds reload reads the file again).
 */
public final class Config {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("wildminds.json");
   public static Config get = new Config();

   public Animals animals = new Animals();
   public Villagers villagers = new Villagers();
   public Memory memory = new Memory();
   public Ai ai = new Ai();
   public Jobs jobs = new Jobs();
   public Villages villages = new Villages();
   public World world = new World();

   /**
    * The World Engine (2.9): the world has a mind of its own, in charge of what happens in it. Its temper is drawn from
    * the world's seed; its pressures build (tension through quiet, the sky's pressure through fair weather, wonder,
    * bounty from players' hardship, trade along the roads) and its events answer them, one at a time, each about a player.
    */
   public static final class World {
      /** Whether the world has a mind at all (off: nothing of this happens, and caravans set out by the clock, as before). */
      public boolean enabled = true;
      /** How often things happen (1 as made; 2 twice as often; 0 never). */
      public double eventRate = 1.0;
      /** Storms: the sky's pressure builds in fair weather, and a storm breaks (not if the weather game rule is off). */
      public boolean storms = true;
      /** Raids: tension builds through quiet, and a bandit camp's bandits march on its settlement (not on Peaceful). */
      public boolean raids = true;
      /** Migrations: a herd of the land's animals passes by someone out in the wild, by day. */
      public boolean migrations = true;
      /** Falling stars: by night a star falls near someone under the open sky, and leaves a small crater with ore in it. */
      public boolean fallingStars = true;
      /** A falling star digs a crater where it lands (only ever in untouched ground outside any settlement); off: its ore lies on the ground. */
      public boolean craters = true;
      /** Harvests: those having a hard time are sent a boon: the crops of the settlement they are in come up fast. */
      public boolean harvests = true;
      /** The world sets caravans out on the roads (off: they set out by the clock, as before). */
      public boolean caravans = true;
      /** Players near are told of what happens (a storm breaking, bandits on the march, a star falling). */
      public boolean announce = true;
      /**
       * The local language model (the ai settings: Ollama by default) tells the world's events: it gives each its shape
       * (within the bounds the world's own drawing keeps to), a name and its words. Asked ahead, as an event builds. Without
       * the model, or with this off, the world draws and tells them itself.
       */
      public boolean ai = true;
      /** The world's temper, set instead of drawn from its seed: each side 0 to 1, or -1 for drawn. */
      public WorldTemper temper = new WorldTemper();
   }

   /** Each side of the world's temper (World Engine): -1 drawn from the world's seed, or 0 to 1 set. */
   public static final class WorldTemper {
      public double wrath = -1.0;
      public double mercy = -1.0;
      public double restlessness = -1.0;
      public double whimsy = -1.0;
      public double order = -1.0;
      public double caprice = -1.0;

      public float[] values() {
         return new float[] {(float)this.wrath, (float)this.mercy, (float)this.restlessness, (float)this.whimsy, (float)this.order, (float)this.caprice};
      }
   }

   /** The villages: workshops in those the world makes, and villages that grow. */
   public static final class Villages {
      /** The game's villages have Wild Minds' workshops among their houses (a bakery, a carpenter's workshop, an apiary...). */
      public boolean workshops = true;
      /** How often a workshop is chosen for a house (the game's own houses weigh 2 or 3 each; a village has about 90 in all). */
      public int workshopWeight = 2;
      /**
       * A village with a workstation no one works at, no one free to take it up and no bed to spare votes on building a
       * house; if the vote carries, a builder builds it and a newcomer moves in to take up the work.
       */
      public boolean growth = true;
      /** How fast a house goes up (1 as made; 2 twice as fast). */
      public double buildSpeed = 1.0;
      /**
       * The structure library (data/wildminds/library, made with tools/library.py from exported builds): its homes and
       * workshops in new villages; growing villages build its homes for families, its workshops for trades they lack, its
       * town buildings once they are towns, and a capital's hall.
       */
      public boolean library = true;
      /**
       * Territories: each settlement holds land about its bell, more as it grows (a hamlet 3 chunks each way, a village 5,
       * a town 7, a city 10); players crossing are told; its people mind their buildings being broken; plots of it are for
       * sale.
       */
      public boolean territories = true;
      /** Where a road leaves a settlement's land, a border post: a fence post with a banner of its kingdom. */
      public boolean borderPosts = true;
      /** How far settlements' lands reach (1 as made; 2 twice as far). */
      public double landSize = 1.0;
      /** What a plot of a village's land costs, in emeralds (more in a town or a city, and in the capital; half for a knight). */
      public int plotPrice = 6;
      /**
       * The realm's pyramid (2.7): a settlement rises only on what is beneath it. A village wants farms (homesteads, or its
       * farmers' plots), a town wants farms and settlements of its kingdom about it, a city wants towns about it; a
       * kingdom has at most so many towns and cities. Families move out to found homesteads in their village's land.
       */
      public boolean pyramid = true;
      /** Towns a kingdom may have at most (cities, and its capital, besides). */
      public int maxTowns = 12;
      /** Cities a kingdom may have at most. */
      public int maxCities = 3;
      /** Settlements are joined by roads to the next greater one of their kingdom, laid as the land between is explored; caravans travel them. */
      public boolean tradeRoutes = true;
      /** Each settlement a landmark, or a danger near it (a bandit camp); each town a ruin out in the wild, over a crypt. */
      public boolean wilds = true;
      /**
       * Kingdoms hold countries of their own (2.8), each whole, not a scatter of every patch of their kind of land: a
       * settlement is of the kingdom whose country it stands in. Off: of the kingdom whose kind of village its own patch grows.
       */
      public boolean kingdomRegions = true;
      /** How big the kingdoms' countries are: 1, heartlands about two thousand blocks across (2: twice as wide). */
      public double kingdomSize = 1.0;
      /**
       * What villages build, and the landmarks, camps and ruins about them, settle into the land (2.8): trees in the way
       * cleared, footings carried down in the ground's own earth and stone, the ground sloped up or down to meet them, the
       * land's own grass, flowers, ferns, snow or sand about them; ruins mossy and cracked.
       */
      public boolean blend = true;
      /**
       * A villager whose work calls for a station its workshop lacks (a furnace, an anvil, water...) builds one by its
       * workstation, in a village, from materials its village's suppliers bring.
       */
      public boolean smithies = true;
      /**
       * Market day: those with things ready set up stalls about the bell and sell them a quarter cheaper, from morning to
       * mid-afternoon, every {@code marketEvery} days; a wandering trader may come to buy.
       */
      public boolean market = true;
      /**
       * Settlements and kingdoms: every village is named and belongs to a kingdom by its land (Aldermere, Thornwald,
       * Whitecrest, Sunreach, Ambervale); a player coming into one sees its name.
       */
      public boolean kingdoms = true;
      /**
       * The crown: each kingdom's biggest settlement (with at least {@code crownMinimum} grown villagers) is its capital,
       * and its most respected villager is crowned Sovereign there, with a Hand and a Commander; heirs succeed.
       */
      public boolean crown = true;
      public int crownMinimum = 6;
      /** The Sovereign decrees a feast or a market day now and then. */
      public boolean decrees = true;
      /** How well a player must stand with the Sovereign (its reputation of them) to be knighted. */
      public int knightStanding = 20;
      public int marketEvery = 7;
      public boolean marketTraders = true;
   }

   /** Villagers' work: what they make at their workstations, orders players place with them, how many may share a trade. */
   public static final class Jobs {
      /** At most this many villagers in one village take the same trade (0: no limit). Those already employed keep theirs. */
      public int limit = 2;
      /** How far (blocks) a villager looks for others of a trade when it counts them for the limit. */
      public int limitRadius = 64;
      /** They really make things at their workstations, while at work (a smith tools and weapons, a baker bread...). */
      public boolean crafting = true;
      /** Players can ask them in chat to make something, for emeralds; they make it and hand it over. */
      public boolean orders = true;
      /**
       * Right-clicking a villager that makes things opens its workshop counter (players with Wild Minds): pick the kind of
       * thing and its material, see how it is made, order it and watch it made. Sneak and right-click for its classic trades.
       */
      public boolean counter = true;
      /**
       * Children watch the village's workers at work and learn their trades (taking one up, they start as apprentices or
       * journeymen); novices working near a master of their trade learn from them and rise in it.
       */
      public boolean apprentices = true;
      /** A chest or barrel by a workstation: they make things from what is in it, and put what they make in it. */
      public boolean useChests = true;
      /** How many things of their own each keeps ready to sell. */
      public int stock = 4;
      /** How fast they work (1 as made; 2 twice as fast). */
      public double speed = 1.0;
      /**
       * A village's miner brings the others their iron, coal, stone (and more, as it gains skill), its lumberjack their
       * wood; they make things with what they are brought, and wait for it. Without a miner or lumberjack, they fetch
       * their own (slower).
       */
      public boolean supplyChain = true;
      /** Lumberjacks fell trees that grew near their chopping block (never placed logs), and plant saplings in their place. */
      public boolean fellTrees = true;
      /** Shepherds shear the sheep about their loom; miners go out to ore lying open near the village and dig it. */
      public boolean trips = true;
      /**
       * Their work goes step by step, each at its own station near the workstation (a smith heats the iron at a furnace,
       * hammers it at an anvil, quenches it in water...); without the station, they make do at the workstation, slower.
       */
      public boolean steps = true;
      /** What they make comes out crude, common, fine, superior or a masterwork, as their skill, workshop and luck allow. */
      public boolean quality = true;
      /** Now and then something goes wrong (a blade warps, bread burns) and a step is done again. */
      public boolean mishaps = true;
      /** A player who crouches and uses the block a villager is working at lends a hand: the work goes quicker and better. */
      public boolean helping = true;
      /**
       * Villagers get better at their trade by working at it (each thing made, each haul, each house built), not only by
       * trading: new work teaches more than the same again, a master beside them more still. They rise the game's own way,
       * at most a level a day by their own work. Between jobs they now and then work a practice piece.
       */
      public boolean practice = true;
      /** How fast they learn by their own work (1 as made: a novice in a day or so, a master in weeks). */
      public double learning = 1.0;
   }

   /**
    * Villagers' conversation by a language model running on this computer (or this network), so they answer whatever
    * a player says. Nothing leaves the machine the model runs on.
    */
   public static final class Ai {
      /** "ollama" (Ollama), "openai" (any server with the OpenAI chat API: LM Studio, llama.cpp, KoboldCpp...), or "off". */
      public String provider = "ollama";
      /** Where the model server is. */
      public String url = "http://127.0.0.1:11434";
      /** A key, for an OpenAI-style service that wants one (a hosted free tier, say); empty for a local server. */
      public String apiKey = "";
      /** Which model (for Ollama, as `ollama pull` names it). */
      public String model = "llama3.2";
      /** With Ollama: download the model by itself if it is not there yet. */
      public boolean autoDownload = true;
      /** How long a villager's answers may be (words, about). */
      public int maxWords = 40;
      /** How inventive their answers are (0 to 1.5). */
      public double temperature = 0.8;
      /** How long to wait for an answer before a villager uses its own words (seconds). */
      public int timeoutSeconds = 40;
   }

   /** What creatures remember. */
   public static final class Memory {
      /** They remember players (and villagers their friends) across saving and loading the world. */
      public boolean persistent = true;
   }

   /** The animals' minds. */
   public static final class Animals {
      /** Whether animals run on their minds at all. */
      public boolean enabled = true;
      /** Which animals (their ids); only these. */
      public List<String> mobs = new ArrayList<>(List.of("minecraft:cow", "minecraft:mooshroom", "minecraft:sheep", "minecraft:pig",
         "minecraft:chicken", "minecraft:horse", "minecraft:donkey", "minecraft:mule", "minecraft:llama", "minecraft:trader_llama",
         "minecraft:rabbit", "minecraft:wolf", "minecraft:fox", "minecraft:polar_bear", "minecraft:panda", "minecraft:cat",
         "minecraft:ocelot", "minecraft:turtle"));
      /** Herds keep together: they stroll as a herd, following the boldest, and strays go back to it. */
      public boolean herding = true;
      /** Fear spreads through a herd: when some run, the rest run with them. */
      public boolean stampede = true;
      /** Their mind decides whether a hurt animal flees (the timid run, the bold may stand), not blind panic. */
      public boolean replacePanic = true;
      /** Strangers too close make them step away (until they grow used to them; never someone holding their food). */
      public boolean personalSpace = true;
      /** Curious ones come to look at strangers, from a careful distance. */
      public boolean curiosity = true;
      /** Animals that can fight turn on those who anger them, and on those who hurt their kin. */
      public boolean fightBack = true;
      /** The young play, chasing their kin. */
      public boolean play = true;
      /** They gather and rest at night. */
      public boolean rest = true;
      /** Grazers get hungry and graze (together, as a herd); grass-eaters on grass, chickens peck, pigs root. */
      public boolean grazing = true;
      /** They get thirsty and go to water to drink. */
      public boolean drinking = true;
      /** Prey fear their hunters on sight: sheep and rabbits wolves, chickens foxes and cats. */
      public boolean predators = true;
      /** Parents guard their young: anger at what threatens or hurts them. */
      public boolean protectYoung = true;
      /** A mark over an animal's head when its mood changes ("!" startled, "?" curious, a note at play, "z" resting). */
      public boolean emotes = true;
   }

   /** The villagers. */
   public static final class Villagers {
      /** "people": they behave like people (the rest of these settings); "vanilla": as the game has them. */
      public String mode = "people";
      /** They stop to talk with one another: facing each other, taking turns, nodding. */
      public boolean conversations = true;
      /** How often they talk (1 as made; 0 never; 2 twice as often). */
      public double chattiness = 1.0;
      /** They greet players they know when they come by (and look warily at those they dislike). */
      public boolean greetings = true;
      /** They look back at a player who looks at them. */
      public boolean eyeContact = true;
      /** They step aside from someone standing in them, and grow annoyed if it keeps happening. */
      public boolean personalSpace = true;
      /** In danger they run for home or for the others, purposefully, warn those near, and wait there, not scatter. */
      public boolean seekSafety = true;
      /** They remember who hurt them or their neighbours, and keep away from them. */
      public boolean rememberAttackers = true;
      /** They mourn a neighbour who dies before them. */
      public boolean mourning = true;
      /**
       * Families: good friends court and marry at the bell (the village gathered), share a family name, and have
       * children who know their parents; parents call their children home at dusk and run to them when they are hurt.
       */
      public boolean families = true;
      /** Lunch and supper eaten together, from what the village's cooks have made; with none to be had, they go hungry. */
      public boolean meals = true;
      /** A villager short of a material nobody in its village brings asks players for it, and pays for it. */
      public boolean requests = true;
      /** Each walks at their own pace: brisk or unhurried, by their temper. */
      public boolean personalPace = true;
      /** They speak: speech bubbles over their heads (drawn by players' clients that have Wild Minds). */
      public boolean dialogue = true;
      /** How often they talk to themselves at work, at play and at leisure (1 as made; 0 never). */
      public double chatter = 1.0;
      /** Players can talk with them in chat: look at one (or say its name) and say something; it answers. */
      public boolean chat = true;
      /** Their answers also go into the chat of players near (as well as over their heads). */
      public boolean chatLines = true;
      /** Players with Wild Minds see each villager's name, trade, mood and what they are doing (looking at them). */
      public boolean statusTags = true;
   }

   public boolean people() {
      return "people".equalsIgnoreCase(this.villagers.mode);
   }

   public static void load() {
      try {
         if (Files.exists(FILE)) {
            Config c = GSON.fromJson(Files.readString(FILE), Config.class);
            if (c != null) {
               get = c;
            }
         }

         save();
      } catch (IOException | RuntimeException e) {
         WildMinds.LOGGER.warn("Wild Minds: could not read {}, using the defaults: {}", FILE, e.toString());
         get = new Config();
      }
   }

   public static void save() {
      try {
         Files.createDirectories(FILE.getParent());
         Files.writeString(FILE, GSON.toJson(get));
      } catch (IOException e) {
         WildMinds.LOGGER.warn("Wild Minds: could not write {}: {}", FILE, e.toString());
      }
   }

   /** The setting at {@code path} ("villagers.mode"), as text; null if there is none. */
   public static String read(String path) {
      JsonElement at = GSON.toJsonTree(get);
      for (String part : path.split("\\.")) {
         if (!at.isJsonObject() || !at.getAsJsonObject().has(part)) {
            return null;
         }

         at = at.getAsJsonObject().get(part);
      }

      return at.toString();
   }

   /** Sets the setting at {@code path} to {@code value} (as its kind reads it) and saves; false if there is none. */
   public static boolean set(String path, String value) {
      JsonObject root = GSON.toJsonTree(get).getAsJsonObject();
      String[] parts = path.split("\\.");
      JsonObject at = root;
      for (int i = 0; i < parts.length - 1; i++) {
         if (!at.has(parts[i]) || !at.get(parts[i]).isJsonObject()) {
            return false;
         }

         at = at.getAsJsonObject(parts[i]);
      }

      String key = parts[parts.length - 1];
      if (!at.has(key)) {
         return false;
      }

      JsonElement old = at.get(key);
      JsonElement now;
      if (old.isJsonArray()) {
         now = JsonParser.parseString(value.startsWith("[") ? value : "[" + quoteAll(value) + "]");
      } else if (old.isJsonPrimitive() && old.getAsJsonPrimitive().isBoolean()) {
         now = new JsonPrimitive(Boolean.parseBoolean(value));
      } else if (old.isJsonPrimitive() && old.getAsJsonPrimitive().isNumber()) {
         now = new JsonPrimitive(Double.parseDouble(value));
      } else {
         now = new JsonPrimitive(value);
      }

      at.add(key, now);
      get = GSON.fromJson(root, Config.class);
      save();
      return true;
   }

   private static String quoteAll(String list) {
      StringBuilder out = new StringBuilder();
      for (String item : list.split(",")) {
         out.append(out.isEmpty() ? "" : ",").append('"').append(item.trim()).append('"');
      }

      return out.toString();
   }
}
