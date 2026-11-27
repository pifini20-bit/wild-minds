# Wild Minds

A standalone Fabric mod (Minecraft 26.2, Fabric API, Java 25) that gives vanilla animals minds of their own and makes villagers behave more like people. Villagers talk in speech bubbles drawn over their heads. It does not need Sigmund.

**Needs, beside Fabric API (1.6 on):** Moog's Structure Lib (3.4.2 or later) and Moog's Paths (1.2.0 or later), by FinnDog. Just Enough Structures is recommended alongside (its structure browser shows the workshops in the villages they're found in). Put all three in your mods folder next to Wild Minds.

**Download:** the newest jar is in [`release/`](release/) (each version is kept there; [`CHANGELOG.md`](CHANGELOG.md) says what each one changed).

Install it on your client (single player) or on both the server and the clients. A server can also run it alone: the behaviour all works, but its players won't see bubbles or status tags unless they have the mod too.

The animal behaviour is a port of the creature engine from your Dragons Library (`dragonslibrary` 1.3, its `fauna` package). Each animal gets a personality drawn from its own ID, so it is the same animal every time it loads. It remembers the creatures it has seen and how it feels about each, has needs, and has drives that compete for control. The library's arbiter decides which drive wins. The library's taming code is not included.

## Smithing (1.8, 1.9: after Tinkers' Construct)

A whole blacksmithing system for players, built on the ideas of three mods: **Tinkers' Construct** (tools put together from parts, materials with their own traits, a smeltery, casting, molten metals as fluids, part builder, tool station and tool forge screens), **Immersive Smithing** (metal heated at a forge with bellows, carried in tongs, shaped with hammer blows at the right heat, quenched, and graded by how well it was done) and **Overgeared** (a timing game for each blow, quality from Poor to Masterwork, stone anvils cut with a hammer, hammer tiers). None of their code is used: everything here is written for Wild Minds on Fabric 26.2. **The tools, parts, casts, smeltery, molten metals and plate armour use Tinkers' Construct's own textures** (Tinkers' Construct by SlimeKnights; its code and textures are under the MIT licence, kept beside them as `assets/wildminds/textures/LICENSE_tconstruct.txt`): `tools/tinkers_textures.py` colours its greyscale part sprites in each material's palette, picking each material's variant of a sprite (wood, rock, bone, metal...) as Tinkers' Construct itself does, for all thirty-six materials (six of them, which Tinkers' has no palette for, get a palette made from their colour). The few things it has nothing for (tongs, smithing hammers, the smith's forge, the billet) are drawn by `tools/smithing_textures.py`; run it first, then `tools/tinkers_textures.py <a checkout of Tinkers' Construct, 1.20.1>`. Everything is in the **Wild Minds Smithing** creative tab.

**Over two hundred items, and thousands of tools.** 206 items in all (tools, parts, armour, casts in gold, sand and red sand, ingots, nuggets and blocks of the alloys, buckets of every molten metal, the smeltery's blocks and its finer stonework), and every tool or piece of armour can be put together from any mix of materials (each part its own): tens of thousands of combinations, each drawn as it is made.

**Tools, as in Tinkers' Construct.** Seventeen tools, each put together from its parts:

| Tool | Parts | Does |
|---|---|---|
| Pickaxe | pick head, tool handle, tool binding | mines stone and ore |
| Sledge hammer* | hammer head, tough handle, two large plates | mines three by three |
| Vein hammer* | hammer head, tough handle, pick head, large plate | mines a whole vein of ore at once |
| Mattock | small axe head, tool handle, adze head | chops and digs (axe and shovel) |
| Pickadze | pick head, tool handle, adze head | mines and digs (pickaxe and shovel) |
| Excavator* | large plate, tough handle, large plate, tool binding | digs three by three |
| Hand axe | small axe head, tool handle, tool binding | chops, strips logs, hits hard |
| Broad axe* | broad axe head, tough handle, large plate, tool binding | fells whole trees |
| Kama | small blade, tool handle, tool binding | harvests and replants crops three by three, tills, shears |
| Scythe* | broad blade, tough handle, tough binding, tough handle | harvests five by five, cuts leaves three by three |
| Dagger | small blade, tool handle | quick stabs |
| Sword | small blade, tool handle, tool binding | sweeps |
| Rapier | small blade, hand guard, tool handle | swift, light thrusts |
| Katana* | broad blade, tough handle, wide guard, tough binding | heavy sweeping cuts |
| Cleaver* | broad blade, tough handle, large plate | heavy blows; may take its kill's head |
| Frying pan | pan, tool handle | bonk: knocks things flying |
| Battlesign | sign plate, tool handle | a sign to hit things with |

\* Broad tools, put together at a **tool forge**; the rest at a **tool station** (or a tool forge). Crouch to break one block with a three-by-three tool. Axes strip logs, shovel-headed tools make paths, the kama and scythe till, as the game's own tools do.

**Plate armour.** A plate helmet, chestplate, leggings and boots, each from its plating and maille, made at a tool station: protection and toughness from the plating's material, durability from both, worn in the plating's own colours with the maille showing at the waist and elbows. Diamond, emerald, netherite and reinforced (Unbreaking) go on armour.

**Thirty-six materials**, each part drawn in its own material, and each bringing its trait. Heads give a tool its durability, speed, damage and mining level (heads are averaged, as in Tinkers' 3); handles multiply them; bindings add durability:

| Material | Comes from | Trait |
|---|---|---|
| Wood, stone, flint, bone, cactus, paper, prismarine, end stone, netherrack, blaze | a part builder | ecological (mends itself), stonebound, jagged, splintering (may poison), prickly, writable (a slot more), aquadynamic (digs as fast under water), alien (grows with every level), hellish (hits harder against what is not of the Nether), autosmelt (smelts what it breaks) |
| Copper, iron, gold, obsidian | the smeltery, or the forge | dwarven (digs faster the deeper you are), magnetic (draws in what it breaks), lustrous (more experience from ores), duritae (often takes no wear) |
| Rose gold (copper + gold), amethyst bronze (copper + amethyst), steel (iron + coal), slimesteel (iron + slime), pig iron (iron + clay + blood), hepatizon (copper + obsidian + quartz) | alloys in the smeltery | enhanced (a slot more), crystalline, sturdy (often takes no wear), overslime (mends itself while held), tasty (feeds you as you work), insatiable (hits harder with every hit in a row) |
| Netherite (ancient debris + gold) | the smeltery | fireproof |
| Tin, silver, lead, nickel, aluminium, zinc, platinum, osmium, uranium, cobalt; bronze (copper + tin), brass (copper + zinc), electrum (gold + silver), invar (iron + nickel), constantan (copper + nickel) | other mods' metals, in the smeltery | lightweight (swings faster), holy (hits the undead harder), heavy (knockback), radiant (may wither), and others |

**Works with other mods.** Mods share common tags for their materials (`c:ingots/tin`, `c:ores/silver`, `c:raw_materials/lead`...), and Wild Minds reads them, as Tinkers' Construct does: anything in them melts in the smeltery (ingots, nuggets, blocks, raw ores and raw blocks, ores (twice the metal), dusts), so any mod's ores and metals melt, and molten metal casts back into that mod's own ingots, nuggets and blocks. Other mods' metal tools and armour melt down too, by their names ("bronze_pickaxe" into bronze). The ten other mods' metals and their five alloys (with their own fluids, buckets, textures and alloying) show up as soon as a mod adds them, and stay hidden otherwise. What each material is made of is an item tag (`wildminds:materials/<material>`), and what a smeltery may be built of a block tag (`wildminds:smeltery_walls`), so any mod or data pack can add its own planks, stone, ingots or bricks.

**Casts in gold, sand and red sand.** Gold casts last for ever. Sand casts are made by pressing a **blank sand cast** round the ingot, nugget or part lying on a casting table (you get the thing back); they are used up in one casting and can't take the hottest metals, which need **red sand casts**.

**The part builder** (screen as in Tinkers'): put in a **blank pattern** (planks and sticks) and a material (planks, cobblestone, flint, bone), click the part you want (the buttons are drawn in your material, and a panel shows what the material makes of a head, handle and binding), and take the part. **The tool station** and **tool forge**: lay parts in the slots (the buttons on the left show which part goes where for each tool) and take the tool, its stats, traits and grade shown beside it; or lay a tool in with modifiers or its head's material, and take it modified or mended. Both keep what is left in them, shown lying on their tops.

**The smeltery.** Build a hollow (up to 7 by 7 inside, 8 high) with a floor of seared bricks or stone under it and walls of **seared bricks, stone, cobblestone or glass** all round (glass lets you see the metal inside). The walls hold the **smeltery controller** (in the bottom row, facing out), at least one **seared tank** (pour lava in: its fuel, which shows through the tank's glass) and a **seared drain**. Open the controller: its screen shows what is melting (each with a bar of its heat), the molten metals pooled in layers (hover for how much; click one to have it pour first) and the lava it burns. Things melt into more than a furnace gives (raw ores half as much again, ore blocks twice), old tools and armour melt back down, and metals **alloy** by themselves. Hoppers can feed it. The metal pools inside, glowing and churning. Buckets take out (or pour in) a bucket's worth of the bottom metal, and **molten metal is a real fluid**: pour it out and it flows like lava, and burns. A **faucet** on a drain pours a stream of metal into a **casting table** (with a gold **cast**: ingots, nuggets, any tool part) or a **casting basin** (blocks) below it, when used or given a redstone pulse. To make a cast, lay an ingot, a nugget or a part on an empty casting table and pour gold round it. Seared bricks come from **grout** (clay, sand and gravel) fired in a furnace; village masons make them too, and toolsmiths make ingot casts.

**Forging by hand.** Cast parts are honest, common work. Parts forged by hand can be anything from crude to a masterwork:
1. **Heat it.** Feed a **smith's forge** (coal, charcoal, wood or a bucket of lava) and lay ingots on it, up to eight of one metal. The fire alone brings them to a dull red; crouch and use the forge with an empty hand to work the **bellows** and drive it to cherry red, orange or yellow. Kept white-hot too long, the metal scales, which costs it.
2. **Carry it** in **tongs** (use them on the forge). It cools in the air, never on the fire, and its work stays with it; put it back on the forge to reheat.
3. **Shape it.** Lay it on a **smithing anvil** with the tongs (crouch and use a smithing hammer on an anvil to make one, or on stone for a **stone anvil**: rougher work, and it crumbles after a while). Use the anvil with an empty hand to choose the part (the piece must be the right number of ingots: a pick head is two, a hammer head eight). Then strike it with a **smithing hammer**: a marker swings across a bar above the hotbar, and each blow counts as it stands, perfect in the gold, good in the green. Every blow quickens the marker and narrows the bands. Crouch for a heavy blow: twice the work, but rougher. Below a working heat the metal won't move. Stone hammers work copper, gold and rose gold; iron hammers iron, amethyst bronze, slimesteel and pig iron; steel hammers steel, hepatizon and netherite.
4. **Quench it.** Lower the shaped piece into a cauldron of water with the tongs. It hisses; lift it out (use the cauldron again) as the hissing stops. Too soon or too late costs it.
5. **Polish it** at a grindstone (crouch and use it with the part). Then, for some experience, each pass at the grindstone refines it further.

Each forged part carries two scores: **forge** (how well it was heated and quenched: its durability) and **anvil** (how well it was struck: its damage and mining speed), and the maker's name. A tool put together from forged parts carries their grade.

**Villagers use it too.** A burning smith's forge or smeltery counts as their fire, and smithing anvils as their anvil, in the steps of their own work (see below).

## Jobs in steps (1.7)

Villagers' work now goes step by step, each step at its own station near the workstation. A weaponsmith heats the steel at a furnace, forge or fire, hammers the blade on an anvil, quenches it in water, grinds the edge at the grindstone and fits the hilt. A baker kneads the dough at a table, lets it prove, bakes it in the oven and lets it cool. Every trade has its own steps. The villager walks to each station in turn, holding what that step works on, with that step's sounds and sparks. With no such station within a few blocks, it makes do at its workstation, a third slower and with rougher results, and says so. `/wildminds village` lists what each workshop is missing.

**Quality.** What a villager makes comes out crude, common, fine, superior or a masterwork. That depends on its level, how well kept its workshop is, its mood, any help it gets, and luck. Better tools, weapons and armour last longer (a masterwork also gets Unbreaking) and carry the maker's mark ("Fine work by Hester, Weaponsmith"); batches of things that stack come out a few more. A customer gets the best of what is ready. Villagers are proud of a masterwork and grumble over crude work.

**Mishaps.** Now and then a blade warps, a seam goes crooked or the bread burns, and the step is done again. Skilled villagers have fewer mishaps; making do without the right station makes more.

**Lending a hand.** Crouch and use the block a villager is working at (with an empty hand) to help: you work the bellows, hold the tongs, turn the wheel. The step goes faster, the thing comes out better, the villager likes you more, and you pick up a little experience. A villager working with a player nearby talks them through what it is doing.

Turn any of it off with `jobs.steps`, `jobs.quality`, `jobs.mishaps` and `jobs.helping`.

## Villages that grow (1.6)

**Workshops in the game's own villages.** New villages now have Wild Minds' workshops among their houses: a bakery (with its bread oven), a carpenter's workshop, an apiary with beehives and flowers, a miner's hut with its gravel pile, and a lumber camp with its log stacks. Each comes in all five village styles (oak for plains, spruce for taiga and snowy villages, acacia for savanna, sandstone for desert). A dozen-house village usually has one or two. Each workshop comes with a villager of the village to work in it, a bed, and a chest by the workstation, so whatever you put in the chest gets made into things. They join the streets like the game's own houses, and their stone footings reach down to the ground on slopes. This uses Moog's Structure Lib: its template pool access adds them to the game's villages without overwriting them (other village mods still work), and its pillar processor makes the footings. Only newly generated chunks get them. Turn them off with `/wildminds set villages.workshops false`, or change how often they appear with `villages.workshopWeight` (2 by default; the game's houses weigh 2 or 3 each).

**More supply chains:**
- The **farmer** hands over the wheat and vegetables it actually harvested (keeping six of each for itself) to the baker first, and to anyone else who needs them (the butcher's stews). With nothing harvested, it threshes at its composter.
- The **shepherd** walks out to the sheep around its loom and shears them. The wool goes to whoever makes beds (the shepherd itself and now the carpenter), carpets or paintings. It also goes as yarn to the leatherworker (bundles), the fletcher (bowstrings) and the fisherman (fishing lines). With no sheep about, it cards wool at its loom.

**Mining trips.** The miner goes out to ore lying open near the village (in a cave mouth, a cliff face or a ravine) and digs it out block by block, with the cracking animation and "There's iron here!". It only takes ore set in natural stone that it can stand next to in the open, never anything built, and gives up for good on ore it can't reach. It mines whatever the village is short of and its level allows: iron and coal at first, then gold, then redstone and lapis, and diamonds at expert. With no open ore nearby, it washes gravel at its sluice as before. Turn trips off with `/wildminds set jobs.trips false`.

**Villages that grow.** When a village has a workstation nobody works at (and whose job isn't full), but no jobless villager to take it and no spare bed, the villagers gathered at the bell put it to a vote. One of them asks "Shall we build a house?", each says "Aye!" or "Nay." in a bubble depending on their mood, and the first announces the count. If the vote carries, a builder (the carpenter if there is one, else the mason, else whoever's handiest) goes to a clear, level spot near the bell and builds a cottage there one block at a time, facing the bell, in the village's style. When it's done, a road is laid from its door to the bell using Moog's Paths (its path finder, plus its dirt road, snowy trail or desert highway types). If the road would taper away to nothing over a short distance, a plain trodden path is laid straight to the bell instead. Then a newcomer walks in from beyond the house to take up the spare job. A "no" vote waits until the next day. Players within 48 blocks see the vote and the news in chat. The status tag shows "Building a new house (40%)", and `/wildminds village` lists houses going up. Progress is saved with the world. Turn it off with `/wildminds set villages.growth false`, or speed it up with `villages.buildSpeed`.

## Jobs: villagers who make things (1.4)

Villagers with a job really make things now. During work hours each one stands at its workstation, holds what it is making, and works at it with its trade's sounds and sparks, smoke or splashes. When it finishes, the item really exists:
- **Orders come first.** Ask a villager in chat to make something ("can you make me an iron sword?", "I need 16 arrows", "how much for a cake?"). It names a price in emeralds and how long it will take, and asks "Deal?". Say yes and the emeralds come out of your inventory. When it's done it calls you (in chat too, if you're further away), walks over when you're near, and throws it to you; nobody else can pick it up. If it already has one ready, you get it at once. It also works on orders in its free hours, not just at work.
- **A chest or barrel touching its workstation** (beside, above, below or on a corner) is a workshop: it makes things from the materials in it and puts them back in it. Put iron and sticks next to a weaponsmith's grindstone and swords come out. No emeralds needed, just its time.
- **Otherwise it makes things to sell**, up to four, from its own supplies. Ask what it has ready.

**Where the iron and wood come from (1.5).** A village's miner and lumberjack supply everyone else:
- The **miner** washes gravel at its ore sluice for whatever the village is short of: iron, coal and stone at first, then gold, redstone and lapis, and at expert level, diamonds. It carries each haul to whoever needs it most (the smiths, the mason, the librarian, the cartographer and so on), walks over and hands it to them.
- The **lumberjack** fells trees near its chopping block, plants a sapling where each one stood, and carries the wood to the carpenter, the fletcher, the smiths (for handles) and anyone else who uses planks or sticks. It only fells trees that grew naturally: a trunk on soil, with naturally grown leaves at the top and nothing built touching it. Logs with placed leaves, log houses and anything next to planks, doors, stairs or slabs are never touched. With no tree nearby, it splits logs at its block.
- Everyone makes things from what they've been brought. A smith with an iron sword order and no iron waits for the miner, and says so ("Waiting for iron from Hester" in its status tag, and in chat when you ask). Orders come first: someone waiting on an order gets served first, even outside work hours.
- In a village with no miner (or one not yet skilled enough for diamonds), or no lumberjack, villagers fetch their own materials, which takes them half as long again.
- Turn it off with `/wildminds set jobs.supplyChain false`, or stop tree felling alone with `/wildminds set jobs.fellTrees false`.

Prices are lower for a friend (15% off) or the Hero of the Village (30% off), and 50% higher for someone it dislikes. Better-trained villagers work faster, and some things need experience: a novice weaponsmith makes iron swords and axes, a master makes diamond ones.

To see the whole village at a glance, type `/wildminds village` (anyone can use it): how many of each job there are and which are full, then every villager nearby with their job and level, what they're doing, the materials they have or are carrying for others, and their orders.

You can also ask: "what do you make?", "what are you making?", "is my order ready?", and "cancel my order" (you get your emeralds back while it's still being made). Ask a smith for bread and they'll send you to whoever bakes it, by name. The status tag shows the work too: *Forging an iron sword for Steve (45%)*.

What each trade makes:

| Trade | Makes |
|---|---|
| Armourer | iron helmets, boots, leggings and chestplates, shields; diamond helmets and chestplates (expert, master) |
| Weaponsmith | iron swords, axes and spears; diamond swords and axes (expert, master) |
| Toolsmith | stone pickaxes, iron shovels, pickaxes and hoes, shears; diamond shovels and pickaxes |
| Librarian | books, bookshelves, books and quills, lanterns, clocks |
| Cleric | potions of healing, swiftness, fire resistance and regeneration; bottles o' enchanting |
| Butcher | steak, cooked pork, chicken and mutton, mushroom and rabbit stew |
| Fisherman | cooked cod and salmon, fishing rods, campfires |
| Fletcher | arrows (eight at a time), bows, crossbows |
| Leatherworker | leather caps, tunics, pants and boots, bundles, saddles |
| Mason | stone bricks, brick blocks, polished andesite, chiseled stone bricks, quartz blocks |
| Cartographer | maps, compasses, item frames, glass panes |
| Shepherd | wool (from its own sheep), carpets, beds, paintings, shears; and the village's wool |
| Farmer | bread, hay bales, beetroot soup, pumpkin pie, golden carrots; and the village's wheat and produce |
| **Baker** | bread, cookies, baked potatoes, pumpkin pie, cake |
| **Carpenter** | crafting tables, chests, ladders, bowls, fences, barrels, doors, boats, beds, armour stands, jukeboxes |
| **Beekeeper** | honey bottles, honeycomb, candles, honeycomb and honey blocks, beehives |
| **Miner** | flint, coal, torches, and raw copper, iron and gold, redstone, lapis, and the odd diamond, washed out of gravel; and the village's iron, coal, stone, gold, redstone, lapis and diamonds |
| **Lumberjack** | oak, spruce, birch, dark oak and cherry logs, planks, sticks, saplings, charcoal, apples; and the village's wood |

### Five new jobs

Each has its own workstation, outfit and trades at all five levels:

| Job | Workstation | Recipe |
|---|---|---|
| Baker | Bread Oven (smokes from its chimney) | a furnace with five bricks over it |
| Carpenter | Joinery Bench | a crafting table with an iron ingot over it, planks around |
| Beekeeper | Honey Extractor (drips honey) | a honeycomb and a glass bottle in planks |
| Miner | Ore Sluice (splashes) | iron bars and gravel in planks, on two sticks |
| Lumberjack | Chopping Block | any axe on top of any log |

The workstations are under Functional Blocks in creative. A jobless villager takes one up like any other workstation. They look like part of the game: each is built from the game's own textures (bricks, oak planks and logs, a barrel, spruce planks, real water that takes the colour of the water nearby) with its own details drawn over them in the game's colours: the oven's fire and chimney, the bench's tools, drawer and vice, the extractor's honeycomb frames and tap, the sluice's trough and glints of ore, and an axe sunk in the chopping block. The outfits follow the game's own villager outfits: aprons, belts, braces, hats and tools over each villager's own robe, in the game's colours. The art drawn for this mod is drawn by `tools/textures.py`, and `tools/data.py` writes the models.

### At most two of each job

In each village (64 blocks around), no more than two villagers take the same job. A jobless villager passes over a workstation whose job is already full and finds other work. Villagers who already had a job before you installed this keep it. Change the number with `/wildminds set jobs.limit 3` (0 means no limit).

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
| `jobs.limit` | `2` | At most this many villagers per job in a village (0: no limit) |
| `jobs.limitRadius` | `64` | How far (blocks) a village reaches, for the limit |
| `jobs.crafting` | `true` | Villagers make things at their workstations |
| `jobs.orders` | `true` | Players can order things in chat |
| `jobs.useChests` | `true` | A chest or barrel by a workstation is used for materials and output |
| `jobs.stock` | `4` | How many things each villager keeps ready to sell |
| `jobs.speed` | `1.0` | How fast they work (2: twice as fast) |
| `jobs.supplyChain` | `true` | The miner and the lumberjack bring the others their materials; others wait for them |
| `jobs.fellTrees` | `true` | Lumberjacks fell naturally grown trees near their chopping block, and replant |
| `jobs.trips` | `true` | Shepherds shear the sheep around their loom; miners go out to open ore near the village and dig it |
| `villages.workshops` | `true` | New villages have Wild Minds' workshops among their houses |
| `villages.workshopWeight` | `2` | How often a workshop is chosen for a house (the game's own houses weigh 2 or 3) |
| `villages.growth` | `true` | Villages vote to build a house when they need a worker, build it, and a newcomer arrives |
| `villages.buildSpeed` | `1.0` | How fast a house goes up |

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

## Commands

All of these need operator rights except `/wildminds village`.

- `/wildminds get <setting>`: show one setting, for example `/wildminds get villagers.mode`.
- `/wildminds set <setting> <value>`: change one setting and save it. Examples:
  - `/wildminds set villagers.mode vanilla`
  - `/wildminds set animals.mobs minecraft:cow,minecraft:sheep`
- `/wildminds reload`: read the file again after editing it by hand.
- `/wildminds village` (anyone): the villagers near you, their jobs, work, materials and orders.
- `/wildminds mind`: show the mind of the nearest creature that has one: its personality, what it is doing, how strongly it wants each thing, its needs, how afraid it is and how much of that fear came from its herd, and how it feels about each creature it knows.

Villager changes apply right away to the villagers nearby. The animal list applies to animals as they load.

## Building and testing

The project builds on its own with `./gradlew build`. That also runs the 53 server game tests, which cover:
- herds, stampedes, startling, strays, food holders and tamed animals;
- each villager behaviour, and the settings;
- names, a trade being thanked and remembered, grief, wolves frightening sheep, grazing, drinking, a wolf's fury for her pup, an animal's "!", and memories surviving a reload;
- chat: a villager you look at answers and gives its name, a villager called by name from far away answers, chat aimed at no one gets no answer, rudeness and kindness, following, directions home, and opinions of a neighbour;
- gifts: flowers tossed, caught, held and pocketed; bread dropped, taken and eaten;
- its own words: counting, remembering a name, steady favourites, opinions;
- jobs: four jobless villagers with three bread ovens and a lectern end up as two bakers and a librarian, and the fourth may not take the third oven; a weaponsmith makes an iron sword from the iron and stick in the chest by its grindstone, into the chest; an order in chat is priced, paid (three emeralds), made, called out and handed over, and saved; asked for arrows, a smith names the fletcher; a smith's order waits for iron until the miner washes some and brings it, then is forged; a lumberjack fells a naturally grown tree but not a built log column with placed leaves, plants a sapling, and brings the wood to a carpenter whose order waits on it; requests are read correctly ("16 arrows" is two batches); every level of every new job makes real trades, never an empty one; a farmer's harvest feeds a baker's order; a shepherd shears its sheep and brings the wool to a leatherworker; a miner digs ore out of a rock face (leaving the rock) for a smith's order;
- villages: each village style's houses include the five workshops; a workshop placed over a drop stands on its stone footings carried down to the ground; a village with a spare workstation, nobody jobless and no spare bed votes, builds a cottage with its door toward the bell, lays a path to it, and a newcomer comes;
- smithing: a smeltery melts copper and gold, alloys them into rose gold and pours it through a faucet into an ingot cast; a part builder makes a wooden pick head from a pattern and planks (and none without a pattern, without enough planks, or from metal); a tool station puts an iron pick head, a wooden handle and a flint binding together (in any slots) into an "Iron Pickaxe" with both traits that mines as iron, a diamond makes it mine obsidian, a sledge hammer is made at a tool forge but not a station, a mattock digs and chops, and a broken pickaxe mines nothing until mended with iron; there are over two hundred items, and another mod's tin (as the test data pack tags it) melts from its ingots and ores, casts back into the mod's ingot and mends tin tools; plate armour, a frying pan and a katana are made at the station and forge, and new materials bring their traits; two iron ingots are heated at a smith's forge with the bellows, carried in tongs, struck into a pick head on a smithing anvil, quenched in a cauldron and polished at a grindstone, graded and marked with the smith's name;
- the local model, against a stand-in server: through Ollama it answers as itself and its follow request is acted on, a missing model is downloaded, an OpenAI-style server is asked the right way with its key, and with no server it answers in its own words.

The client tests (`xvfb-run -a ./gradlew runClientGameTest`): the first puts villagers and animals in front of the player, has them speak, shout, think and show marks, and checks the status tag of a villager being looked at. It then waits for two villagers to fall into conversation, types two messages to a villager in real chat and checks the answers, and saves screenshots of each stage. The second shows the five new jobs at their workstations, then orders an iron sword from a weaponsmith in real chat, watches it being forged, and checks the sword arrives and the emeralds were paid; then it watches a lumberjack fell a tree and carry the wood to a carpenter. The third places real plains villages until one has a workshop among its houses and photographs it, then watches a village vote, build a cottage and lay a road to it, and welcome a newcomer. The fourth builds a smithy (part builder, tool station, tool forge, casting table with a cast, basin, a tank of lava, a lit smith's forge with iron heating on it, smithing anvil, a pool of molten gold, armour stands in plate armour) with tools of many materials in the hotbar; opens the part builder, tool station, tool forge and smeltery screens; and photographs a smeltery with glass walls pouring through a faucet into a cast, and from above. The third also passes with Just Enough Structures loaded (`-PwithJes`). In two of those runs, though, the test harness deadlocked while closing the world after every check had passed, so the normal run leaves Just Enough Structures out.
