# Wild Minds

A standalone Fabric mod (Minecraft 26.2, Fabric API, Java 25) that gives vanilla animals minds of their own and makes villagers behave more like people. Villagers talk in speech bubbles drawn over their heads. It does not need Sigmund.

Install it on your client (single player) or on both the server and the clients. A server can also run it alone: the behaviour all works, but its players won't see bubbles or status tags unless they have the mod too.

The animal behaviour is a port of the creature engine from your Dragons Library (`dragonslibrary` 1.3, its `fauna` package). Each animal gets a personality drawn from its own ID, so it is the same animal every time it loads. It remembers the creatures it has seen and how it feels about each, has needs, and has drives that compete for control. The library's arbiter decides which drive wins. The library's taming code is not included.

## Villagers that answer anything: a local AI model (1.3)

With a language model running on your own PC, villagers answer whatever you type, in character. Each one plays itself: its name and job, its personality, its mood and the reason for it, the time and weather, the village (how many live there, whether a golem guards it, where its home and the bell are), its friends, what has happened to it lately, and what it thinks of you and of other players. Each villager remembers your conversation as it goes. The model can also make it act: follow you, stop following, warm to you, or take offence, which changes its prices.

Everything stays on your computer: no account, no limits, no cost.

**Setting it up (Ollama):**
1. Install Ollama from https://ollama.com/download (Windows, macOS or Linux). It runs in the background.
2. Start Minecraft with Wild Minds. The first time, the mod downloads the model by itself (the default, `llama3.2`, is about 2 GB). `/wildminds ai` shows progress. You can also download it yourself with `ollama pull llama3.2`.
3. Look at a villager and type. While the model thinks, a "…" floats over the villager's head.

**Which model:**
- `llama3.2` (default, about 2 GB): quick and good.
- `llama3.2:1b`: for slower PCs.
- `gemma3:4b` or `qwen2.5:3b`: chattier and cleverer, a bit heavier.

Change it with `/wildminds set ai.model gemma3:4b`; the mod downloads it the next time it's needed. The model uses your graphics card (or processor) alongside the game, so pick a smaller one if Minecraft stutters.

**Other model servers:**
- LM Studio, llama.cpp's server, KoboldCpp and any other server with the OpenAI chat API: set `ai.provider` to `openai` and `ai.url` to its address (LM Studio: `http://127.0.0.1:1234`, llama.cpp: `http://127.0.0.1:8080`). `ai.model` is the model it serves.
- A hosted service with a free API tier works the same way, with its address, model name and `ai.apiKey`. Note that those services have their own limits, and your messages then leave your computer.

`/wildminds ai` shows the model's status, `/wildminds ai check` looks for the server again, and `/wildminds ai download` downloads the model. Set `ai.provider` to `off` to turn AI mode off.

