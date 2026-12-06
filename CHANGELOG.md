# Wild Minds: history

## 2.26.0 · The champion's mask, to toggle

* **A mask you can toggle.** A champion's menu has **Mask** where other folk have Workshop. Each press takes it to the next of three ways: *Auto* (worn while its sword is drawn, as before), *On* (always) and *Off* (never). The champion says which, and it is kept. The mask is drawn from each champion's own skin.
* A game test covers it.

## 2.25.0 · The musician teaches a place its music

* **A musician sets the music of a place.** Use a musician and press **Music** (where other folk have Workshop): it takes the landmark nearest to it (within 24 blocks) and gives it the next tune each time you ask: the usual one for its kind, then cozy, calm, breezy, bold, home, market, and then none at all, and round again. It says which, plays the tune to you at once, and takes up its instrument. The choice is kept with the landmark (and a renamed landmark keeps it). A musician with no landmark near says it needs a place to learn.
* A game test covers the lessons.

## 2.24.0 · The Queen of the Night

* **The Queen of the Night**, a rare wild flower (`tools/flower.py` draws it). It grows in small patches, here and there in the overworld, with its petals shut, a dark violet bud. At night, now and then (about one night in a week; `folk.bloomOdds` sets the odds, 0 turns it off), it opens in a moment of white light, with a chime and drifting sparks, and glows while it stays open. At dawn it closes.
* **A reward for seeing it open.** Anyone within ten blocks when it opens gets amethyst shards, emeralds, some experience, and three minutes of night vision. The Wild Folk who see it say so, think the better of those who stood by, and the nearest hands one of them a few emeralds. Picked while open it also gives amethyst shards. Picked at any time, it can be planted again.
* A game test covers the bloom and its rewards. (The folk tests now also run in the suite.)

## 2.23.0 · Real players' skins

* **Real player skins by name.** Some of the Wild Folk wear the actual skin of a Minecraft player, chosen as they first appear from `folk.skinNames` (by default a few Mojang accounts: Notch, jeb_, Dinnerbone, Grumm, Searge) and kept for good. `folk.playerSkinChance` (0.5) is the share who get one; the rest keep Wild Minds' own skins. Only the name is saved; each player's game fetches the skin from Mojang, and shows one of the built-in skins until it arrives. Nobody sees the player's name: the folk keep their own.
* Wide-armed skins are drawn with a wide-armed body and slim-armed ones with a slim one.
* `/wildminds skin <name>` gives the nearest of the folk (within 8 blocks) a player's skin; `/wildminds skin clear` takes it off (and it is not given another).
* The folk tests are now run (they were not listed): the game's villagers have no mind of Wild Minds', the folk do, their children are folk, and the skin assignment works.

## 2.22.0 · The musician, and the champion's mask

* **The musician**, a new trade for the Wild Folk, taken at a **music stand** (note block, paper and sticks). Musicians sell paper, string and gold for emeralds, and sell note blocks, bells, jukeboxes and music discs. With someone near, a musician stops now and then and plays a short tune on a harp, guitar, flute or bell, notes drifting up from its head, looking to whoever it plays for. Travellers may arrive as musicians. `folk.performances` turns the playing off.
* **The champion's mask.** A champion who draws its sword wears a dark cloth mask over the lower face (six masked skins, one for each unmasked), and takes it off when it puts the sword away.
* Six new musician skins (a purple beanie, a rose scarf, a lilac vest).

## 2.21.0 · Music for places

* **Place music.** Walk up to a landmark and a tune for that kind of place plays from it, getting quieter as you leave and stopping once you are well away. Six tunes (`tools/music.py`): cozy (cafe, tavern, bakery, hotel), calm (library, gallery, monument, hospital), breezy (park, garden, beach, viewpoint), bold (armory, workshop, junkyard, mob grinder), market (market, farm, barn, butcher) and home. They play as game music, so the Music volume slider turns them down. `folk.placeMusic` turns them off.

## 2.20.2 · The Wild Folk notice things

* **Potions.** When a potion takes hold of a player beside them, one of the folk remarks on it ("Whoa, you're quick!", "Where did you go?", "You look unwell!").
* **Weather.** Rain starting, rain stopping and thunder get a word from whoever is out in it.
* **Presents.** A folk who is fond of you (eight hearts) gives you a small present, such as bread, an apple, a cookie or a flower, at most once a day each.
* New setting `folk.reactions` turns all three off.

## 2.20.1 · The Wild Folk find their voices

* **Voices of their own.** The Wild Folk no longer use the villagers' "hrmm". They have their own synthesized voices (`tools/sounds.py`): three murmurs, two hurts, a death, two yeses, a no, a trade chirp, a cheer, and a hello that travellers say as they arrive. Each has a subtitle.

## 2.20.0 · The Wild Folk

* **The Wild Folk.** Wild Minds' villager features (talk, jobs, counters, families, growing villages, kingdoms) move to a new NPC drawn with the player model. Vanilla villagers stay vanilla. The folk come as travellers, or from their spawn egg.
* **Built-in skins** in an anime style, slim-armed: six for each of 21 jobs.
* **An interaction menu**: name, personality and job badges, hearts, and Talk, Notes, Gift, Follow/Stay, Workshop and Trade. A dialogue box at the foot of the screen types out what the folk you're talking with say.
* **Personalities** (Sunny, Elegant, Night Owl, Tough, Energetic, Dreamy) that colour their lines and their free time.
* **Idle life**: they sit, read, jog, exercise, take in views and visit landmarks.
* **Landmarks**: a glowing metal marker you name and give one of 21 kinds on its own screen; the folk visit landmarks and know the way to them.
* **Travellers** who visit for a few days and settle if you win them over and they have claimed a bed.
* **The champion**, a new job at the weapon rack: fights off monsters, and no hostile mob spawns naturally near their home.

## 2.19.0 · The ruin guardian, and the forge remade

* **The ruin guardian.** Every ruin in the wilds now has a guardian of dark, cracked stone kneeling on one knee before its door, head bowed, asleep, moss in its creases, a broken column on its back and a violet light breathing slowly in its chest. Come within nine blocks in its sight, or strike it, and it wakes: its head lifts and the slit under its brow flickers alight, it pushes itself up off its fists, rears back, and comes for you. Its blow is a two-fisted slam from high over its head that lands in a burst of dust thrown up from the ground it strikes, its core flaring, and throws you into the air. It is hard to kill (80 health, armour 10, hardly moved by knockback) and takes half damage while still asleep. Killed, it staggers, drops to its knees and sways, topples face down, its lights go out, and it crumbles; then what it guarded is thrown up out of the rubble: amethyst shards, cobbled deepslate and sometimes an echo shard. If it loses you, it walks back to its post and kneels again. It has a spawn egg.
* **The mythic forms have their own look.** The glaive, warhammer, arcane staff and aegis are drawn as their own items in each of the five metals, in the same tones as the game's swords; they used to be a renamed sword, axe, hoe and shield. The aegis is a heater shield of its metal in your inventory and in a frame, and still blocks as a shield in your hand. The smith's hammer has its own look too.
* **Billets show their metal and their heat.** A cut billet is a bar of its metal. Heated, it glows white-gold at its heart and red at its edges; as it cools it dims to a dull red, then goes cold. Once shaped, it is a forged blank with a point and a tang.
* **The Wild Forge screen, remade** in the game's own container style. Every form shows as the item it makes, in the metal you hold; click one to choose it. The chosen form is shown large, with what it awakens. The cost shows as the metal with how many it takes, and how many you have. The steps show as pictures: cut, heat, hammer (with the number of blows), quench.
* **Smithing plays better.** Blows are clean when the billet glows bright and you strike about once a second. A rushed or late blow, or one on dimming metal, is heavy, and the hint says which. Quench while it still glows bright for the best temper; quenched once it dims, it loses a grade. The hammer's tooltip explains all this.
* Fixed a smithing test that set up its sticks wrong.
* **Villagers can talk through Raon-1 Nano,** KRAFTON's small open model, on its own llama.cpp server (see the README for building and starting it). `/wildminds ai preset raon` sets everything at once: the server's address and model, the sampling its makers advise, and thinking off so that villagers answer quickly. New settings work for any model that thinks before it answers: `ai.thinking` (`off`, `on` or `default`), `ai.thinkingTokens` and `ai.presencePenalty`. A villager never says its thinking aloud, even when the model's chat template began it (the answer then holds only a lone closing mark), and when the model runs out of room while still thinking, the villager answers in its own words. `/wildminds ai preset ollama` puts everything back.

