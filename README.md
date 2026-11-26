# Wild Minds

A standalone Fabric mod (Minecraft 26.2, Fabric API, Java 25) that gives vanilla animals minds of their own and makes villagers behave more like people. Villagers talk in speech bubbles drawn over their heads. It does not need Sigmund.

Install it on your client (single player) or on both the server and the clients. A server can also run it alone: the behaviour all works, but its players won't see bubbles or status tags unless they have the mod too.

The animal behaviour is a port of the creature engine from your Dragons Library (`dragonslibrary` 1.3, its `fauna` package). Each animal gets a personality drawn from its own ID, so it is the same animal every time it loads. It remembers the creatures it has seen and how it feels about each, has needs, and has drives that compete for control. The library's arbiter decides which drive wins. The library's taming code is not included.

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
| `animals.grazing` | `true` | Grazers get hungry and graze, together |
| `animals.drinking` | `true` | They get thirsty and go to water |
| `animals.predators` | `true` | Prey fear their hunters on sight |
| `animals.protectYoung` | `true` | Parents guard their young |
| `animals.emotes` | `true` | Marks over animals' heads when their mood changes |
| `memory.persistent` | `true` | Animals and villagers remember players (and villagers their friends) across saves |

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

The project builds on its own with `./gradlew build` (run from `wildminds/`). That also runs the 24 server game tests, which cover:
- herds, stampedes, startling, strays, food holders and tamed animals;
- each villager behaviour, and the settings;
- names, a trade being thanked and remembered, grief, wolves frightening sheep, grazing, drinking, a wolf's fury for her pup, an animal's "!", and memories surviving a reload.

The client test (`xvfb-run -a ./gradlew runClientGameTest`) puts villagers and animals in front of the player, has them speak, shout, think and show marks, and checks the status tag of a villager being looked at. It then waits for two villagers to fall into conversation, and saves screenshots of each stage.