**Without a model** (or if it doesn't answer in time), villagers answer in their own words, which now cover much more:
- They work out sums ("what is 6 times 7?").
- They remember your name ("my name is Zed", then "what's my name?") and what you like.
- Each has favourites of its own (colour, food, animal, block, season, flower...), the same every time you ask.
- Each has steady opinions on anything you ask about ("do you like cheese?").
- They know a villager's share of the world: diamonds, creepers, the Nether, the End, pillagers, phantoms...
- They answer yes/no questions, "can you…", "where is…", "what is…" and "why…".
- They turn what you say about yourself back to you, and take up the main word of anything else.

## Gifts (1.3)

Gifts are handed over physically.
- **By chat:** hold something and say "this is for you" (or "a gift", "here you go"). One item is tossed from your hand to the villager, who catches it.
- **By dropping it:** drop an item (Q) while looking at a villager within 6 blocks, and it goes over to take it.

What happens next depends on the gift:
- **Flowers:** delighted; it keeps them in hand a while, then pockets them.
- **Treasure** (emeralds, diamonds, gold): grateful; into its pockets.
- **Food:** eaten on the spot, crumbs, munching and all.
- **Rotten things:** thrown back down in disgust.
- **Anything else:** puzzled thanks, then into its pockets.

If its pockets are full, it sets the item down. Nothing is ever lost.

## Talking with villagers in chat (1.2)

Type in normal chat to talk to a villager. It hears you if:
- you're looking at it (within 8 blocks),
- you start your message with its name ("Bram, how are you?" or "hey Bram"), from up to 24 blocks away,
- you've just been talking to it.

It stops and turns to you, shows a "…" bubble while it thinks, then answers in a speech bubble. The answer also appears in chat for players within 16 blocks, as "Bram (Farmer): …". Chat aimed at no villager is left alone.

What it understands, and how it answers from what it knows:
- **Hello / who are you / what's your name:** greets you (warmly, coldly, or as a stranger) and tells you its name and job.
- **How are you? / why?:** answers by its mood, and when asked why, gives the real reason: a friend who died, someone who was rude, a zombie earlier, good business.
- **What do you think of me? / do you trust me?:** answers by what it thinks of you. Asking about someone by name ("what about Ada?", "do you know Steve?") gets its opinion of that neighbour or player, or grief if they've died.
- **Your friends / news / gossip:** names its friends, or shares what it's heard (a death, a danger, a player to watch out for, a good trade).
- **Where do you live? / the bell / where do you work?:** gives the distance and compass direction and looks that way ("My home is 12 blocks north-east of here.").
- **What do you do / trade / prices:** describes its job and invites you to trade.
- **The village / the golem / danger:** says how many villagers live nearby, whether a golem guards them, and whether something's out there right now.
- **Weather, time of day, food, jokes,** and "marry me" (it declines).
- **Gifts:** see Gifts above. Gifts it likes warm it to you and, once in a while, lower its prices.
- **"Follow me":** it follows you for a while if it likes you; "stay" or "wait" stops it.
- **Feelings and answers:** "I'm good", "I'm sad", "yes" and "no" get fitting replies, including to questions it asked you ("And you?").
- **Kindness and rudeness:** kind words warm it to you and lower its prices a little (the game's own gossip system). Rude words make it cross and raise its prices, and after three in a row it refuses to talk to you.
- **Goodbye:** ends the conversation.
- **Special cases:**
  - A sleeping villager mumbles, and wakes up cross if you keep at it.
  - A panicking villager tells you to run.
  - Children answer like children.

## Speech bubbles and status tags (1.1)

- **Bubbles** float over a villager's head when they speak, with their name on a small tab. The words type out as they're said, and the bubble fades in and out.
  - A **shout** (danger, a warning, an assault) is a yellow bubble edged in red that shakes as it appears.
  - A **thought** (talking in their sleep, musing to themselves) is a grey bubble with little circles rising to it.
  - Bubbles get smaller with distance and hide behind walls. When several overlap, the nearer one keeps its place and the others are lifted above it, with a thin line down to their speaker.
- **Animals** show a small mark over their head when their mood changes: "!" startled or afraid, "!!" angry, "?" curious, a music note when playing, "z" settling to rest, and "…" when they're lonely and calling to their herd.
- **Status tags.** Look at a villager (up to 24 blocks away) to see their name and job on one line, and their mood (with a coloured dot) and what they're doing on the next. "What they're doing" can be: talking with whom, trading with whom, working, gathering at the bell, going to bed, sleeping, running home from a zombie, hiding, keeping away from someone, mourning someone, or strolling.

## Animals

These animals have it by default: cows, mooshrooms, sheep, pigs, chickens, horses, donkeys, mules, llamas, trader llamas, rabbits, wolves, foxes, polar bears, pandas, cats, ocelots and turtles.

- **Herds stay together.** The boldest animal leads, the others stroll after it and stay close, and strays go back to the herd. At night the herd gathers and stands still.
- **Stampedes.** When some animals run, the rest catch the fear and run the same way, together. The fear weakens at each step from the animal that was actually threatened, so it dies out once the threat is gone.
- **Personality decides whether a hurt animal runs.** Timid animals flee and bold ones may stand their ground. Only fire and freezing still make them panic blindly.
- **Startling.** Sprinting at an animal startles it; walking up to it startles only the nervous ones; sneaking up startles none.
- **Getting used to you.** Animals step away from strangers who come too close, but get used to someone who stays nearby without hurting them. A player holding the animal's food never counts as a stranger.
- **Curious animals** come and look at a stranger from a careful distance.
- **Young animals play**, chasing others of their kind.
- **Animals that can fight** turn on whoever angered them. Seeing one of their own hurt makes the loyal and fierce ones angry at the attacker.
- **Predators.** Prey fear their hunters on sight, and more so when the hunter comes toward them. Sheep and rabbits fear wolves; chickens fear foxes and cats; foxes fear wolves; cows, pigs and horses are wary of wolves.
- **Grazing.** Animals get hungry and graze: cows, sheep, horses and llamas on grass, mooshrooms on mycelium too, pigs root in dirt, chickens peck, and rabbits nibble flowers. They walk to the food, lower their heads and eat a while, then move on a little. They get hungry sooner when the others are grazing, so a herd grazes together.
- **Drinking.** They get thirsty and walk to the nearest water's edge to drink.
- **Protecting young.** Parents guard their young. A threat near the young makes the bold and loyal angry, and hurting a pup makes a wolf furious.
- **Memory.** Animals remember players across saves and reloads. A cow you tended stays easy with you, and a horse you hit stays wary of you.
- **What stays vanilla.** Breeding, following food, following a parent and eating grass work as before. Tamed, ridden, leashed or sleeping animals are left to the game.

## Villagers ("people" mode)

**Who they are**

- **Names.** Every villager has a name. It comes from the villager's ID, so it never changes, and a name tag replaces it.
- **Moods.** Each villager has a mood: cheerful, content, glum, cross, afraid, grieving or sleepy. It comes from their personality, how their day has gone (trades, friends nearby), the weather, the time of night, and what has happened to them.
- **Life events.** Each villager keeps a record of what happens to them: trades and with whom, who hurt them, neighbours who died in front of them, being pushed around, and dangers they survived. This shapes their mood and what they talk about, and is saved with them.
- **Friendships.** Villagers become friends by talking. Friends seek each other out, and losing a friend means a day of grief. Friendships are saved too.

**What they say**

- **Conversations.** A villager opens with something from their own life: grief for a friend, news of a death or a danger they lived through, gossip about players they like or distrust (by name), a good trade, the weather, the time of day, their work, their mood, or the golem. The other villager answers in the same tone.
- **Reactions.**
  - They greet players they know by name, with a special greeting for the Hero of the Village. They're cold to players they dislike and say hello to newcomers.
  - "Can I help you?" when you look at them.
  - "Excuse me." when someone stands in them, and "Hey, watch it!" if it keeps happening.
  - "Whoa! Slow down!" when someone sprints at them.
  - "Help! A Zombie!" in danger, while a neighbour shouts "Watch out!" to warn the others.
  - "Stop that!" when they see a neighbour attacked.
  - Mourning a neighbour by name.
  - "Pleasure doing business!" after a trade.
- **Daily life.** They talk about their trade at work (each profession has its own lines), children play and shout, villagers say goodnight going to bed and yawn when they wake, and they murmur in their sleep.

**How they behave**

- **Conversations.** Villagers stop and talk: they stand facing each other and take turns speaking while the listener nods now and then. Sociable villagers talk more often, and they share their gossip as they talk.
- **Greetings.** They greet players they think well of when those players come by. Players they dislike get a shake of the head.
- **Eye contact.** They look back at a player who is looking at them.
- **Personal space.** They step aside from someone standing in them. If a player keeps doing it, they shake their head and grow a little cross.
- **Remembering attackers.** They remember who hurt them or a neighbour, and keep away from that player.
- **Danger.** Instead of scattering, they head home (unless home is toward the danger), or to the other villagers, or well away. They call out to warn their neighbours, then stop and watch the danger until they calm down.
- **Mourning.** When a neighbour dies in front of them, they stop, look at where it fell and shake their head, and they fear whoever killed it.
- **Pace.** Each villager walks at their own speed, brisk or unhurried.

Their daily routine (work, meeting at the bell, sleeping, trading) is still vanilla's.

## Settings

The settings are in `config/wildminds.json`. The file is created with the defaults the first time the game starts.

| Setting | Default | What it does |
|---|---|---|
| `animals.enabled` | `true` | Animals run on their minds at all |
| `animals.mobs` | (the list above) | Which mobs (their IDs) |
| `animals.herding` | `true` | Herds stroll together, following the boldest; strays go back |
| `animals.stampede` | `true` | Fear spreads through a herd |
| `animals.replacePanic` | `true` | The mind decides whether a hurt animal flees (`false`: vanilla panic as well) |
| `animals.personalSpace` | `true` | They step away from strangers who come too close |
| `animals.curiosity` | `true` | Curious ones come to look at strangers |
| `animals.fightBack` | `true` | Animals that can fight turn on whoever angers them |
| `animals.play` | `true` | The young play |
| `animals.rest` | `true` | The herd gathers and rests at night |
| `villagers.mode` | `"people"` | `"people"` turns on the settings below; `"vanilla"` leaves villagers exactly as the game has them |
| `villagers.conversations` | `true` | They stop to talk with one another |
| `villagers.chattiness` | `1.0` | How often they talk (0 never, 2 twice as often) |
| `villagers.greetings` | `true` | They greet players they know |
| `villagers.eyeContact` | `true` | They look back at a player looking at them |
| `villagers.personalSpace` | `true` | They step aside from someone standing in them |
| `villagers.seekSafety` | `true` | In danger they head for home or the others and wait there, instead of scattering |
| `villagers.rememberAttackers` | `true` | They keep away from whoever hurt them or their neighbours |
| `villagers.mourning` | `true` | They mourn a neighbour who dies in front of them |
| `villagers.personalPace` | `true` | Each walks at their own pace |
| `villagers.dialogue` | `true` | They speak (speech bubbles) |
| `villagers.chatter` | `1.0` | How often they talk to themselves at work, at play and at leisure (0 never) |
| `villagers.statusTags` | `true` | Players with the mod see each villager's name, job, mood and activity |
| `villagers.chat` | `true` | Players can talk with villagers in chat |
| `villagers.chatLines` | `true` | Villagers' answers also appear in chat for players nearby |
| `animals.grazing` | `true` | Grazers get hungry and graze, together |
| `animals.drinking` | `true` | They get thirsty and go to water |
| `animals.predators` | `true` | Prey fear their hunters on sight |
| `animals.protectYoung` | `true` | Parents guard their young |
| `animals.emotes` | `true` | Marks over animals' heads when their mood changes |
| `memory.persistent` | `true` | Animals and villagers remember players (and villagers their friends) across saves |
| `ai.provider` | `"ollama"` | `"ollama"`, `"openai"` (any OpenAI-style chat server), or `"off"` |
| `ai.url` | `"http://127.0.0.1:11434"` | Where the model server is |
| `ai.model` | `"llama3.2"` | Which model |
| `ai.apiKey` | `""` | A key, only for a service that needs one |
| `ai.autoDownload` | `true` | With Ollama, download the model by itself |
| `ai.maxWords` | `40` | How long villagers' answers may be (about) |
| `ai.temperature` | `0.8` | How inventive their answers are |
| `ai.timeoutSeconds` | `40` | How long to wait before a villager answers in its own words |

Each player also has their own client settings in `config/wildminds-client.json`:

| Setting | Default | What it does |
|---|---|---|
| `bubbles` | `true` | Show speech bubbles |
| `emotes` | `true` | Show animals' marks |
| `range` | `24` | How far away bubbles are shown (blocks) |
| `scale` | `1.0` | Bubble size |
| `throughWalls` | `false` | Show bubbles through walls |
| `statusTags` | `"look"` | `"look"` shows the tag for the villager you look at, `"near"` for all villagers within 6 blocks, `"off"` for none |

The dialogue is in English. The status tags show professions in the player's own language.

## Commands (operators)

- `/wildminds get <setting>`: show one setting, for example `/wildminds get villagers.mode`.
- `/wildminds set <setting> <value>`: change one setting and save it. Examples:
  - `/wildminds set villagers.mode vanilla`
  - `/wildminds set animals.mobs minecraft:cow,minecraft:sheep`
- `/wildminds reload`: read the file again after editing it by hand.
- `/wildminds mind`: show the mind of the nearest creature that has one: its personality, what it is doing, how strongly it wants each thing, its needs, how afraid it is and how much of that fear came from its herd, and how it feels about each creature it knows.

Villager changes apply right away to the villagers nearby. The animal list applies to animals as they load.

## Building and testing

The project builds on its own with `./gradlew build` (run from `wildminds/`). That also runs the 34 server game tests, which cover:
- herds, stampedes, startling, strays, food holders and tamed animals;
- each villager behaviour, and the settings;
- names, a trade being thanked and remembered, grief, wolves frightening sheep, grazing, drinking, a wolf's fury for her pup, an animal's "!", and memories surviving a reload;
- chat: a villager you look at answers and gives its name, a villager called by name from far away answers, chat aimed at no one gets no answer, rudeness and kindness, following, directions home, and opinions of a neighbour;
- gifts: flowers tossed, caught, held and pocketed; bread dropped, taken and eaten;
- its own words: counting, remembering a name, steady favourites, opinions;
- the local model, against a stand-in server: through Ollama it answers as itself and its follow request is acted on, a missing model is downloaded, an OpenAI-style server is asked the right way with its key, and with no server it answers in its own words.

The client test (`xvfb-run -a ./gradlew runClientGameTest`) puts villagers and animals in front of the player, has them speak, shout, think and show marks, and checks the status tag of a villager being looked at. It then waits for two villagers to fall into conversation, types two messages to a villager in real chat and checks the answers, and saves screenshots of each stage.