## 2.18.0 · The Wild Forge

The smithing table now opens a custom forge-planning screen: browse every form and preview its material cost and magical attunement before committing. The server validates the selected form, held material and station before creating the billet. Billets now gain a distinct shaped model after their final anvil blow, alongside the existing heated/cold stages. Regression coverage now recognizes the custom table interaction.

## 2.17.0 · The mythic forge

Player smithing now reaches beyond the usual recipes: shape a glaive, warhammer, arcane staff or aegis at the smithing table, then carry its form through the billet, heat, timed anvil strikes and quench. Iron, copper, gold, diamond and netherite become Ember-forged iron, Storm-bronze, Sun-gilt gold, Starglass and Abyssal netherite, each granting its own attunement. Original forms add their own powers (reach, force, speed or armour). Finished gear receives a fantasy name, maker's mark, temper grade and a readable power inscription. Added regression tests for rare-material billets and choosing the glaive form.

## 2.16.1 · Sword on the anvil

While choosing runes, the sword lies flat between the copper jaws. Nearby players see the sword beneath the crystal graver during the cut. It reappears in hand when the animation finishes.

## 2.16.0 · The engraving projection

A crystal graver spirals down through two counter-rotating seals above the anvil. A successful cut releases six rising facets. A failed cut collapses the seal and scatters broken crystal. Small motes drift above the plate between cuts.

## 2.15.1 · Blade etchings

Engraved swords now carry twin curling vines and a crescent near the guard. Each chosen rune adds a dark, fine-lined character along the blade, in the order it was cut.

## 2.15.0

All items can hold five runes. Right-click the engraving anvil with the item in your main hand and amethyst in your off hand. A successful cut on a stack engraves one item and returns the rest. The opening pair succeeds automatically. Runes three, four and five get harder, and a higher production grade improves the odds shown before each cut. Each valid attempt costs one shard in survival. A failed cut preserves the item and its existing runes. Existing six-rune items keep all six and are full. The inscription follows the item model. The anvil’s amethyst pulses on a 2.4-second loop, with orbiting sparks at idle, a ring of light on success and a violet fizzle on failure.

## 2.14.0

* Added a craftable engraving anvil, 100 enchanting-alphabet runes and 9,900 ordered opening pairs.
* Weapons hold five individual runes and other durable equipment holds six. Existing engraved swords can continue their original chain.


Every release, newest last, with what was asked for and what was done. This was first kept in the Sigmund repository's audit log (rows A-96 to A-107), where Wild Minds began; the jars are in `release/`.

## 1.0.0

**Asked:** "now make a standalone version that is for the vanilla mobs with herding behavior and such also make settings for villagers that dont make them act like mobs but more like ppl"

this repository, a standalone server-side Fabric mod (Wild Minds 1.0.0, `release/wildminds-1.0.0.jar`): the fauna engine for 18 vanilla animals (herds following the boldest, strays rejoining, stampedes whose fear weakens hop by hop, startle by approach speed, food holders exempt, tamed animals left alone, panic decided by temper) and villagers in a "people" mode (conversations, greetings, eye contact, personal space, wariness of attackers, seeking safety instead of scattering, mourning, own pace), all in `config/wildminds.json` and `/wildminds`. 16 server game tests in three environments; see `README.md`

## 1.1.0

**Asked:** "make this system much more indepth and give villagers dialog bubbles or something to indecate them better" / "its client side"

Wild Minds 1.1.0 (`release/wildminds-1.1.0.jar`): client-drawn speech bubbles (speech, shout, thought, animal emotes; typing, fading, occlusion, overlap layout with leader lines, speaker name) and look-at status tags (name, trade, mood, activity) sent from the server; villagers with names, moods, saved life events and friendships, a dialogue library with contextual openers and tone-matched replies, reactions (greetings by name, trades thanked, startles, assaults, danger, warnings, mourning, bedtime, sleep talk, work chatter by trade, children); animals with predators, grazing and drinking (herds graze together), protective parents, emotes; memories of players saved with each creature (Fabric attachments). 24 server game tests and a client test with screenshots

## 1.2.0

**Asked:** "make me able to converse with them through chat"

Wild Minds 1.2.0 (`release/wildminds-1.2.0.jar`): chat said to a villager (called by name, looked at, named, or mid-conversation) is answered after a moment's thought in a bubble and in nearby chat, from its own knowledge: name and trade, mood and its reason, opinions of the speaker and of neighbours or players named, friends, news, directions by compass to home, bell and workstation, the village and its golem, danger, weather, time, jokes; follows on request when it likes the player; kindness and rudeness move its feelings and (vanilla gossip) its prices; follow-up questions; sleeping, panicking and child villagers answer in kind. 30 server game tests; the client test types real chat and checks the answers

## 1.2.1

**Asked:** "still got 4%" (use what is left)

Wild Minds 1.2.1 (`release/wildminds-1.2.1.jar`): gifts in chat ("this is for you" holding something): the villager takes one and reacts to it (flowers, treasure, food, rotten things, anything else), warming to the giver and, now and then, lowering its prices. Grazers look further up and down for grass (hills). 31 server game tests

## 1.3.0

**Asked:** "make them actualy take the gifts and also implement a system that makes them vertualy able to respond to anything i typ" / "set up a local model" / (asked about automating the free ChatGPT website: declined, against its terms; a local model is free and unlimited instead)

Wild Minds 1.3.0 (`release/wildminds-1.3.0.jar`): gifts handed over physically (tossed and caught, or dropped and fetched; held in hand, food eaten, flowers kept then pocketed, rotten thrown down; held items kept against the game's trade display by a mixin after the brain's step); villagers answer anything through a local language model (Ollama by default, auto-downloading its model; or any OpenAI-style server, an API key optional), each playing itself from a persona of its own state, the model's marks acted on (follow, stay, like, dislike); without a model, a much broader built-in conversation (sums, names and likes remembered, steady favourites and opinions, world knowledge, question forms, reflection). No real model could be run in this environment (running the downloaded server was refused by the session's safety check): the model path is tested against a stand-in server. 34 server game tests; the client test hands a villager a poppy through real chat

## 1.4.0

**Asked:** "ok now onto the jobs make them real in the sense that they actualy create things like a blacksmith making tools and such andd taking on requests from the player and add some custom jobs too with corsponding textures for the jobs and make it so there are a maximum of two villagers with the same job"

Wild Minds 1.4.0 (`release/wildminds-1.4.0.jar`): villagers make real items at their workstations (a `Craft` brain behaviour in the work package, and for orders in the idle package too): every trade has a catalogue (`job/Products`, about 90 things, gated by level, with time, price and materials); orders in chat ("can you make me an iron sword?") are priced (friend/hero discounts, dislike surcharge), confirmed, paid in emeralds from the inventory, made, announced, and thrown to the buyer when near (theirs only); a chest or barrel by the workstation is a workshop (materials in, products out); otherwise they keep up to four things to sell; "what do you make", order progress, cancel with refund, referral to the neighbour of the right trade; status tags show the work ("Forging an iron sword for Steve (45%)"); work state saved per villager (`wildminds:work`). Four new jobs (baker, carpenter, beekeeper, miner) with workstations (bread oven, joinery bench, honey extractor, ore sluice: blocks, POIs, recipes, loot, tool tags, acquirable job-site tag), five levels of data-driven trades each, and original 16x16 block and 64x64 outfit textures drawn by `tools/textures.py` (data by `tools/data.py`). Job limit: a job-site search (the core package's `AcquirePoi`, wrapped per villager while its brain is built) passes over a trade already held, or being taken up, by `jobs.limit` (2) villagers within `jobs.limitRadius` (64). 38 server game tests pass (4 new: the limit with ovens and a lectern, chest crafting, a chat order end to end with saving, request parsing; one grazing test now checks position every tick); both client tests pass (new: the four jobs rendered at their stations, a real-chat order forged and delivered; screenshots in `docs/wildminds-1.4-*.png`).

## 1.5.0

**Asked:** "There also needs to me a miner to get the or for the blacksmith and lumberjack as well"

Wild Minds 1.5.0 (`release/wildminds-1.5.0.jar`): a supply chain (`job/Supplies`). Iron, gold, diamonds, coal, redstone, lapis and stone (from the miner) and wood (from the new lumberjack) are real materials villagers keep (`supplies`, saved with them). The miner washes gravel at its ore sluice for whatever its village (64 blocks) is shortest of, gated by level (gold at 2, redstone and lapis at 3, diamonds at 4), carries each haul (`carry`, saved) to whoever needs it most (order-waiting villagers first), walks over and hands it across (thrown, thanked). The lumberjack (new job: Chopping Block, plaid outfit, five levels of trades, about 10 products) fells only naturally grown trees near its block (`job/Lumber`: trunk on soil, at least four naturally grown leaves round its top, no planks, doors, stairs or slabs touching any log; log houses and placed-leaf columns are never cut), chops the trunk (crack animation, "Timber!"), brings it down a log at a time, replants a matching sapling, and carries the wood round; with no tree it splits logs at its block. Makers use what they were brought; an order waits ("Waiting for iron from Hester" in its status tag, in chat when quoting, and in order progress) when the village has a supplier; without one (or a miner too green for diamonds), they fetch their own at 1.5x the time. Config `jobs.supplyChain`, `jobs.fellTrees`. Fixed in passing: a tree-search timer overflow (the first search never ran). 40 server game tests (2 new: a miner's iron for a smith's waiting order; a lumberjack felling a grown tree but not a built one, replanting, supplying a waiting carpenter; the cross-test layout moved so one test's lumberjack isn't another's supplier; the grazing and wolf tests made robust to timing); the jobs client test now also shows a lumberjack felling and delivering (`docs/wildminds-1.5-*.png`).

## 1.5.1

**Asked:** "Make them closer to vanilla textures"

Wild Minds 1.5.1 (`release/wildminds-1.5.1.jar`): the five workstations are now built from the game's own textures, named in their models and supplied by the game (nothing of the game's is copied): bread oven = bricks, with a stone-arched fire mouth overlay and a 3D brick chimney (smoke from it, turned with the block); joinery bench = oak planks with a stripped-oak worktop, overlays of tools, a drawer, a vice and the dark under the top; honey extractor = barrel (side, open top, bottom) with honeycomb frames, crank, tap and honey runs; ore sluice = a 3D spruce trough over a gravel bed with glints of ore, two riffles, and the game's animated water running through it and over its lip, tinted with the water's colour (`BlockColorRegistry` + `BlockTintSources.water()`; a constant water tint for the item; `noOcclusion`); chopping block = oak log with its rings on top, a split, and a 3D axe (anvil-steel head, spruce handle at 22.5 degrees). Overlays are drawn in the game's palettes (ramps measured from its textures). The outfits are redrawn the way the game's villager outfits are made: garments over the villager's own robe (left bare elsewhere), four- or five-tone ramps with the game's grain: baker (puffed cap, bib apron, straps, tie, spoon, flour), carpenter (pencil behind the ear, leather tool apron with pockets, hammer and rule, belt), beekeeper (broad hat with rim and net veil, pale suit, bee, gloves), miner (hard hat with lamp, overalls with straps, belt and battery, patched knees, coal dust), lumberjack (ribbed knit cap with bobble, flannel check shirt and sleeves, braces, belt, hatchet, gloves). `tools/textures.py` and `tools/data.py` rewritten for this; old full textures removed. 40 server game tests and both client tests pass; screenshots `docs/wildminds-1.5.1-*.png`.

## 1.5.2

**Asked:** "Still got 6% left" (use what is left)

Wild Minds 1.5.2 (`release/wildminds-1.5.2.jar`): (1) a villager at work at its workstation keeps holding up what it is making and facing its work: the game's ShowTradesToPlayer (showing wares to a player near holding emeralds) does not start, and stops, while it is at its bench (`ShowTradesToPlayerMixin`, `Workshop.atBench`). Seen in the client test: the weaponsmith forging an ordered sword now holds the sword, facing its grindstone, with the buyer beside it (`docs/wildminds-1.5.2-forging.png`); before, it turned to the player empty-handed. The server test's mock player does not set off ShowTradesToPlayer (that test passes with the mixin removed too), so it only guards that the work item is held. (2) `/wildminds village`, open to every player (the other `/wildminds` commands stay operator-only): counts of each trade with full ones marked, then each villager near (nearest first, up to 24): name, trade and level, what they are doing, materials had or carried, orders (`job/Ledger`). 40 server game tests and the jobs client test pass.

## 1.5.3

**Asked:** "there is a bug with the baker job that crashes the game"

**Fixed**: Wild Minds 1.5.3 (`release/wildminds-1.5.3.jar`). Cause: the master (level 5) baker's trade sold two cakes in one stack; cakes stack to one, so the game could not make the goods ("Item stack with stack size of 2 was larger than maximum: 1") and kept a trade of 5 emeralds for nothing (air). A trade with an empty item cannot be sent to a player's game, so seeing that baker's trades threw the player out of the world. The trade is now eight pumpkin pies for three emeralds. Guard: `AbstractVillagerMixin` drops any trade with an empty cost or result from `getOffers()`, so a villager that already kept the broken trade in an existing world is mended too. New test `everyNewTradeOffersItsTradesAtEveryLevel`: every level of each of the five new trades makes real trades, none empty, and an empty trade added to a villager is dropped (it failed before the fix, on the master baker). 41 server game tests pass.

## 1.6.0

**Asked:** real mining trips; more supply chains (farmer wheat to the baker, shepherd wool to the leatherworker and bed makers); villages that vote to build a house when a job is open, so a new worker moves in; "also make the new job blocks spawn naturaly in the villages and use these jars as lib for these mechanics" (Moog's Structure Lib 3.4.2, Moog's Paths 1.2.0, Just Enough Structures 1.2.0, FinnDog's)

Wild Minds 1.6.0 (`release/wildminds-1.6.0.jar`). Libraries: Moog's Structure Lib and Moog's Paths are required dependencies (compiled against `libs/`, not bundled; LGPL-3.0 / CC0); Just Enough Structures is recommended. It has no API for mechanics, but its structure browser shows the workshops in the villages they are found in; the client test passes with it loaded. (1) Workshops in villages (`village/Workshops`): 30 own templates from `tools/houses.py` (`tools/nbt.py` writes the NBT): bakery, carpentry, apiary, miner's hut, lumber camp and settler's cottage, each in the plains, taiga, snowy, savanna and desert styles. Each workshop has its workstation facing the door, a chest or barrel beside it, a bed, a building_entrance jigsaw to the streets and a villager jigsaw. They are added at SERVER_STARTING to the game's `village/<style>/houses` pools through MSL's `StructurePoolAccessor` (weight 2, `villages.workshopWeight`), with the `wildminds:footing` processor list (MSL `pillar_processor`, cobblestone or sandstone). Verified: 25 added; pool contents; a placed workshop's footings reach the ground; the client test placed real plains villages and found one (screenshot). (2) Supply chains: new supplies grain and produce (farmer: its real harvest from its inventory, keeping six of each, else threshing at its composter) and wool (shepherd: shears real sheep within 16 of its loom, else carding). String counts as wool (four to a block); carpenter beds; shepherd's wool needs nothing. (3) Mining trips (`job/Trips`): the miner digs open ore of the supply most in demand (by level), ore set in natural stone, never touching planks, logs, wool or doors, within 24 blocks of its sluice, with a stand spot in open air. It digs the vein (up to 6 blocks) with the crack animation and gives up for good on ore it can't reach. (4) Village growth (`village/Growth`): bells are found from villagers' meeting points. A village with a free acquirable workstation whose trade isn't full, no jobless adult and no free bed holds a vote (up to 9 villagers within 16 of the bell; aye or nay bubbles by mood; once a day). If it carries: a site 10–28 blocks out, clear, level and away from POIs, with the door turned toward the bell. The builder (carpenter, else mason, else nearest) builds the settler cottage block by block: blocks read via MSL's `TemplateAccessor`, rotated and footed by `processBlockInfos` with the pillar processor; site cleared, then shell bottom-up and outside-in, furniture last. Then Moog's Paths `PathFinder.findPathTo` plus `PathRasteriser` lay a road (dirt road, snowy trail or desert highway) from the door to the bell, and a newcomer of the village's type spawns beyond the house and walks to its door. State is saved on the world (`wildminds:village_growth`). Status tag "Building a new house (N%)"; `/wildminds village` lists it. Settings: `villages.workshops`, `workshopWeight`, `growth`, `buildSpeed`, `jobs.trips`. 47 server game tests (6 new) and all three client tests pass (new `VillageClientTest`; with JES loaded it passes too but the harness twice deadlocked closing the world, so JES is opt-in via `-PwithJes`). Screenshots `docs/wildminds-1.6-*.png`.

## 1.6.0 (fix-up)

Found before handing over. the first 1.6.0 commit (`1fa4da0` here) went up with a stale jar (built before the builder's wall-first order) and one failing test. My chained build-and-copy didn't stop on the failure. This commit rebuilds `release/wildminds-1.6.0.jar` only after a passing build. Causes found: (1) Test world only: the growth test's 61x61 grass arena shaded the arenas under it, so zombies spawned there in daylight and killed or chased off other tests' villagers (logged "Weaponsmith hit the ground too hard while trying to escape Zombie"). The test mod (`QuietWorld`) now turns off natural mob spawning, and the village tests sit above every other arena (330, 355) so their clean-up can't reach anyone's floor. (2) Real: a new house's road could come out empty. Moog's Paths tapers a dirt road six blocks at each end, so a short road from door to bell could fade to nothing, and the coarse path search could read the new roof as a cliff. The house's footprint now reads as level ground, the road laid is measured on the ground itself, and if nothing changed a plain trodden path goes straight from the door to the bell. Also real: the builder raises the shell (outside of each course first) before the furniture. Verified: 6 consecutive full runs of the 47 server tests clean, then the release build, then all three client tests.

## 1.7.0

**Asked:** "overhaule the trading so that it takes time for the items to be made and so that u can see how the items arem made like in the black smith trading window i can for example choose what type of tool i want and what matirial i want it made out off"; "put this mod and everything from this session into repository pifini20-bit/wild-minds"; "there should be something new about jobs in the repo work that in"

Wild Minds 1.7.0 (`release/wildminds-1.7.0.jar`).

- **The workshop counter.** Right-clicking a villager who makes things opens its counter in place of the game's trades window (sneak, or press Classic trades, for those). You choose the kind of thing (a toolsmith's pickaxe, axe, shovel, hoe; a weaponsmith's sword, axe, spear; an armourer's helmet, chestplate, leggings, boots) and its material: stone, copper, iron, gold, diamond or netherite (chainmail for armour). Materials beyond the villager's level are greyed. Netherite needs a netherite ingot you bring. The counter shows the price, time, materials and steps. You pay when you order, and the villager earns a trade's experience. While the thing is made, the counter lights each step and shows its progress, and every order in the list has its own bar. You collect at the counter (straight into your inventory) or call an order off for a full refund. Players without the mod still get the classic window.
- **The smiths' catalogue is generated**: every kind in every material the game has, with prices and times that rise with the metal used and its fineness. An iron sword takes about half a minute, a netherite chestplate about two.
- **Merged the jobs overhaul from the `ccr-bb008427-cw5uxh` branch** ([pull request #1](https://github.com/pifini20-bit/wild-minds/pull/1)). Each trade works in steps at real stations (furnace or fire, anvil, water, grindstone, crafting table, lectern, loom...), making do at its workstation without them. What it makes has a quality (crude to masterwork), mishaps happen, players can lend a hand, and there are settings for each. Fixed in the merge: every trade had fallen back to a single generic step, because the steps were looked up by the trade's display word instead of its profession id; a smith whose workstation is a grindstone no longer says "no grindstone". On top of it, each smith's material has its own steps (stone knapped and bound; chainmail drawn, linked and riveted; diamonds cut and set; netherite fused in the fire; copper and gold heated as themselves), and the counter shows each step's station and marks the ones its workshop lacks.
- The branch's smithing groundwork (materials, parts, modular tools, molten metals, after Tinkers' Construct) comes along unchanged. As that branch says, it is not in the game yet: its items are not registered.
- The miner brings copper too (washed from gravel, or dug from open copper ore), and fetches first what an order is waiting on.
- Tests: 49 server game tests, including two new ones for the counter (every kind in every material; an order paid for, refused without netherite, called off, made step by step and collected). Four client tests; the new one right-clicks a toolsmith in a smithy and uses the counter. Two job tests now get 50% more time, as forging takes longer.

## 1.8.0

**Asked:** after 1.7.0, what next; "2 to 6 sound good" (fix the intermittent lumberjack test; counter extras; smithies that grow; apprentices; market day)

Wild Minds 1.8.0 (`release/wildminds-1.8.0.jar`).

- **Counter extras** (the ⚙ button): your own materials (handed over, only the work paid, given back if called off), care (quick, standard, a master's care: price, time and the odds of fine work), an enchantment as an enchanting table offers it (up to a level below the villager's), a colour (leather, wool, carpets, beds, shields), an engraving. Applied when the thing is handed over, after the maker's mark.
- **Smithies that grow**: in a village, a worker builds the stations its steps need and its workshop lacks, from materials its suppliers bring (and asks them for).
- **Apprentices**: children watch workers by day and learn their trades, starting as apprentices or journeymen when they take one up; novices working by a master rise without customers.
- **Market day**: every seventh day, stalls about the bell, what is ready a quarter cheaper, a wandering trader buying.
- **The intermittent lumberjack test failure, found and fixed.** The tests stand about 15 blocks apart at different heights, and the lumberjack looked for trees from the top of each column, so another test's floor overhead hid its tree. It now looks near its own height, which also finds trees under cliffs and overhangs in real worlds. While at it, I found three more ways tests could reach into each other, and fixed them: global resets of chat offers and open counters, a bell found across tests, and jobless villagers taking another test's workstation. The bell fix also applies in game: without a meeting place of its own, a villager uses only a bell at its own height.
- Fixed: villagers no longer shy away from wandering traders and their llamas.
- Tests: 54 server game tests (five new) and five client tests (one new, with screenshots of the counter's options, a market, an apprentice and a smithy).

## 1.9.0

**Asked:** "continue expanding the villagers"

Wild Minds 1.9.0 (`release/wildminds-1.9.0.jar`). This is the next version on `main`. The smithing session's branch numbers its own work 1.7.0 to 1.9.0; none of that branch is merged here.

- **Families**: good friends court, and marry at the bell with the village gathered; they share a family name. Babies know their parents (from the game's own breeding), and parents call children home at dusk and run to them when they are hurt. Spouses, children and parents grieve long. Villagers answer questions about their family, and the ledger and the language model know it.
- **Meals**: lunch and supper are eaten from the cooks' shelves (nearest first). Bare shelves leave villagers hungry: glum, slower at work, and grateful for food. Meals run on game ticks, so they work with the daylight cycle off.
- **Requests**: a villager short of a material for an order, that nobody in its village brings or that it has waited on long, asks players for it and pays when it is handed over in chat. It answers "do you need anything?", and the ledger lists requests.
- Tests: 58 server game tests (four new) and six client tests (one new: the wedding, lunch, and a request answered in chat).

## 2.0.0

**Asked:** "use these for the mod" (with three jars: Epic Structures: Villages 2.0.0, MCA Capitals 1.3.7 and MCA Kingdoms 0.3.1)

Wild Minds 2.0.0 (`release/wildminds-2.0.0.jar`). The two MCA mods are Forge 1.20.1 add-ons to Minecraft Comes Alive. They can't run on Fabric 26.2, and their licences (one All Rights Reserved, one GPL-3.0) don't allow their code or text in an MIT mod. So their ideas are written anew here, with Wild Minds' own kingdoms, names, words and code. Epic Structures: Villages (data only, All Rights Reserved) is a suggested companion, tested alongside, not included.

- **Settlements and kingdoms** (`village/Realm`): every village is a named settlement of one of five kingdoms by its land (Aldermere, Thornwald, Whitecrest, Sunreach, Ambervale). A town's bells are one settlement. Arriving shows its name and kingdom on screen. Villagers say where they live and which kingdom, and the ledger and language model know it. Saved with the world.
- **The crown** (`village/Crown`): each kingdom's biggest settlement (at least six grown villagers) is its capital. Its most respected villager is crowned Sovereign at the bell with the town gathered, with a Hand and a Commander. Heirs succeed: a grown child, else the Hand, else the most respected. The kingdom mourns its dead Sovereign. Morning decrees of a feast or a market day. Offices show in status tags, and anyone answers "who rules here?".
- **Knighthood**: a player in good standing with the Sovereign (reputation 20, or Hero of the Village) asks to be knighted and is: "Ser Steve, Knight of Aldermere", welcomed as such and charged a tenth less by the kingdom's villagers. "Your Majesty, ..." in chat speaks to the Sovereign if one is near.
- `/wildminds kingdoms` (anyone): the kingdoms, settlements, capitals, courts and knights. Settings `villages.kingdoms`, `crown`, `crownMinimum`, `decrees`, `knightStanding`.
- **Epic Structures: Villages**: its towns load with Wild Minds in 26.2. Their streets take Wild Minds' workshops, villages grow in them, and their several bells count as one settlement. It's listed as suggested in the mod's metadata.
- Fixed: a supplier (lumberjack, miner, farmer, shepherd) that can't get to whoever it's taking things to, because they're up on another level or walled off, now gives up on them after a few seconds of getting no closer. It takes what it carries to someone else and leaves them be for two minutes. Before, it kept trying forever.
- Fixed: a child picks someone to watch, and a novice a master to learn from, only on its own level (within three blocks up or down), so never someone it can't walk to.
- Tests made steady. Three more intermittent failures were tracked down to tests reaching into each other, or to 1.9's courtship. Each of these now passes:
  - the opinion-of-a-neighbour chat test: good friends now court and keep together, so the friend could step into the player's line of sight;
  - the apprentice test: a child could pick a worker from the test four blocks below;
  - the lumberjack test: its wood went to a smith in another test.
  Only the crown's own tests may crown anyone in the test world, so another test's bell can't hold a coronation that calls workers away. The full server suite then passed ten runs in a row, and again in the release build.
- Tests: 60 server game tests (two new) and seven client tests (one new: arriving in a settlement, a coronation, a knighthood asked in real chat, and the kingdoms list).

## 2.1.0

**Asked:** "make the self pr0gression more natural" / "no i mean the villages as well"

Wild Minds 2.1.0 (`release/wildminds-2.1.0.jar`).

- **Villagers learn by doing** (`job/Practice`). All their work teaches them, not only trading with players:
  - What teaches: things made, hauls, trees, veins, stations and houses.
  - How much: more for new work and harder work, more for well-made pieces (a little for botched ones), half as much again beside a better hand, and by each villager's own knack.
  - Pace: slower the higher they go (a novice in a day or so, a master in weeks).
  - They rise the game's own way (new trades and the glow), at most a level a day by their own work, and say so; a neighbour is glad, and nearby players see it in chat.
  - Practice pieces between jobs, put aside for any order.
  - Market sales count as trades.
  - Learning from a better hand now goes past apprentice. A grown child's head start comes the game's own way: apprentice at once, journeyman the next day if it watched long enough.
  - The ledger and the language model know how each is getting on. Settings `jobs.practice`, `jobs.learning`.
- **Villages grow for their own reasons**:
  - Why they build: newlyweds without a home, work going begging, or someone without a bed. Never while hungry, grieving or raided.
  - Votes: each voter gives its own reasons.
  - Materials: real wood and stone, brought by the lumberjack and miner, fetched by the builder, or handed over by a player in chat.
  - Building: by day only, with neighbours at leisure lending a hand (faster).
  - A second bed for a couple; the beds are kept for whom the house is for.
  - Moving in: newlyweds or the bedless move in; for work, a traveller comes from another settlement of the kingdom and takes a bed.
  - `/wildminds village` says who each house is for.
- **Settlements grow** from hamlet to village (6), town (15) and city (30), shrinking only two short. Growth is announced with the bell, fireworks and cheering, and shown in the arrival title, chat, the ledger and `/wildminds kingdoms`.
- **Fixed** (found while testing):
  - A house could be built over villagers standing in it, suffocating them. Builders and helpers now work from outside the walls, anyone in the way of a block is moved out first, and a player in the way is asked to move.
  - A settlement (and a capital) was counted while its villagers were unloaded and its blocks still loaded, so a town walked away from seemed empty. Now only live settlements are counted.
  - A house site was found from the world's highest block, so a village under a cliff, an overhang or a big town's upper level found no room. It now looks for the ground near the bell's own height.
  - A house was abandoned forever if its bell was gone; it's now let go.
  - Grown children jumped straight to journeyman, and novices rose instantly beside a master, outside the game's own level-up.
- **Tests**: 63 server game tests (three new, two reworked) and eight client tests (one new: a baker's rise, the ledger, a house built for newlyweds with helpers, a settlement growing into a town). The full server suite passed eight runs in a row; after the last fixes, six of seven more runs passed, as did the release build. The one failure was a timeout in the chat-order test, which now reports what its smith was doing. One further run stalled in the test harness before 23 tests had started, so no test ran or failed.
  - The test world is kept between runs, so it forgets old projects at start.
  - Only bells the growth tests name vote on their own.
  - The growth arenas are walled and placed out of reach of other tests.
  - Two chat tests call the villager by name.

## 2.2.0

**Asked:** "https://bloxelizer.com/ use this website to make a structure library for this mod and apply them to the villages"

Wild Minds 2.2.0 (`release/wildminds-2.2.0.jar`). Bloxelizer couldn't be used from here: it blocks automated visits with a Cloudflare bot check, and that wasn't worked around. So the user makes the builds there and uploads the exports, and this release is the library they go into. No Bloxelizer builds are in it yet.

- **The importer** (`tools/library.py`): reads Sponge schematics (v1 to v3), Litematica files and structure `.nbt` files. It:
  - trims the build and finds its front door, adding a doorstep that joins the village streets;
  - adds a footing (cobblestone, or sandstone in the desert) carried down to the ground on slopes, and a villager for homes and workshops;
  - remakes it in the five village styles (main wood becomes the style's; sandstone with jungle doors in the desert);
  - writes what it is beside it: kind (home, workshop, town or capital building), title, beds, trade, size and door.

  `list` and `remove` manage the library.
- **The library in the mod** (`village/Library`): read as a world starts and when data is reloaded.
  - Its homes and workshops join the game's village house pools.
  - Growing villages build from it: a library home for a family (one with two or more beds for newlyweds), a workshop for a trade the village has nobody of (Wild Minds' own five workshops count too), a town's buildings once it's a town, and a hall once it's its kingdom's capital.
  - Each reason has its own vote speech and voter reasons; status tags and the ledger name the building.
  - These buildings use 2.1's materials, helpers and bed-keeping. The library's sizes, doors and beds come from its descriptions.
- **What the village lacks:** a village of five or more with nobody of a trade (and no workstation for it) votes to build that trade's workshop, and a traveller comes for the work. It counts only its own people: those who meet at its bell.
- **Fixed:**
  - A villager putting in a station its workshop lacks (an anvil, a water cauldron...) could put it where it, or someone else, was standing and be built into it. Whoever stands there now steps aside first.
  - The ground check used a call the game has deprecated.
  - In the tests, the village-life client test spawned its armourer inside the wall behind its blast furnace.
- **Tests:** 66 server game tests (three new: the library read and in the village pools; a capital's hall then a town's tavern; a workshop for a missing trade with a traveller). The full suite passed in most runs. Failures were the long-standing AI-model test flake, and one run where the test harness stalled with tests never started (also seen once in 2.1).
  - Four test builds, one per format, are written by `tools/fixtures.py` and imported into the test resources only. They're not in the mod.

## 2.3.0

**Asked:** "In the mean time work I territorys" (while the Bloxelizer builds are made)

Wild Minds 2.3.0 (`release/wildminds-2.3.0.jar`): territories (`village/Land`).

- **Land:** each settlement holds land around its bell by its size (3, 5, 7 or 10 chunks for a hamlet, village, town or city; `villages.landSize`).
  - Where lands meet, each holds what's nearer its bell. Land reaches 48 blocks up and down.
  - A kingdom's land is its settlements'. Everything about "which settlement is this" (titles, people, the crown, the ledger) now goes by land.
- **Crossing:** players are told above the hotbar when they cross into another kingdom, out into the wild, or onto their own plot.
- **Border posts:** where a road leaves a settlement's land, a fence post in its kingdom's wood with a banner in its kingdom's colour (`villages.borderPosts`).
- **Vandals:** a settlement's people mind their buildings being broken in front of them: they tell the player off and think less of them. The third time, the whole settlement holds the player a vandal, and its golems may turn on them too. Not on the player's own plot, and not creative-mode players.
- **Plots:** a player buys a chunk of a settlement's land in chat, away from where its people live, for emeralds (`villages.plotPrice`; more in towns, cities and capitals, half for knights). It's theirs to build on, and it's saved with the world.
- **Asking:** villagers answer "whose land is this?" and "where's the border?". `/wildminds land` (anyone) says where you are; `/wildminds kingdoms` lists land sizes.
- **Tests:** 71 server game tests (five new) and nine client tests (one new: the border post, crossing into another kingdom, leaving for the wild, `/wildminds land`).
  - The test world now forgets old settlements at start, and the growth tests clear theirs.
  - Border posts are set only by the tests that ask for them.
  - The family client test's smith now gets a name no villager nearby shares. Two were once both Ulric, and the nearer one was handed the iron.
  - What a player was last told on crossing is forgotten when they log out. The territory client test read one left over from the test before it.

## 2.4.0

**Asked:** "ok i uploaded some fuilding files to git what i want u to do is break them down and create some original stiles from them so esentialy use them as assets" (after Bloxelizer and Build It turned out to block scripts, the builds were downloaded by hand and uploaded)

Wild Minds 2.4.0 (`release/wildminds-2.4.0.jar`): five original building styles, one for each kingdom, made from the uploaded builds by a new building kit (`tools/kit/`).

- **The uploads:** moved out of the repository's root into `sources/builds/`, untouched, with `CREDITS.md` listing each and who made it where the files say.
- **Reading:** the kit reads what they came as: Sponge schematics, Litematica files, an old MCEdit schematic (its numeric block ids put into names), three saved worlds (their builds found in the region files), zips and a rar. Blocks of other mods and old names become the game's own.
- **Breaking down:** each upload is parted into buildings, props and trees, the showcase plates, terrain and boxes taken away. Each building's walls are found and cut into bays: the spans between its posts and beams, or about its windows, with their shutters, sills and flower boxes. Its materials are noted by part. That gives 977 bays from 323 buildings, and 57 props.
- **The styles:**
  - Hearthwood (Aldermere, plains): timber frames over stone, jettied upper floors, brick roofs.
  - Mossbough (Thornwald, taiga): dark oak and pale oak lattice, mossy roofs, vines and arbours.
  - Rimehold (Whitecrest, snowy): white calcite, slate roofs, stepped stone gables.
  - Dustfront (Sunreach, desert): false fronts and covered boardwalks.
  - Lanterncourt (Ambervale, savanna): flared hipped roofs over decks with red railings, a pagoda palace.
- **What each style has:** two homes, three workshops (each with its trade's workstation and no other job site), two town buildings and a capital's, and three or four shaped buildings: 57 in all.
- **How they're composed:** each building repeats one window and one panel from its style's family of uploads, made over in the style's materials and symmetric about its door. The style's own roofs, porches, chimneys and towers are added, and it is fitted out inside (beds, table and chair, chest, workstation, ladders, lanterns).
- **Shapes** (asked: "MAKE SOME MORE ABSTRACT SHAPES"): storeys of any footprint (L, cross and pinwheel plans, circles, octagons, a ring round a courtyard, steps, floors jutting out), walls laid along each straight run of an outline, and roofs as height fields that fit any outline (hipped, gabled, cones and spires, domes, an eastern curve, flat with parapets or battlements). Seventeen shaped buildings: among them a turreted corner house, a leaning tower, a mushroom house, a battlemented round keep, a tower cluster, a stepped terrace house, a courtyard inn, a bathhouse of domes, twin towers joined by a bridge, and a pagoda.
- **From the tutorials** (asked: "SCRAPE THE NET FOR BUILDING TUTORIALS ON SHAPES AND BLOCK PALATTES", "LOOK AT SOME GRIAN VIDEOS"):
  - Read: the Minecraft Wiki's tutorials, guides found by search, Minecraft.net's article on Grian's mega-base tutorial, and pictures of Grian's builds on the Hermitcraft wiki. YouTube videos were not downloaded, as its terms don't allow it. Some sites (Sportskeeda, Planet Minecraft) refuse scripts, and were left alone.
  - Applied: walls mixed from a few related blocks, weathered ones low; roofs darker at the eaves and lighter at the ridge; a fascia under every eave; bands of colour at each floor; buttresses on long plain walls; balconies; each house its own wall colour; Lanterncourt's roofs curved, flared and flicked up at the corners; an observatory and a tower cluster after Grian's domed tower and clustered mansion.
- **In the game:** each style's homes and workshops are among its village style's houses, and growing villages build its homes, workshops, town and capital buildings.
- **Tests:** 73 server game tests (two new: every style's buildings are read, in their own village style only, joined to its streets, homes with beds and no workstation, workshops with theirs alone; all 57 stand whole with door and beds) and ten client tests (one new: a street of each style, its town and capital buildings, and its shaped ones, photographed in the game).
  - The growing villages of the other tests build from the library's test builds only.
  - The first client test hands its gift to the villager by name, as the family test does, since another villager may step into the player's sight line.

## The smithing line (released apart: 1.8.0 to 1.10.0)

While the releases above went on from 1.7.0, Wild Minds' own smithing was built on a branch of its own, and released there under the numbers 1.8.0 to 1.10.0 (its jars are in `release/smithing-line/`). It is kept here as it was released. Its own smithing was replaced, in 1.10.0 there and so in 2.5.0 here, by the real Tinkers' Construct, Overgeared and Immersive Smithing.

**Asked:** "Another Claude code agent is overhauling the job trading what I want u to do is overhaul the jobs them self and make them really intecat and detailed also after that make a whole blacksmithing system inspired and build apon tinker's construct for the player" / "here take these two as well make the mod fabric 26.2 of course" (Overgeared and Immersive Smithing)

Wild Minds 1.7.0 (`release/wildminds-1.7.0.jar`):
- **Jobs in steps:** every trade's work goes in steps, each at a station near the workstation (a furnace or fire, an anvil, water, a grindstone, a cauldron, a crafting table, a lectern, a loom...), walked to in turn, or made do at the workstation (slower, rougher). Quality (crude to masterwork: durability, Unbreaking, the maker's mark, bigger batches), mishaps, players lending a hand (crouch and use the block being worked at), villagers talking a watcher through the work, and the workshop's missing stations in `/wildminds village`. Settings `jobs.steps`, `jobs.quality`, `jobs.mishaps`, `jobs.helping`.
- **Smithing**, after Tinkers' Construct, Immersive Smithing and Overgeared (their ideas, none of their code): modular tools (pickaxe, hatchet, shovel, broadsword, three-by-three hammer) from parts of twelve materials with traits, levels and ten modifiers, never breaking away; a part builder and a tool station; a multiblock smeltery (seared bricks, controller, tanks, drains) that melts, alloys (rose gold, amethyst bronze, steel, slimesteel, netherite) and pours through faucets into casting tables and basins, gold casts made round the thing itself; and forging by hand: a smith's forge with bellows and heat colours, tongs, smithing and stone anvils with a timed strike bar and heavy blows, hammer tiers, quenching in a cauldron on the hiss, polishing and refining at a grindstone, forge and anvil scores and the maker's name carried into the tools. Shown with the game's display entities, so no client code was needed; every texture drawn by `tools/smithing_textures.py`, every model and recipe written by `tools/smithing_data.py`.
- Villager smiths use smith's forges, smelteries and smithing anvils as their stations; masons make seared bricks and toolsmiths ingot casts.
- 50 server game tests (three new: the smeltery melting, alloying and casting; the tool station; an iron pick head forged by hand, quenched and polished) and a new client test that photographs a smithy and a smeltery.

### 1.8.0 (smithing line)

**Asked:** "Make it much much closer to tinker's also make way better models"

Wild Minds 1.8.0 (`release/smithing-line/wildminds-1.8.0.jar`):
- **Tinkers' Construct 3's tools and parts:** eleven tools (pickaxe, sledge hammer, mattock, pickadze, excavator, hand axe, broad axe, kama, dagger, sword, cleaver) from eleven parts (pick head, small axe head, small blade, adze head, hammer head, broad axe head, broad blade, large plate, tool handle, tough handle, tool binding), with their stats worked out as in Tinkers' 3 (heads averaged, handles multiplying, bindings adding) and their own work: three by three by the face struck, whole trees felled, crops harvested and replanted, shearing, beheading, stripping, paths, tilling. Broad tools take a tool forge. Upgrade and ability slots; a new ability, expanded. Two new alloys, pig iron (tasty) and hepatizon (insatiable), and what goes into them (clay, blood, obsidian, quartz).
- **Screens as in Tinkers':** the part builder (blank patterns, part buttons drawn in the material, a material stats panel), the tool station and tool forge (tool buttons, the parts shown where they go, a stats panel), the smeltery (melting slots with heat bars, the molten metals in layers to click, the fuel gauge); the smeltery is a container hoppers can feed.
- **Molten metals are fluids:** eighteen of them, each with its own animated still and flowing surface and its own bucket; they flow like lava and burn; buckets fill from and pour into the smeltery; the smeltery's pool, the faucet's stream and the metal in a cast all show the metal's glowing, churning surface.
- **Much better models and textures:** every part and every tool layer drawn in each of fourteen materials, each with its own look (wood grain, stone speckles, flint chips, bone, metals' shine, amethyst facets, slimesteel bubbles...), chosen by the tool's own materials; broken tools without their heads; many-part block models: the tank (seared posts, glass, the lava showing within), the faucet with its flange, the casting table's sunken well and legs, the deep casting basin, stout wooden tables, the tool forge on iron legs, the smith's forge's coal bed sunk in its rim; seared stone, cobblestone and glass.
- 51 server game tests (new: the part builder; the tool station and tool forge, materials in order, broad tools, the mattock, a broken tool mended); the client test photographs the smithy, each screen, the smeltery pouring through a faucet and from above, and a pool of molten gold.

### 1.9.0 (smithing line)

**Asked:** "And make 200+ items with cross combinations and if U find a way make it compatible with any mod"

Wild Minds 1.9.0 (`release/smithing-line/wildminds-1.9.0.jar`):
- **206 items**, and tens of thousands of tool combinations (any material in any part): six more tools (scythe, vein hammer, rapier, katana, frying pan, battlesign), five more parts (tough binding, wide guard, hand guard, pan, sign plate), **plate armour** (helmet, chestplate, leggings, boots from plating and maille, worn in its material's colours), casts in gold, sand and red sand for every shape (sand casts used up in one casting, red sand for the hottest metals), nuggets and blocks of the alloys, seared pavers, tiles, fancy and triangle bricks, stairs and slabs.
- **Thirty-six materials**: cactus, paper, prismarine, end stone, netherrack, blaze and obsidian from the game; and ten other mods' metals (tin, silver, lead, nickel, aluminium, zinc, platinum, osmium, uranium, cobalt) with five alloys (bronze, brass, electrum, invar, constantan), each with a fluid, bucket, traits and its own look. Eleven new traits (prickly, writable, aquadynamic, alien, hellish, autosmelt, duritae, lightweight, holy, heavy, radiant).
- **Works with any mod** that uses the common `c:` tags: its ingots, nuggets, blocks, raw ores, ores and dusts melt (ores into twice the metal), molten metal casts into its own items, its metal tools and armour melt down by their names, and its metals' materials show up only when it is installed. Materials (`wildminds:materials/*`) and smeltery walls (`wildminds:smeltery_walls`) are tags any mod or data pack can add to.
- 53 server game tests (new: over two hundred items, another mod's tin melting and casting, armour and the new tools); the client test shows armour stands in plate armour.

### 1.9.1 (smithing line)

**Asked:** "Wtf are those textures search the net for better textures"

Wild Minds 1.9.1 (`release/smithing-line/wildminds-1.9.1.jar`): the smithing textures are now Tinkers' Construct's own art (SlimeKnights, MIT licence, notice kept in `assets/wildminds/textures/LICENSE_tconstruct.txt`): every tool part and tool layer coloured in each of the thirty-six materials by Tinkers' own palettes and sprite variants (`tools/tinkers_textures.py` does what Tinkers' does as the game runs), its gold, sand and red sand casts, alloy ingots, nuggets and blocks, seared bricks, stone, cobblestone, pavers, tiles, fancy and triangle bricks and glass, the smeltery controller (animated when lit), drain, fuel tank (the lava shows through its window), casting table and basin, the part builder's and tool station's tops and sides, the molten metals (Tinkers' animated surfaces, tinted), its bucket, and plate armour as worn. 53 server game tests pass; the client test's screenshots show it all.

## 2.5.0

**Asked:** "Port tinker's construct and overgeared to 26.2 for this mod but what about immersive smithing?" Then chose: relicense to GPL-3.0 and port Immersive Smithing too; merge everything into Wild Minds; remove Wild Minds' own overlapping smithing.

Wild Minds 2.5.0 (`release/wildminds-2.5.0.jar`; the same work was released on the smithing line as 1.10.0, `release/smithing-line/wildminds-1.10.0.jar`), on top of 2.4.0:

- **Overgeared** (StirDrem, MIT) ported from its 26.3 multiloader branch to Fabric 26.2, in `ports/overgeared`: its code under its own packages and the `overgeared` namespace, its data from the 1.7.0 release, converted to 26.2's formats. Everything works: tiered smithing anvils and their forging game, drafting table and blueprints, the three alloy furnaces, heated ingots and tongs, quality, knapping, fletching, its trades and advancements.
- **Immersive Smithing** (Otectus, GPL-3.0) ported from Forge 1.20.1 (its published 1.3.0 source) to Fabric 26.2, in `ports/immersive_smithing`, with the Forge pieces it used rebuilt in `com.otectus.immersivesmithing.port` (config, registration, networking, conditions, NBT on stacks, data loaders, and on the client the 1.20.1 block-entity renderers run inside 26.2's submit pipeline). The smith's forge, anvil, trough and grindstone, the work views, quality, maker's marks, the guide and pattern book all run. Not yet ported: the hand animations of tongs and hammers and the workpiece drawn in held tongs, hopper and pipe input to the forge and trough, its villager trades, and its Epic Knights, Spartan Weaponry, JEI and Jade integrations (none of those mods exist on Fabric 26.2).
- **Tinkers' Construct** (SlimeKnights, MIT) and its library **Mantle** (MIT), from Myrlin's Tinkers' Construct 3.12.4 and Continuum Mantle 1.12.3 (MIT ports to NeoForge 26.1.2), in `ports/tconstruct` and `ports/mantle`, running on a NeoForge layer in `ports/neoforge`: NeoForge's own classes (LGPL-2.1) relocated to `com.wildminds.port.neoforged`, its event bus, mod loading, configs, networking, registries, capabilities, conditions and custom ingredients rebuilt over Fabric, and its patches to the game redone as mixins (damage, death, drops, knockback, falls, jumps, potion effects, mining speed, block breaking, critical hits, attacks, projectiles, crafting, entity ticks; durability, attributes and enchantment levels from the item; brewing; fluid, block state and item models; armour layers; the HUD, field of view and movement input) and Fabric events (interactions, equipment, respawn, dimensions, tracking, tags, client ticks, tooltips, reload listeners). In play: the part builder, tinker station and tinkers' anvil with their screens, tools of every material that mine, fight and wear, modifiers, the melter, smeltery, casting and faucets, molten metals in the world and in tanks, armour, its bottles in brewing stands. Also its books (Mantle's book screen, `/mantle book` client commands), its gadgets, its world generation (NeoForge's biome modifiers applied through Fabric's biome API: cobalt ore, slime geodes, Tinkers' slimes; its slime islands as data structures), and its plugins for JEI, REI, Jade and Crafting Tweaks, compiled against those mods' Fabric 26.2 builds (not bundled) and found through their entrypoints, with NeoForge's recipe sync to clients ported for them (and for the books' recipe pages). Its Apotheosis and JSON Things plugins are left out: those mods have no Fabric 26.2 build.
- **Wild Minds' own smithing is removed** (its tools, parts, materials, smeltery, casting, hand forging, plate armour, molten metals and their textures, recipes and translations), as chosen, now that the real mods are in. Villagers' jobs use the ported mods instead: their smelteries, melters, heaters and furnaces and Immersive Smithing's forge count as a smith's fire, all three mods' anvils as its anvil; the toolsmith makes Tinkers' ingot casts and the mason its seared bricks.
- Wild Minds is **GPL-3.0** from this version on (MIT before; see `LICENSE`), as Immersive Smithing requires; each port keeps its own licence file in the jar.
- **Fixed: the 1.10.0 jar crashed on start in a real install** ("Invalid receiver type interface net.minecraft.core.Registry"): the NeoForge layer's extension interfaces were only added to the game while compiling and in development runs (Loom's interface injection). Mixins generated from `ports/neoforge/injected_interfaces.json` by `tools/port/gen_injection_mixins.py` now add them at run time, the build fails if the two disagree, and `tools/port/prod_server_test.sh` boots a real Fabric 26.2 server with the built jar (1.10.0 crashes there, 2.5.0 starts).
- Merged with 2.4.0 (kingdom styles, territories, the structure library, natural progress, settlements and kingdoms, families, the workshop counter): 82 server game tests and the client tests, Tinkers' among them (Tinkers' blocks, fluids, armour, screens and books; optionally JEI, REI and Jade).

## 2.6.0

**Asked:** "Remove the Moog's path dependency"

Wild Minds 2.6.0 (`release/wildminds-2.6.0.jar`): Moog's Paths is no longer needed. The road from a new house's door to the bell is Wild Minds' own (`village/Roads`): the way is found over the ground (steps of at most one block, round houses, walls and farms, along the village's streets where they go its way, across water at a cost) and laid three wide with ragged edges, as a dirt path (smooth sandstone in the desert) with plank bridges over water in the village's wood; with no way found, a trodden path straight to the bell, as before. A road is only ever found and laid on the village's own ground (within its land, where villages have land, and not much further from the bell than the house): Wild Minds lays no paths out in the wild. Moog's Paths (which laid roads between villages in the wild) is declared a conflict, so the game warns if it is still installed. Moog's Structure Lib is still needed (it generates nothing itself).

Also fixed: players' (and creatures') saves failed every time with Tinkers' attributes on them ("Failed to encode value ... DeferredHolder{... tconstruct:...}", logged at each autosave, and those attributes not saved): the NeoForge layer's holders are now unwrapped to the registry's own before they are encoded, as NeoForge does (a `Registry` mixin). The flood of those errors had also been slowing the game tests into timeouts. All 84 server game tests pass (new: a road goes round a wall through its gap, bridges a stream and is laid as a dirt path, and is not found outside the ground it is given).

**Repository fix (after 2.6.0):** three packages of the Tinkers' Construct port (`modifiers/hook/build`, `modifiers/modules/build`, `tools/definition/module/build`; 42 source files) were never committed. The `.gitignore` line `build/` ignored every folder named "build", not just Gradle's. The released 2.5.0 and 2.6.0 jars were built with them and are whole, but a fresh checkout did not compile. They are recovered from the 2.6.0 jar: decompiled, with two decompiler slips mended by hand (generic casts in `SetStatModule`, lambda types in `SwappableToolTraitsModule`). Every recovered class matches the shipped jar's member for member, and all 84 server game tests pass. `.gitignore` now ignores only the top-level `build/`.

## 2.7.0

**Asked:** two images (a fantasy settlement pyramid, from farms up to a capital, and a hand-drawn map of five kingdoms) with "Do not copy the names and stuff just use these images as I spiration for the next update". Then chose all four parts: farms feed the realm, roads and trade routes, landmarks, dangers and ruins, and a realm map.

Wild Minds 2.7.0 (`release/wildminds-2.7.0.jar`). Only the images' ideas were used: no names, text or art from them.

- **The pyramid** (`village/Pyramid`): a settlement rises only on what's beneath it. A village needs two farms, a town three, a city four (homesteads it built, and farmers' composters near its bell). A town also needs two settlements of its kingdom within 1024 blocks, and a city two towns within 1536. A kingdom has at most 12 towns and 3 cities (`villages.maxTowns`, `villages.maxCities`). What a settlement waits for is shown in `/wildminds kingdoms`. Off with `villages.pyramid`.
- **Homesteads**: a village short of farms votes for one first, a farmhouse of two beds with a fenced, watered field sown with its land's crops, out at the edge of its land; a family moves out to work it. New villages may have them among their houses too.
- **Buildings of rank**: shrines (village), inns and guildhalls (town), temples and walled manors (city), in each kingdom's style, made by the kit (`tools/kit/realm.py`). Growing settlements build the ones their rank wants that they lack, first. The library has 112 buildings now.
- **Roads and caravans** (`village/Routes`): each settlement's road to the nearest greater one of its kingdom, laid leg by leg where the ground is loaded, in the kingdom's road style; caravans (a merchant and two laden pack donkeys on leads) walk finished roads when a player is near, and are announced when they come in. Off with `villages.tradeRoutes`.
- **The wilds** (`village/Wilds`): a landmark in each settlement's land (standing stones, obelisks, old wells), or a bandit camp beyond it (two in five), and a ruin further out for towns and cities (a tower over a crypt with a spawner and loot). Bandits gather when a player comes (not on Peaceful, where a camp stays empty and uncleared); killing them clears the camp, breaking the spawner the ruin; the settlement's people think well of whoever did it, and tell of all three when asked. Off with `villages.wilds`.
- **The realm's map** (`village/RealmMap`, `client/RealmMapScreen`): the Realm Map item (two paper, a compass, an ink sac) or `/wildminds map` opens a parchment map of the 2048 blocks about the player: land by biome, each kingdom's country and held land in its colour with borders, settlements by rank, the capital crowned, roads, camps, ruins and landmarks, and the player; zoom, drag and hover.
- 89 server game tests pass (new: `RealmLifeTests`, five of them); the new client test `RealmLifeClientTest` photographs the buildings, the camp, the ruin, a caravan and the map.

## 2.8.0

**Asked:** "Blend the structure much more into the environment and cluster places from the same Kingdom together more"

Wild Minds 2.8.0 (`release/wildminds-2.8.0.jar`):

- **Kingdoms hold whole countries** (`village/Regions`): the world is laid out in kingdom heartlands (a point in each cell of a grid 2048 blocks wide, placed by the world's seed, with borders bent by a slow two-octave noise). Each heartland is the kingdom whose villages its land mostly grows, sampled over it, and neighbouring heartlands of one kingdom make one country. A settlement founded is of the country it stands in, not of its own patch of land, so a kingdom's settlements lie together. The map washes each country in its kingdom's colour, inks the borders between them and letters each kingdom's name on each sizeable piece of its land. Crossing a border in the wild is told, and `/wildminds land` names the country of the wild. `villages.kingdomRegions` (off: by each patch of land, as before) and `villages.kingdomSize`. Settlements already founded keep their kingdoms.
- **Buildings settle into the land** (`village/Blend`), for growing villages' buildings and the landmarks, camps and ruins: trees in the way are felled whole, and a hillside over the floor is cut back; footings are carried down to the ground in the land's own earth (never into the void, never into a ruin's crypt); the ground about is sloped to meet the building and eased back to the land's lie; its ground layer takes the land's top, with ragged edges; the land's own plants (by climate) and a bush or two grow about it; snow lies on and about it where snow falls; ruins are mossy, cracked and vined. Only natural ground and plants are ever changed. Camps and ruins may now take somewhat steeper sites. `villages.blend`.
- Fixed: the land's own grass and podzol weren't counted as ground by the new code (26.2's `#dirt` tag no longer includes them; its `#substrate_overworld` tag does).
- 91 server game tests (new: `BlendTests`) and the full client suite pass, and a real Fabric 26.2 server starts with the jar. The realm's client test also photographs a camp and a ruin on identical hillsides, set down as before and settled in, and measures how much a kingdom's places lie together over 4096 blocks of land about its town: of places where villages grow within 600 blocks of each other, 89% are of the same kingdom by country against 72% by biome, and no place is the only one of its kingdom within 600 blocks (one was, by biome).
- Test runs on this machine: the village-growth tests (two villages building at once) sometimes stall or time out when run together. The same happens with the released 2.7.0 code, so it isn't caused by this update.

## 2.10.0

Based on 2.8.0. Removed Tinkers' Construct, Overgeared and Immersive Smithing, along with Mantle and the NeoForge compatibility layer used by the ports. Toolsmiths no longer offer ingot casts and masons no longer offer seared bricks.

## 2.11.0

Custom orders can yield Legendary, Mythic and Existence-class work. Weapons and armour gain enchantments above their normal caps, and exceptional baked food grants regeneration and, on the two highest grades, absorption. Mythic and Existence-class drops survive fire and lava. Existence-class gear never wears out.

## 2.12.0

Players can forge copper, iron and gold equipment at a smithing table, lit furnace, anvil and water cauldron. A craftable smith's hammer selects patterns and strikes the metal. Billets keep their hammer marks as they cool. The rhythm of the smith's blows determines the finished piece's durability.

## 2.13.0

Use an amethyst shard to engrave two glyphs into a sword. The blade preview and finished item show the chosen glyphs. Four pairings affect attack speed, movement, damage or armour while the sword is wielded.

A customer's Luck now improves every batch of a new workshop commission. Maximum Luck guarantees Existence-class.
