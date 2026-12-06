# Wild Minds

A standalone Fabric mod (Minecraft 26.2, Fabric API, Java 25) that gives vanilla animals minds of their own and makes villagers behave more like people. Its people are the Wild Folk, NPCs drawn with the player model, who talk in speech bubbles drawn over their heads. It does not need Sigmund.

**Needs, beside Fabric API:** Moog's Structure Lib (3.4.2 or later), by FinnDog. (Moog's Paths is no longer needed since 2.6: take it out of your mods folder, or it goes on laying its roads between villages out in the wild. Wild Minds warns at launch if it is there.) Just Enough Structures is recommended alongside (its structure browser shows the workshops in the villages they're found in). Put them in your mods folder next to Wild Minds. Epic Structures: Villages works alongside too (2.0), for bigger towns.

**Download:** the newest jar is in [`release/`](release/) (each version is kept there; [`CHANGELOG.md`](CHANGELOG.md) says what each one changed).

Install it on your client (single player) or on both the server and the clients. A server can also run it alone: the behaviour all works, but its players won't see bubbles or status tags unless they have the mod too.

The animal behaviour is a port of the creature engine from your Dragons Library (`dragonslibrary` 1.3, its `fauna` package). Each animal gets a personality drawn from its own ID, so it is the same animal every time it loads. It remembers the creatures it has seen and how it feels about each, has needs, and has drives that compete for control. The library's arbiter decides which drive wins. The library's taming code is not included.

## 2.26.0 · The champion's mask, to toggle

[Download Wild Minds 2.26.0](release/wildminds-2.26.0.jar).

**The mask, to toggle.** Use a champion and press **Mask**: *Auto* (on while its sword is drawn), *On* (always) or *Off* (never), each press taking it to the next. The setting is saved with the champion.

## 2.25.0 · The musician teaches a place its music

[Download Wild Minds 2.25.0](release/wildminds-2.25.0.jar).

**Teaching a place its music.** Use a musician and press **Music**. It takes the landmark nearest to it (within 24 blocks) and sets the next tune for it each time: the usual one for its kind, then cozy, calm, breezy, bold, home and market, and then none at all. You hear the tune at once, and from then on it plays there whenever anyone nears. It is kept with the landmark, even if the landmark is renamed.

## 2.24.0 · The Queen of the Night

[Download Wild Minds 2.24.0](release/wildminds-2.24.0.jar).

**The Queen of the Night.** A rare wild flower, a shut violet bud found in small patches about the overworld. At night, about once a week for each flower (`folk.bloomOdds`), it opens in white light with a chime, and closes again at dawn. Whoever is within ten blocks when it opens is rewarded: amethyst shards, emeralds, experience and night vision; the Wild Folk who see it say so, think the better of whoever stood with them, and the nearest gives a few emeralds. Picked while open it drops amethyst shards too.

## 2.23.0 · Real players' skins

[Download Wild Minds 2.23.0](release/wildminds-2.23.0.jar).

**Real players' skins.** As they first appear, about half the Wild Folk (`folk.playerSkinChance`) are given the skin of a real Minecraft player from `folk.skinNames` (Notch, jeb_, Dinnerbone, Grumm and Searge unless you change them) and keep it. Only the name is saved: every player's game fetches the skin from Mojang, wearing a built-in skin until it arrives, and draws a wide-armed or slim-armed body to suit it. The name is not shown anywhere: the folk keep their own names. `/wildminds skin <name>` gives it to the nearest of the folk, `/wildminds skin clear` takes it off.

## 2.22.0 · The musician, and the champion's mask

[Download Wild Minds 2.22.0](release/wildminds-2.22.0.jar).

**The musician.** A new trade for the Wild Folk, taken at a **music stand** (note block, paper, sticks). Musicians trade paper, string, amethyst, gold and diamonds for emeralds, and sell note blocks, bells, a jukebox and music discs. With a player near, a musician stops now and then to play a short tune on a harp, guitar, flute or bell, with notes rising from its head. The tune is a walk through a pentatonic scale, so it sounds well whatever it is. `folk.performances` turns it off.

**The mask.** A champion with its sword drawn wears a cloth mask over the lower half of its face (the six masked skins are drawn by `tools/skins.py`).

## 2.21.0 · Music for places

[Download Wild Minds 2.21.0](release/wildminds-2.21.0.jar).

**Place music.** Near a landmark, a tune for its kind of place plays from it (a cozy one at a cafe, a calm one in a library, a breezy one in a park, a bold one at an armory, a lively one at a market), fading as you walk off. They are short synthesized loops (`tools/music.py`) and follow the Music volume. `folk.placeMusic` turns them off.

## 2.20.2 · The Wild Folk notice things

[Download Wild Minds 2.20.2](release/wildminds-2.20.2.jar).

**They notice.** A potion that takes hold of a player standing near one of the folk, the rain starting or stopping, and thunder, each get a word from them. A folk who is fond of you (eight hearts) gives you a small present now and then, at most once a day. `folk.reactions` turns these off.

## 2.20.1 · The Wild Folk find their voices

[Download Wild Minds 2.20.1](release/wildminds-2.20.1.jar).

**Voices.** The Wild Folk have their own voices, made by `tools/sounds.py` (a breathy "hm", a gasp, a cheer, synthesized and written as ogg): three idle murmurs, two hurts, a death, two yeses, a no, a trade chirp, a cheer, and a hello that a traveller says on arrival. Everything they did with the villagers' sounds (greeting, refusing, trading, working, talking) uses them now. Vanilla villagers keep the game's.

## 2.20.0 · The Wild Folk

[Download Wild Minds 2.20.0](release/wildminds-2.20.0.jar).

**Villagers are vanilla again; the Wild Folk are new.** Everything Wild Minds did for villagers (talk, jobs, workshop counters, families, villages that grow, kingdoms) now belongs to a new NPC, the **Wild Folk**, drawn with the player model in skins of their own. Vanilla villagers are left as the game makes them. Wild Folk arrive as **travellers**; there is also a spawn egg.

**Their look.** Built-in skins, slim-armed, in an anime style: big two-tone eyes with a catchlight, a little blush, layered bangs, buns, tails and bobs, and an outfit for each job. There are six skins for each of 21 jobs (126 in all, drawn by `tools/skins.py`). Each of the folk keeps the same one.

**Talking to them.** Use one of the folk to open their menu: a dark panel beside them, with their name, a badge for their personality and one for their job, and up to ten hearts for how well they know you. Its buttons are **Talk** (opens chat to them), **Notes** (their nature, family, mood, what they love, where they live and the places they like), **Gift** (gives what you hold), **Follow / Stay**, **Workshop** and **Trade**. Sneak and use to trade at once. While you're talking with them, what they say also shows in a box at the foot of the screen, typed out as they say it.

**Personalities.** Each of the folk is Sunny, Elegant, a Night Owl, Tough, Energetic or Dreamy. It colours how they greet you and thank you, what they muse about, and what they do with their free time.

**Idle life.** When they're not working, they sit on steps and slabs, read, go for a jog, do squats, stand and take in a view, or visit landmarks. They talk about what they're doing.

**Landmarks.** Craft a landmark (iron, glowstone dust and polished blackstone) and place it to mark a place for the folk. Use it to name it and choose its kind from two columns: Home, Cafe, Tavern, Bakery, Library, Market, Park, Garden, Armory, Hospital, Monument, Viewpoint, Farm, Beach, Workshop, Art Gallery, Barn, Butcher, Hotel, Junkyard and Mob Grinder. It's a dark metal post with a glowing orb, and it gives light. The folk spend time at landmarks near them (they read in a library, sit at a cafe, train at an armory) and say what they think of them. The language model is told of the landmarks too, so you can ask them the way.

**Travellers.** Now and then, by day, one of the Wild Folk walks up from the distance to visit. They stay three days, then say goodbye and go. If you win them over (three hearts) and they have claimed a bed, they settle and stay. Creative players get no visitors unless they have the `wildminds_travellers` tag. Settings: `folk.travellers`, `folk.travellerMinutes`, `folk.travellersNear`, `folk.stayDays`, `folk.heartsToSettle`.

**The champion.** A new job, taken at a **weapon rack**. Champions draw an iron sword and fight off monsters near their home. No hostile mob spawns naturally within `folk.championReach` blocks (48) of a champion's home or rack.

## 2.19.0 · The ruin guardian, and the forge remade

[Download Wild Minds 2.19.0](release/wildminds-2.19.0.jar).

**The ruin guardian.** Before the door of every ruin in the wilds kneels a guardian of dark, cracked stone, asleep on one knee with its head bowed, moss in its creases and a broken column on its back, leaning out over its shoulder. While it sleeps, a violet light breathes slowly in its chest. Come within nine blocks where it can see you (in survival), or strike it, and it wakes. Its head lifts first and the slit under its brow flickers alight; it loads its weight onto its fists, pushes itself up, rears back, and comes for you. Its blow is a two-fisted slam: both fists rise together high over its head, and come down about half a second after it starts, in a burst of dust thrown up from the ground it strikes, as the light in its chest flares; it throws you into the air. It has 80 health and armour 10, shrugs off knockback, and takes half damage while it still sleeps. Killed, it staggers, drops to its knees and sways there, topples face down, its lights go out, and it crumbles; what it guarded is thrown up out of the rubble: amethyst shards, cobbled deepslate, sometimes an echo shard. If it loses you, it walks back to its post and kneels again. There is a spawn egg (Ruin Guardian). Its body and its motion are keyed by hand in code (`RuinGuardianModel`, `RuinGuardianAnimation`); its texture is painted by `tools/art/guardian.py`.

**The forge.** The glaive, warhammer, arcane staff and aegis are drawn as their own items, in iron, copper, gold, diamond and netherite (`tools/art/forge.py`, in the palettes of the game's own tools of each metal). The aegis is a heater shield of its metal in your inventory and in frames, and blocks as a shield in your hand. The smith's hammer has its own sprite. A billet shows its metal when cut. Heated, it glows white-gold at its heart and red at its edges, then dims to a dull red as it cools, then goes cold; once shaped it is a forged blank, with a point and a tang. The Wild Forge screen (use a smithing table), in the game's own container style, shows every form as the item it makes, in the metal in your hand; click one to choose it. The chosen form is shown large, with what it awakens. The cost shows as the metal with how many it takes, and how many you have. The steps show as pictures: cut, heat, hammer (with the number of blows), quench.

**Smithing.** Strike while the billet glows bright, about once a second, for clean blows. A rushed blow, a late one, or one on dimming metal is heavy, and the hint says which. Quench while it still glows bright: quenched once it dims, the piece loses a temper grade. All clean blows give +35% durability, at least half clean give +20%.

How this release was made (the brief, the bars, the critics' rounds) is in [`studio/`](studio/).

## 2.18.0 · The Wild Forge

[Download Wild Minds 2.18.0](release/wildminds-2.18.0.jar). The smithing table opens a custom forge-planning screen where you can browse forms and preview each form's material cost and magical attunement. Forge progression now shows the shaped billet after its final anvil blow, alongside the heated and cold states.

## 2.17.0 · The mythic forge

[Download Wild Minds 2.17.0](release/wildminds-2.17.0.jar). Player smiths can now shape glaives, warhammers, arcane staves and aegises, beyond ordinary vanilla forms. Iron, copper, gold, diamond and netherite awaken different magical attunements; clean hammerwork still earns a stronger temper. The billet keeps its material and form between stations, and the finished relic bears its forge-name, maker and powers.

## 2.16.1 · Sword on the anvil

[Download Wild Minds 2.16.1](release/wildminds-2.16.1.jar). While choosing runes, the sword lies flat between the copper jaws. Nearby players see the sword beneath the crystal graver during the cut. It reappears in hand when the animation finishes.

## 2.16.0 · The engraving projection

[Download Wild Minds 2.16.0](release/wildminds-2.16.0.jar). A crystal graver spirals down through two counter-rotating seals above the anvil. A successful cut releases six rising facets. A failed cut collapses the seal and scatters broken crystal. Small motes drift above the plate between cuts.

## 2.15.1 · Blade etchings

[Download Wild Minds 2.15.1](release/wildminds-2.15.1.jar). Engraved swords now carry twin curling vines and a crescent near the guard. Each chosen rune adds a dark, fine-lined character along the blade, in the order it was cut.

## 2.15.0 · Engraving odds

[Download Wild Minds 2.15.0](release/wildminds-2.15.0.jar). All items can hold five runes. Right-click the engraving anvil with the item in your main hand and amethyst in your off hand. A successful cut on a stack engraves one item and returns the rest. The opening pair succeeds automatically. Runes three, four and five get harder, and a higher production grade improves the odds shown before each cut. Each valid attempt costs one shard in survival. A failed cut preserves the item and its existing runes. Existing six-rune items keep all six and are full. The inscription follows the item model. The anvil’s amethyst pulses on a 2.4-second loop, with orbiting sparks at idle, a ring of light on success and a violet fizzle on failure.

## 2.14.0 · The engraving anvil

[Download Wild Minds 2.14.0](release/wildminds-2.14.0.jar). Craft the engraving anvil with a regular anvil between two copper ingots and an amethyst shard directly above it. Place the station, hold a single piece of durable equipment in your main hand and amethyst shards in your off hand, then use the station.

Choose two different runes for the first cut. Each later cut adds one new rune and links it to the previous one. Weapons take **five individual runes** (four links). Other durable equipment takes six. Each cut costs one shard in survival. Search the 100-rune catalogue by name or effect and preview both bonuses before committing. The first cut alone has 9,900 ordered combinations. Leading and following runes grant different bonuses, with diminishing strength on later links. Existing 2.13 sword inscriptions occupy the first two slots and retain their bonuses.

## 2.13.0 · Engraving a blade

[Download Wild Minds 2.13.0](release/wildminds-2.13.0.jar). Hold a sword in your main hand and an amethyst shard in your off hand. Crouch and use the sword while looking into the air. Choose the first and second glyph on the engraving screen to preview their marks on the blade. **Cut into blade** spends one shard in survival and sets the pair permanently. Cancel to keep the shard.

| Glyph pair | Inscription | Effect while wielding the sword |
| --- | --- | --- |
| Wind + Edge | Gale | 12% faster attack speed |
| Wind + Guard | Slipstream | 5% faster movement |
| Stone + Edge | Cleave | +1.5 attack damage |
| Stone + Guard | Bulwark | +2 armour |

The marks use the enchanting-table alphabet and are visible in hand and in inventory. All seven vanilla sword materials support engraving, including player-forged and commissioned swords with their standard models. Each blade takes one pair. Existing enchantments, engravings in the lore, maker's marks and temper survive the cut.

### Lucky commissions

With workshop quality enabled, the villager remembers the customer's Luck level when a chat or counter order is paid for. Lucky orders are made fresh, even if the shelf has stock. Each higher level improves the quality roll. Maximum Luck guarantees **Existence-class for every batch**, even if the effect ends before delivery.

To try maximum Luck in Java Edition, use `/effect give @s minecraft:luck 600 255 true` before placing an order.

## 2.12.0 · Player smithing

[Download Wild Minds 2.12.0](release/wildminds-2.12.0.jar).

Craft a smith's hammer with two iron ingots side by side and a stick directly below either ingot.

1. Crouch-use a **smithing table with the hammer** to see the first pattern. Use it again to cycle through pickaxe, axe, shovel, hoe, sword, helmet, chestplate, leggings and boots. The table shows the cost.
2. Crouch-use the table with **copper, iron or gold ingots in your main hand**. Carry the sticks shown for the handle. You receive one billet and pay the normal material cost.
3. Crouch-use a **lit furnace or blast furnace** with the billet. The metal glows orange for 12 seconds. Carry it to any anvil.
4. Put the hammer in your **off hand** and hold the billet in your main hand. Crouch-use the **anvil** to strike. Listen to the ring and aim for one blow per second. A brighter ring and more sparks signal a clean hit. If the billet cools, heat it again. It keeps every completed blow, including between play sessions.
5. Once the shape is set, crouch-use a **water cauldron** while the billet is hot. Quenching uses one level of water and finishes the piece with your maker's mark. At least half clean blows grant 20% extra durability. A perfect run grants 35%.

## 2.11.0 · Exceptional commissions

[Download Wild Minds 2.11.0](release/wildminds-2.11.0.jar). A custom order can exceed Masterwork. An experienced villager, the right stations, help and master's care improve the odds. Each batch earns its grade when the villager finishes it.

| Grade | Equipment | Baker's food, when eaten | Stackable order bonus |
| --- | --- | --- | --- |
| Legendary | Double durability, Unbreaking II | Regeneration I for 8 seconds | +3 |
| Mythic | 2.5× durability, Unbreaking III | Regeneration I for 8 seconds and Absorption I for 60 seconds | +4 |
| Existence-class | Never loses durability | Regeneration II for 8 seconds and Absorption II for 60 seconds | +5 |

Eligible melee weapons gain Sharpness VI, VII or VIII. Bows gain Power VI–VIII, crossbows gain Piercing V–VII and armour gains Protection V–VII. These bonuses come with the grade. The counter's requested enchantment and engraving still apply.

All three grades glint and carry the maker's mark. Dropped Mythic and Existence-class items survive fire and lava. Batch bonuses stop at the stack limit. Eat a commissioned cake in hand for its effects. Placing it produces an ordinary cake block.

## 2.10.0

[Download Wild Minds 2.10.0](release/wildminds-2.10.0.jar). This version removes the bundled Tinkers' Construct, Overgeared and Immersive Smithing mods. Back up existing worlds before upgrading because blocks and items from those mods are no longer available.

## Kingdoms of a piece, and buildings that belong to the land (2.8)

**Kingdoms hold whole countries.** Before, a settlement was of the kingdom whose kind of village its own patch of land grows, so each kingdom was a scatter of every plains, taiga or desert patch across the world, the kingdoms mixed together. Now the world is laid out in kingdom heartlands, each about two thousand blocks across, with borders that wander as rivers and hills do. Each heartland is the kingdom whose villages its land mostly grows, and neighbouring heartlands of one kingdom run together into a single country. A settlement founded is of the country it stands in, so a kingdom's villages, towns and cities lie together. A desert village inside Aldermere's country is Aldermere's; it builds like the land about it, in sandstone. The same world always gives the same countries. Because a kingdom's settlements are near each other, its towns find the neighbours they need and its roads join them up.

- The realm's map shows each kingdom's country as one coloured land, edged in brown ink where it meets another, with the kingdom's name lettered on each sizeable piece of it.
- Crossing a border out in the wild is told too ("Over the border: the wild of Thornwald"), and `/wildminds land` says whose country the wild you're in belongs to.
- `villages.kingdomSize` makes the countries bigger or smaller. With `villages.kingdomRegions` off, kingdoms go by each patch of land, as before.

![The kingdoms' countries on the realm's map](docs/wildminds-2.8-map.jpg)

**Buildings settle into the land.** What villages build (houses, workshops, homesteads, halls), and the landmarks, camps and ruins about them, no longer look set down on the ground:
- **Trees in the way are felled whole,** trunk and crown, instead of being cut through or left poking through a roof. Where a hillside rises over the floor, the hill is cut back to it.
- **The footing goes down to the ground** in the land's own earth (sand and sandstone in the desert) wherever the ground falls away underneath. It never runs out into the void, and never fills a ruin's crypt.
- **The ground is sloped to meet it.** It's built up where the land falls away and cut down where it rises, easing back to the land's own lie a few blocks out, with the land's own top laid over it. Only natural ground is touched, never a road, a field or someone's wall.
- **Its ground is the land's:** a camp's floor or a yard's grass turns to sand in the desert, and its edges are ragged rather than a hard rectangle.
- **The land's own plants grow about it:** grass, flowers and wildflowers on the plains; ferns, podzol and berry bushes in the taiga; leaf litter in forests; dry grass and dead bushes in the desert; tall grass on the savanna. A bush or two stands against its walls, and snow lies on it and around it where snow falls.
- **Ruins look old:** mossy and cracked stone, and vines up the walls where vines grow. Landmarks get a little moss too.

![The same camp and ruin on a hillside: set down as before (left), and settled into it (right)](docs/wildminds-2.8-blend.jpg)

Turn it off with `villages.blend`.

## The realm: farms, roads, the wilds and the map (2.7)

A capital doesn't come from nowhere. A settlement now grows only on what's beneath it, roads join each one to a greater one of its kingdom, the country about them has its landmarks, bandit camps and ruins, and a map shows it all.

![A kingdom's homesteads](docs/wildminds-2.7-homesteads.jpg)

**Farms feed the realm.** A hamlet becomes a village only with two farms, a village a town with three, a town a city with four. A farm is a homestead the village built, or a farmer's own plot (a composter) near its bell. No farms, no village. So when a village with four or more grown villagers lacks farms, its first vote is for a **homestead**: a farmhouse of two beds in its own style, a fenced field watered by a channel and sown with the crops of its land, a composter at the gate and hay by the barn. A family (its unemployed or its farmers) moves out to work it, out at the edge of the village's land rather than among its houses.

**What a settlement stands on.** Besides farms, a town needs other settlements of its kingdom about it to trade with (two within a thousand blocks), and a city needs towns about it (two within fifteen hundred). A kingdom has at most twelve towns and three cities (`villages.maxTowns`, `villages.maxCities`), and one capital. A settlement already risen isn't brought down. `/wildminds kingdoms` says what a settlement is waiting for ("a town wants 1 more farm").

**Buildings of rank.** As a settlement rises it builds what its rank wants: a village its **shrine**, a town its **inn** and **guildhall** (and its market, tower and the rest), a city its **temple** and a **manor** with a walled garden. Each kingdom builds them in its own style: Aldermere's temple is a cross with a spire, Thornwald's has a mossy dome, Sunreach's a sandstone dome with corner domes, Ambervale's rises in curved tiers.

![Each kingdom's shrine, inn, guildhall, temple and manor](docs/wildminds-2.7-halls.jpg)

**Roads and caravans.** Each settlement's road runs to the nearest greater one of its kingdom: a hamlet's to the nearest village or town, a town's to a city, a city's to the capital. It's laid leg by leg wherever the ground is loaded, in the kingdom's road (a dirt path, smooth sandstone in Sunreach), bridged over water. When a player is near a finished road, a **caravan** walks it: a merchant ("Caravan for Oakhollow") with two laden pack donkeys on leads. When it comes in, players nearby hear of it ("A caravan from Brookdale has come in to Oakhollow."), and then it disbands.

![A caravan on the road](docs/wildminds-2.7-caravan.jpg)

**Landmarks, dangers and ruins.** About each settlement there's a **landmark** in its own land (standing stones, an obelisk, an old well), or (about two in five) a **bandit camp** out in the wild beyond it: tents, a campfire, a palisade and a chest of their loot. Come near and its bandits gather about the fire, three of them, four near a town (not in a Peaceful world: there the camp stands empty, and isn't cleared either). Kill them all and the camp is cleared; the settlement's people won't forget who did it. A town or a city also has a **ruin** further out: a broken tower over a crypt with a monster spawner and a chest. Break the spawner and the ruin lies quiet. Ask a villager about it ("any bandits about?", "any ruins near here?", "what's to see around here?") and they tell you what's out there and which way, and later that it was cleared.

![Each kingdom's bandit camp; a camp in the wild, its bandits gathered; a ruin; the landmarks](docs/wildminds-2.7-wilds.jpg)

**The realm's map.** Craft a **Realm Map** (two paper, a compass and an ink sac) and use it, or type `/wildminds map`. It opens on a sheet of parchment covering a thousand blocks each way. The sea and rivers are inked at their coasts. Mountains, forests, sand and snow each have their wash. Each kingdom's country (where its kind of village is found) is tinted in its colour, and the land its settlements hold is coloured deeper and bordered. Settlements are marked by rank: a dot for a hamlet, a house for a village, a tower for a town, walls for a city, a crown over the capital. Trade routes are dotted along their roads, camps are red crossed blades, ruins broken towers. You're the red marker, facing your way. Scroll to zoom in, drag to look about, and hover over anything to read it.

![The realm's map](docs/wildminds-2.7-map.jpg)

Turn the pyramid off with `villages.pyramid` (settlements then rise by their people alone, as before), the roads and caravans with `villages.tradeRoutes`, the landmarks, camps and ruins with `villages.wilds`.

The pyramid, the roads between settlements, the landmarks and the parchment map were inspired by a fantasy-settlement chart and a hand-drawn kingdoms map the user shared. Only the ideas were used: no names, text or art from them.

## Kingdom styles (2.4)

Each kingdom now builds in a style of its own, and its villages are made in it too. The styles are new, made by Wild Minds' building kit (`tools/kit/`) from the builds uploaded to `sources/builds/`. The kit breaks those builds down into parts, then puts the parts together into new buildings by each style's rules. No building is a copy of one of the uploads.

| Style | Kingdom (village) | What it looks like |
|---|---|---|
| Hearthwood | Aldermere (plains) | timber frames over stone ground floors, jettied upper floors, red brick roofs, shuttered windows, canopies over the doors, chimneys |
| Mossbough | Thornwald (taiga) | dark oak frames with pale oak lattices, mossy roofs tufted with leaves, vines from the eaves, leafy arbours at the doors |
| Rimehold | Whitecrest (snowy) | white calcite walls with stone corners, steep slate roofs, stepped stone gables, watch towers |
| Dustfront | Sunreach (desert) | sandstone ground floors under plank upper floors, false fronts, covered boardwalks on posts |
| Lanterncourt | Ambervale (savanna) | dark timber and sandstone screens, flared hipped slate roofs, raised decks with red railings, a pagoda palace in tiers |

Each style has box-shaped buildings and shaped ones, 57 in all:
- **Box-shaped (eight a style):** two homes (a cottage and a bigger family house, with beds for a couple), three workshops (each fitted out for a trade suited to the style, with its workstation and nothing else to take a job at), two town buildings (a market hall open below, and a tower, or a saloon for Dustfront) and a capital's (a hall with towers, or the pagoda palace).
- **Shaped (three or four a style, homes and town buildings):**
  - Hearthwood: an L-plan corner house with a round turret under a cone, a leaning tower whose floors jut out in a spiral, a pinwheel hall, and an observatory (a round tower under a copper dome on a ring of trim).
  - Mossbough: a burrow cottage of two overlapping circles under a mossy dome, a twisting round tower, and a mushroom house with a spotted red cap.
  - Rimehold: a spire house with a tall round turret, a cross-plan hall under a central spire tower, a battlemented round keep, and a cluster of towers of different heights, each with its own spire.
  - Dustfront: a stepped terrace house (flat roofs with parapets, a small dome on top), a battlemented courtyard inn round a fountain, and a bathhouse of three domes.
  - Lanterncourt: an octagonal pavilion, twin towers joined by a bridge hall over a gate, and a pagoda of four octagonal tiers.

Where they go:
- The game's villages of each style are made with that style's homes and workshops among their houses.
- Growing villages build from them: a home for a family, a workshop for a trade they lack, a town building once they are a town, and the capital's once they are the kingdom's capital.

Screenshots (taken in the game): `docs/wildminds-2.4-<style>.jpg`, each with a street of homes and workshops, the town and capital buildings, and the shaped ones.

### How the kit works

`python3 tools/kit/kit.py parts` breaks the sources down, and `python3 tools/kit/kit.py build` composes the buildings into the mod's library. `python3 tools/kit/kit.py preview DIR` draws pictures of them.
- **Reading:** it reads Sponge schematics, Litematica files, structure files, old MCEdit schematics (their numeric block ids), and saved worlds (finding the builds in their region files). It opens zips and, with unrar, rars. Blocks from other mods, and old block names, become the game's own.
- **Taking apart:** each upload is parted into its buildings, props and trees, without the showcase plates, terrain and boxes they were displayed on. 
- **Bays:** each building's walls are found (the faces the outside reaches) and cut into bays: the spans between posts and beams, or about the windows, each with what stands in front of it (shutters, sills, flower boxes, lamps) and what is set back in it. Its materials are noted by the part each plays.
- **Composing:** a style takes the bays of its family of uploads (the medieval houses for Hearthwood, the fantasy cottages for Mossbough, the white gabled houses, lighthouse and windmill for Rimehold, the saloons and barns for Dustfront, the Japanese houses, castle and pagoda for Lanterncourt) and makes them over in its own materials. A building repeats one window and one panel, symmetric about its door, with posts between them for a framed style. The style's own rules add the rest: its roofs, porches, chimneys and towers, and inside, beds, a table and chair, a chest, the trade's workstation (with a work corner from the interior kit), ladders between floors and lanterns.
- **Shapes:** a building is made of storeys, each with its own footprint of any outline: rectangles and their unions (L, T, cross and pinwheel plans), circles, octagons, rings round a courtyard, steps. Walls are laid along each straight run of the outline (bays and posts as on a box; a round outline gets a narrow doorway). A storey that reaches out past the one below stands on brackets. Roofs are height fields over a footprint, so one roof fits any outline: hipped, gabled, conical (a spire), domed, a gambrel, a shed, an eastern curve (shallow at the eaves, steeper to the ridge, slabs where it rises less than a step), or flat with a parapet or battlements. A lower roof stops where a taller part of the building stands. Flared eaves turn up at their corners.

### What the tutorials taught it

The composer follows what building tutorials agree on:
- **Palettes and texture:** a few related blocks mixed by weight rather than one flat block, the weathered ones (mossy, cracked, cobbled) likelier low and rarer high. Roofs are darker at the eaves and lighter toward the ridge.
- **Variety:** each house takes its own wall colour from its style's set (muted terracottas for Hearthwood, painted planks for Dustfront, pale woods for Mossbough), so a street reads as a street, as in Grian's colourful villages.
- **Eaves:** upside-down stairs under the roof's edge, a fascia giving a shadow line. Odd widths, so a ridge comes to a point over the door. Pitches of 63°, 45° and 22.5°, and roofs one to two storeys tall. Big buildings get several roof sections. Gaps under steep roofs are closed.
- **Breaking up flat walls:** bands of colour at each floor for the unframed styles (Rimehold's slate, Dustfront's red sandstone), stepped buttresses on long plain walls, small balconies on upper floors, recessed windows with shutters from the kit, and a heavy base under lighter walls with the brightest colour on the roof (Grian's "draw the eye upward").

Sources read: the Minecraft Wiki's tutorials (Color palette, Roof construction guidelines, Roof types, Walls and buttresses, Creating shapes), building-tip guides found by web search, Minecraft.net's article on Grian's mega-base tutorial, and pictures of Grian's builds on the Hermitcraft wiki (his mansion's cluster of towers, his fishing village's coloured row of houses, his observatory's domed round tower). YouTube videos weren't downloaded: its terms don't allow it.

### Credits

The builds the kit was made from were uploaded for this mod; `sources/builds/CREDITS.md` lists each one, who made it where the files say, and how each is used. Among them: the "4 Biome Assets" pack by Durtaf, the stall asset pack by ValturyCreations (free to use in builds and projects; not to be resold or redistributed as one's own), the Western Saloon by orchibuilds, and the MAPA house pack.

## Territories (2.3)

**Land.** Every settlement holds land around its bell, and more as it grows:
- About three chunks out for a hamlet, five for a village, seven for a town and ten for a city.
- Where two settlements' lands meet, the border runs between them: each holds what's nearer its own bell.
- A kingdom's land is all its settlements' land. Between kingdoms is the wild.
- Land reaches about 48 blocks up and down from the bell. Below or above that, it's another layer of the world.

**Crossing.** Coming into a settlement's land shows its name and kingdom, as before ("Hayhollow / A village of the Kingdom of Aldermere"). The text above your hotbar also tells you when you cross:
- over a border ("Over the border, into the Kingdom of Thornwald");
- out of the settled lands ("Leaving Hayhollow's land: the wild");
- onto a plot of your own ("Your land, in Hayhollow").

**Border posts.** Where a road leaves a settlement's land, it puts up a border post beside the road: a fence post in its kingdom's wood with a banner in its kingdom's colour.
- The colours are yellow for Aldermere, green for Thornwald, light blue for Whitecrest, orange for Sunreach and red for Ambervale.
- A map marks the banner like any other.
- A post goes up only where the road and its surroundings are loaded, and only one per crossing. As a settlement grows, new posts go up at its new edge, and the old ones stay.

**Vandals.** A settlement's people mind their buildings:
- Break part of the village's houses, workshops or fittings near its homes, workplaces or bell (not its fields or the wild) where its people can see you, and they tell you off and think less of you.
- Do it three times and the whole settlement holds you a vandal ("Vandal! Get out of Hayhollow!"). Everyone there thinks much worse of you, and its iron golems may turn on you too, as the game has it.
- Creative-mode players aren't counted.

**Plots.** You can buy a plot of a settlement's land from any of its people who thinks well enough of you. Stand on the chunk you want, away from their houses, and ask "can I buy some land here?":
- **Price:** they name it, 6 emeralds by default. It's more in a town or a city, more again in the capital, and half price for a knight of the kingdom.
- **Buying:** say "deal" and it's yours, and everyone near hears it.
- **Using it:** build and dig there as you like; nobody minds.
- **Who can't buy:** a villager who dislikes you won't sell, and nobody sells the chunks where people live.

**Asking.** Villagers answer "whose land is this?" (theirs, a player's plot, or nobody's) and "where's the border?" (how far their land reaches, and which kingdoms lie beyond). `/wildminds land` (open to everyone) tells you whose land you're in, its size, how far its edge is, and whose plot it is. In the wild, it tells you the nearest settlement and which way. `/wildminds kingdoms` lists each settlement's land in chunks.

Turn territories off with `villages.territories` (settlements then reach 80 blocks from their bell, as before), or just the posts with `villages.borderPosts`. Change how far land reaches with `villages.landSize`, and the price of a plot with `villages.plotPrice`.

## Structure library (2.2)

Wild Minds now has a library of buildings made outside the game: in a builder like Bloxelizer, with a schematic mod, or with structure blocks. Villages use them:
- **New villages:** the library's homes and workshops appear among the game's own houses, in all five village styles.
- **Growing villages build from it:**
  - **A family home:** one with beds for both newlyweds, or a home for someone with no bed.
  - **A workshop for a trade they have nobody of:** once a village has five grown villagers, it builds the workshop for a trade it lacks and sends for a worker ("We've no baker in this village. Shall we build a bakery, and send word for a baker?"). A traveller then comes and takes up the work. Wild Minds' own five workshops count too, so this works before you've added anything.
  - **Town buildings:** once a settlement has grown into a town ("We're a town now, and a town wants a tavern"), it builds each of the library's town buildings in turn.
  - **A hall for the Sovereign:** a kingdom's capital builds the library's capital building ("Our Sovereign holds court in a cottage!"). The Sovereign thanks the builders when it's done.
- **Building them:** everything from 2.1 still applies. The house's wood and stone are real, neighbours help, the builders work from outside the walls, and the beds are kept for whoever the house is for. Status tags and `/wildminds village` name the building ("Building a tavern (40%)").
- **Empty library:** villages build as before, and only the workshop-for-a-missing-trade reason is new.

Turn it off with `villages.library`.

**Adding a build.**
1. **Make it** in Bloxelizer (or any builder) and export it for Java Edition as a `.schem` (Sponge schematic), `.litematic` or `.nbt` (structure file). Bedrock's `.mcstructure` and old MCEdit `.schematic` files aren't read.
2. **Give it:**
   - a door in its front wall;
   - beds in a home (two or more for a family home);
   - a workstation in a workshop (its trade is taken from it).

   Build it standing on its floor, and keep it under about 24 blocks wide if you want it among a village's streets.
3. **Check the builder's terms** allow you to use what it makes in a mod. Wild Minds is MIT-licensed.
4. **Add it:** upload the file to me, or run the tool yourself:

   ```
   python3 tools/library.py add family_house.schem --kind home --title "family house"
   python3 tools/library.py add tavern.litematic --kind town
   python3 tools/library.py add great_hall.schem --kind capital --title "great hall"
   python3 tools/library.py add smithy.nbt --kind workshop
   python3 tools/library.py list
   ```

**What the tool does.** It turns the export into a village piece:
- trims it, and finds the front door (give it with `--door X,Y,Z`, or a side with `--front`, if it can't);
- adds a doorstep that joins the village streets, a footing that's carried down to the ground on slopes, and, for homes and workshops, a villager who comes with it;
- makes it in all five village styles. Its main wood becomes oak (plains), spruce (taiga and snowy) or acacia (savanna), and in the desert it becomes sandstone with jungle doors and fences. `--keep-materials` keeps it as built, and `--styles` limits it to some styles.
- writes the building into `src/main/resources/data/wildminds/structure/library/` and a short description of it (kind, title, beds, trade, size, door) into `data/wildminds/library/`.

A datapack can add to the library the same way.

## Natural progress: villagers and villages (2.1)

**Villagers learn by doing.** A villager gets better at its trade by working at it, not only by trading with you:
- Everything it does at its work teaches it a little: each thing it makes for its shelf, an order or its chest, each haul, tree felled, vein dug, station put in and house built.
- New work teaches most. The first loaf teaches more than the hundredth, and harder things teach more than easy ones. A piece that came out well teaches more, and even a botched one teaches something.
- Working beside a better hand of its own trade (an expert or a master above it) teaches it half as much again, with a lesson now and then besides.
- Each villager has its own knack, the same every time you meet it: a natural learns about a third faster, a slow learner a third slower.
- It gets harder the higher it goes. Steady work makes a novice an apprentice in a day or so, while a master takes weeks of play.
- It rises the game's own way (its new trades appear and it glows a moment), at most one level a day from its own work, and the rest keeps for tomorrow. It says so ("I've got the knack of it now!"), a neighbour is glad for it, players nearby see it in chat, and it remembers when.
- On a quiet day, with its shelf full and no orders, a craftsman now and then works a practice piece: the hardest thing it can make, the one it's made least, from offcuts. It isn't kept, but it's the better for it. An order puts it aside at once.
- Trading with you still counts as it always has, and isn't held to a level a day.
- Learning from a master now goes all the way up, not just to apprentice. A grown child who watched a trade starts as an apprentice the game's own way; one who watched long enough knows as much as a journeyman, and is one the next day.
- `/wildminds village` shows how each is getting on ("apprentice, nearly a journeyman; a natural"), and the language model knows it too.

**Villages grow for their own reasons.** A village builds a house when it has cause:
- newlyweds with no home of their own;
- work going begging (a workstation nobody works at, nobody free to take it, and no bed for anyone who'd come);
- someone with no bed (a grown villager sleeping rough, or a child growing up).

It doesn't think of building while it's hungry, grieving or raided, and it asks at most once a day.

**The vote.** Each villager votes for its own reasons and says them:
- The couple are for it ("Aye! A home of our own!"), and so are the carpenter ("Aye. I'll see it built.") and the lumberjack ("Aye, there's timber enough.").
- Parents are for it when the children need room.
- The hungry would sooner eat first ("Nay. Feed us first, then build.").
- The rest vote as their mood takes them.

**Building it.** The house's wood and stone are real:
- The village's lumberjack and miner bring them, as they bring the others theirs. The builder's status tag says "Waiting for wood from Saskia, for the new house".
- If nobody brings them, or the wait gets long, the builder goes and fetches some itself.
- You can hand the builder logs, planks or cobblestone in chat ("this is for you") and it takes what the house still needs, with thanks.
- It builds by day only, not at night, at meals, at the market or at a wedding or coronation.
- Neighbours at their leisure come and lend a hand ("Many hands, light work!"), and each one helps it go faster.
- The builders work from outside the walls, and the builder moves anyone out of the way of a block before it's placed. Nobody gets built into a wall. If a player is standing in the way, it waits and asks them to move.
- A house for newlyweds gets a second bed. The beds are kept for whoever the house is for until they move in, so nobody else takes them first.

**Moving in.** When the path to the bell is laid:
- Newlyweds, or whoever had no bed, move in, each to a bed of the house.
- For work going begging, a traveller comes from another settlement of the kingdom ("Good day! I'm Wren, from Millford. Word reached us Hayhollow needs a librarian."), takes a bed and takes up the work.
- A house built for the children to grow into keeps its beds for them.
- `/wildminds village` says who each house going up is for.

**Settlements grow.** A settlement is a hamlet (under 6 people, children included), a village, a town (15 or more) or a city (30 or more):
- When it grows into the next size, everyone nearby is told ("Haywell has grown into a town!"), the bell rings, fireworks go up and its people cheer.
- It only shrinks once it's two short of its size, so one death or a newcomer at the edge doesn't toss it back and forth.
- It's only counted while its villagers are loaded, so a town doesn't seem empty just because you walked away.
- Its size shows in the arrival title ("A town of the Kingdom of Aldermere"), in what villagers say, in `/wildminds kingdoms` and in the ledger.

Turn learning by doing off with `jobs.practice`, or change its pace with `jobs.learning`.

## Settlements, kingdoms and the crown (2.0)

**Settlements.** Every village is a settlement with a name of its own, given the first time it's found:
- It belongs to one of five kingdoms, by the land it stands in: **Aldermere** (plains), **Thornwald** (pine forests), **Whitecrest** (snows), **Sunreach** (deserts) and **Ambervale** (savannas). Names fit the land: Hayhollow and Millford in Aldermere, Wolfholt in Thornwald, Frostcrest in Whitecrest, Dunewell in Sunreach.
- A big town with several bells is one settlement, not several. Bells within about 100 blocks of each other count as the same town.
- Walk into a settlement and its name and kingdom come up on screen ("Hayhollow / The Kingdom of Aldermere"), marked if it's the capital.
- Ask a villager "what is this place?" or "which kingdom is this?" and it tells you. `/wildminds village` and the language model know it too.

**The crown.** Each kingdom's biggest settlement, once at least six grown villagers live around its bell, is its capital:
- Its most respected villager (the most skilled at its trade) is crowned **Sovereign** at the bell. The town gathers round, the Sovereign swears an oath, the bell rings, and players nearby are told in chat ("Ulric is crowned Sovereign of Aldermere! Long live Sovereign Ulric!").
- The next most respected becomes the **Hand of the Sovereign**, and a smith (or else the next in line) the **Commander**. Status tags show the office ("Weaponsmith, Sovereign of Aldermere").
- When the Sovereign dies, the kingdom mourns and the heir is crowned: a grown child, else the Hand, else the most respected.
- Some mornings the Sovereign decrees a **feast** at the bell that evening, or a **market day** in the capital (it opens even when it isn't the usual day).
- Ask anyone "who rules here?" and they'll tell you.

**Knighthood.** Stand well with the Sovereign (a reputation of 20 with it, or Hero of the Village) and ask to be knighted ("Your Majesty, will you knight me?"):
- You kneel, and rise as "Ser Steve, Knight of Aldermere". The whole town hears of it.
- From then on the kingdom's settlements greet you as their knight when you arrive, and its villagers charge you a tenth less, at the counter and in chat.
- Ask before you've earned it and you're told to serve the realm first.
- "Your Majesty" (or "Your Grace", "my liege", "Sovereign") speaks to the Sovereign if one is near, without having to look at them.

`/wildminds kingdoms` (open to everyone) lists every kingdom: its settlements, its capital, and its court and knights. All of it is saved with the world. Turn it off with `villages.kingdoms` (all of it) or `villages.crown` (just the crown).

**With Epic Structures: Villages.** Wild Minds works alongside it. Its bigger towns are settlements like any other, and with several bells each they still count as one town. Wild Minds' workshops are built among their houses, and its villages grow as before. Epic Structures is not included: install it yourself if you want it.

The settlements and the crown were inspired by the ideas of the Forge mods MCA Kingdoms and MCA Capitals (named villages, kingdoms, a ruler and knighthood). Nothing of theirs is used: they're for Forge 1.20.1 and need Minecraft Comes Alive. This is written anew for Fabric 26.2, with its own kingdoms, names, words and code.

## Families, meals and requests (1.9)

**Families.** Two grown villagers who are good friends, neither spoken for and not related, start courting:
- They keep near each other in their free time, and say sweet things ("Your laugh, Osric... it's the best sound in the village.").
- Courted a good while, they marry at their village's bell, and players nearby are told in chat. The neighbours gather round and the two say their vows. The bell rings, hearts rise, the guests cheer, and the couple share a family name from then on ("Fenna and Ada are married! They are the Fairweathers now.").
- Status tags show "Courting Osric", "Getting married to Osric!" and "At Hester and Osric's wedding".
- A baby born to two villagers knows them as its parents and takes their family name. Its parents, if not yet wed, soon will be.
- At dusk, parents call their children home ("Pip! Time to come home!" "Aww, five more minutes...").
- When a child is hurt, its parents run to it and don't forget who did it. Hurting a child also costs a player a lot of standing with its parents.
- A widowed villager grieves for days; a child who loses a parent, and parents who lose a child, grieve too.
- Ask a villager "are you married?", "do you have children?", "who are your parents?" or "what's your family name?" and it tells you. `/wildminds village` lists each villager's family, and the language model knows its family too.

**Meals.** At lunch (noon) and supper (towards evening), each villager eats something its village's cooks have made:
- It takes a loaf from the baker's shelf, a steak from the butcher's or fish from the fisherman's, nearest first. It holds the food up, eats it with the sound and crumbs, and heals a little. Now and then it says whose it was ("Mm, Nell's bread! The best.").
- What's eaten is gone from the shelf, so cooks keep cooking and their suppliers keep bringing. A village's food now really gets used.
- With food made in the village but none left on any shelf, villagers go hungry. They're glum, a quarter slower at their work, and say so ("Nothing to eat again..."). Food handed to a hungry villager is more than welcome ("Oh, thank you! I haven't eaten all day.").
- A village with no cooks at all lives on what it grows, as before.
- Meals keep to their times even with the daylight cycle switched off.

**Requests.** A villager with an order to make, short of a material that nobody in its village brings (iron with no miner, wood with no lumberjack), or that it has waited on a long while, asks players for it:
- A player nearby hears "If you've 2 iron ingots to spare, I'd pay 1 emerald for them."
- Hand it over in chat while holding it ("this is for you"). The villager takes what it needs (logs count as four wood, planks as one), pays you in emeralds (in proportion, for part of it), and thinks the better of you.
- Ask "do you need anything?" and it tells you. `/wildminds village` lists every request.

Turn these off with `villagers.families`, `villagers.meals` and `villagers.requests`.

## Village life: counter extras, smithies, apprentices, market day (1.8)

**More choices at the counter.** The ⚙ button next to Order switches the middle of the counter to its options:
- **Materials: yours.** You hand over the materials now (three iron ingots and two sticks for an iron pickaxe) and pay only for the work, about 40% of the price. The villager waits on no one for them. If you call the order off, you get your materials back too.
- **Care:** a *quick job* is 20% cheaper and 30% faster but rougher. A *master's care* costs 50% more and takes half as long again, but comes out fine or masterwork far more often.
- **Enchant:** any enchantment an enchanting table would put on the thing (Efficiency, Fortune, Unbreaking, Silk Touch on a pickaxe; Sharpness, Looting and the rest on a sword; Protection and the rest on armour), up to one level below the villager's own. An apprentice manages level I, a master level IV. Each level adds 3 emeralds and some time, and the enchanting table chimes as it's finished.
- **Colour:** leather armour dyed, wool, carpets and beds in any of the sixteen colours, a shield's face painted (+1 emerald).
- **Engrave:** a name or a few words (up to 24 letters) engraved on it, shown under the maker's mark (+1 emerald).

The Details side shows what you chose ("With master's care, Efficiency II, engraved "Ada"") and the new price and time. Hovering over an order shows its options.

**Workshops that grow.** In a village (one with a bell), a worker whose steps need a station its workshop lacks puts one in. Smiths build a furnace, an anvil and a water cauldron; a baker builds a crafting table; and so on. It picks a spot two or three blocks from its workstation on firm ground, against a wall if it can, and never on a road, on farmland or next to a door. It builds from the materials its village brings: 8 stone for a furnace, 6 iron for an anvil, 4 iron for a cauldron, wood for tables, barrels and lecterns. If it's short, it asks the miner or lumberjack, who bring the materials with their next hauls. It says what it's doing ("No anvil here. Time I built one." and then "There! A proper anvil at last."), and its work then goes at full speed and quality. Turn it off with `villages.smithies`.

**Apprentices.** By day, a village's children follow its workers and watch them at work. They ask "What's that for?" and are shown how ("Watch, Pip: now for quenching the blade."). What each child learns of each trade is saved with it, and its status tag shows "Watching Hester at work". A child who grows up and takes a trade it watched long enough starts as an apprentice, or after a long apprenticeship as a journeyman, with that level's trades: "I watched Hester at this when I was small." A novice or apprentice working near an expert or master of its own trade also learns from them as they work ("Keep the iron hot, Pip."), and rises a level even without customers. Turn it off with `jobs.apprentices`.

**Market day.** Every seventh day (`villages.marketEvery`), from morning to mid-afternoon:
- Villagers with things ready on their shelves set up stalls in a ring about the bell, hold up their wares and call them out ("Fresh bread! A quarter off today!").
- What they have ready sells a quarter cheaper, at the counter or asked for in chat.
- A wandering trader may come to the market, going from stall to stall and buying, then leave again. Villagers no longer shy away from wandering traders or their llamas.
- A stallholder who sells out goes back to work.

Turn market days off with `villages.market`, or the traders with `villages.marketTraders`.

The lumberjack now also finds trees under a cliff or an overhang. Before, anything high above a tree hid it.

## Workshop counters: choose it, and watch it made (1.7)

Right-click a villager who makes things and its **workshop counter** opens in place of the game's trades window. You need Wild Minds on your client as well; without it you get the classic window. Sneak and right-click, or press **Classic trades**, for the game's own trades.

- **Choose the kind of thing, then its material.** The left column lists what it makes: a toolsmith's pickaxe, axe, shovel, hoe and shears; a weaponsmith's sword, axe and spear; an armourer's helmet, chestplate, leggings, boots and shield; a baker's bread, cookies, pies and cakes, and so on. For a smith, the row above shows every material: stone, copper, iron, gold, diamond and netherite, or chainmail for armour. Materials beyond its skill are greyed and show the level they take. Stone, copper, iron and chainmail need any level, gold an apprentice, diamond an expert and netherite a master. For netherite you bring the netherite ingot, as at a smithing table.
- **See what it costs and what goes into it.** For the thing you've chosen, the counter shows its price in emeralds (with your discount or surcharge), how long it takes, what it's made from ("3 iron ingots, 2 sticks"), anything you must bring, and how many it has ready on its shelf. Choose how many (up to four) and press **Order**. You pay then and there, and the villager earns a trade's experience, so ordering levels it up just as trading does.
- **Watch it being made, step by step.** The right column shows how the thing is made and where each step is done. An iron pickaxe is *heating the iron* (at a furnace or fire), *drawing out the head* (at an anvil), *quenching* (in water) and *hafting it* (at the bench). An iron sword is heated, has its blade hammered and quenched, its edge ground and its hilt fitted. Each material has its own way: stone is knapped and bound, chainmail drawn into wire, linked and riveted, diamonds cut and set, and netherite also fused in the fire. Copper and gold are heated as themselves. Hover over a step to see where it's done. A step marked `*` needs a station the workshop lacks, so the villager makes do at its workstation. While your order is being made, the current step is lit with a bar showing how far through it is. Each order in the list has its own progress bar, and you can hover over it to see its step. You can see it in the world too (below), and the status tag and `/wildminds village` say the step ("Forging an iron pickaxe for Alex, quenching 3/4 (62%)"). A finished step chimes.
- **It takes time.** A smith's things take longer the more metal they use and the finer the material. An iron sword takes about half a minute, an iron chestplate about a minute, and a netherite chestplate about two (a skilled villager works faster, and `jobs.speed` changes all of it). The world doesn't pause while the counter is open, so the work goes on while you watch.
- **Collect it, or call it off.** When your order is done, press **Collect** and it goes straight into your inventory. While the counter is open it waits for you rather than being thrown to you. The small **x** on one of your orders calls it off, and you get back your emeralds and anything you brought.
- Ordering in chat still works ("can you make me a diamond pickaxe?"), with the same prices, steps and netherite rule.

**Work in steps, at real stations.** Every trade works step by step, each step at its own station near the workstation (within 6 blocks). A smith heats the metal at a furnace, blast furnace, campfire or lava, hammers it on an anvil, quenches it in water or a water cauldron, and grinds it at a grindstone. A baker kneads at a crafting table, then proves, bakes and cools at the oven. A librarian sorts the pages, cuts the boards at a crafting table, binds, and letters the spine at a lectern. A cleric grinds, steeps in a cauldron, simmers over a fire and bottles, and every other trade has its own steps. The villager walks to each station in turn, holding the material or the thing taking shape, with that step's sounds and sparks, smoke or steam. Without the station a step calls for, it makes do at its workstation, a third slower and with rougher results. It says so, and `/wildminds village` lists what each workshop is missing. So put an anvil, a furnace and a water cauldron by your smiths.
- **Quality.** What it makes comes out crude, common, fine, superior or a masterwork, with three higher grades for custom orders, depending on the maker's skill, whether it had the right stations, its mood, any help it got and any mishaps. Better tools, weapons and armour last longer (a masterwork also gets Unbreaking) and carry the maker's mark ("Fine work by Hester, Weaponsmith"). Things that stack come out a few more to the batch. When you collect, you get the best of what is ready.
- **Mishaps.** Now and then a blade warps, bread burns or a seam goes crooked. The villager grumbles and does that step again. This happens less with skill and more when making do.
- **Lend a hand.** Crouch and use (with an empty hand) the block a villager is working at, and you help with the step: you work the bellows, hold the plate steady, stir the quench. The work goes quicker and comes out better, the villager likes you more, and you earn a little experience.
- Turn these off one by one with `jobs.steps`, `jobs.quality`, `jobs.mishaps` and `jobs.helping`.

The miner now brings **copper** too (washed from gravel or dug from open copper ore), for the copper tools and armour. Turn the counter off with `/wildminds set jobs.counter false`; right-clicking then opens the classic trades again.

## Villages that grow (1.6)

**Workshops in the game's own villages.** New villages now have Wild Minds' workshops among their houses: a bakery (with its bread oven), a carpenter's workshop, an apiary with beehives and flowers, a miner's hut with its gravel pile, and a lumber camp with its log stacks. Each comes in all five village styles (oak for plains, spruce for taiga and snowy villages, acacia for savanna, sandstone for desert). A dozen-house village usually has one or two. Each workshop comes with a villager of the village to work in it, a bed, and a chest by the workstation, so whatever you put in the chest gets made into things. They join the streets like the game's own houses, and their stone footings reach down to the ground on slopes. This uses Moog's Structure Lib: its template pool access adds them to the game's villages without overwriting them (other village mods still work), and its pillar processor makes the footings. Only newly generated chunks get them. Turn them off with `/wildminds set villages.workshops false`, or change how often they appear with `villages.workshopWeight` (2 by default; the game's houses weigh 2 or 3 each).

**More supply chains:**
- The **farmer** hands over the wheat and vegetables it actually harvested (keeping six of each for itself) to the baker first, and to anyone else who needs them (the butcher's stews). With nothing harvested, it threshes at its composter.
- The **shepherd** walks out to the sheep around its loom and shears them. The wool goes to whoever makes beds (the shepherd itself and now the carpenter), carpets or paintings. It also goes as yarn to the leatherworker (bundles), the fletcher (bowstrings) and the fisherman (fishing lines). With no sheep about, it cards wool at its loom.

**Mining trips.** The miner goes out to ore lying open near the village (in a cave mouth, a cliff face or a ravine) and digs it out block by block, with the cracking animation and "There's iron here!". It only takes ore set in natural stone that it can stand next to in the open, never anything built, and gives up for good on ore it can't reach. It mines whatever the village is short of and its level allows: iron and coal at first, then gold, then redstone and lapis, and diamonds at expert. With no open ore nearby, it washes gravel at its sluice as before. Turn trips off with `/wildminds set jobs.trips false`.

**Villages that grow.** (Since 2.1 villages build for more reasons and with real materials: see "Natural progress" above.) When a village has a workstation nobody works at (and whose job isn't full), but no jobless villager to take it and no spare bed, the villagers gathered at the bell put it to a vote. One of them asks "Shall we build a house?", each says "Aye!" or "Nay." in a bubble depending on their mood, and the first announces the count. If the vote carries, a builder (the carpenter if there is one, else the mason, else whoever's handiest) goes to a clear, level spot near the bell and builds a cottage there one block at a time, facing the bell, in the village's style. When it's done, a road is laid from its door to the bell: Wild Minds finds the way over the ground (no steps of more than a block, round the village's houses and walls, joining its streets where they go the same way, across water where it must) and lays it three wide with ragged edges, a dirt path (smooth sandstone in the desert) with a plank bridge over water. A road only ever goes over the village's own ground (its land, and not far from its bell): none is laid out in the wild. If no way is found, a plain trodden path is laid straight to the bell instead. Then a newcomer walks in from beyond the house to take up the spare job. A "no" vote waits until the next day. Players within 48 blocks see the vote and the news in chat. The status tag shows "Building a new house (40%)", and `/wildminds village` lists houses going up. Progress is saved with the world. Turn it off with `/wildminds set villages.growth false`, or speed it up with `villages.buildSpeed`.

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

Prices are lower for a friend (15% off) or the Hero of the Village (30% off), and 50% higher for someone it dislikes. Better-trained villagers work faster, and some things need experience: a smith makes stone, copper and iron things (and chainmail) from the start, gold ones as an apprentice, diamond ones as an expert, and netherite ones as a master, from a netherite ingot you bring.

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

**Raon-1 Nano (2.19):** KRAFTON's small open model (Apache 2.0, about 2 GB at 4 bits; English and Korean) plays villagers well and runs on an ordinary PC. Ollama and LM Studio can't run it yet: it needs KRAFTON's own branch of llama.cpp, built from source.
1. Build the server once. You need git and CMake (on Windows, also Visual Studio with C++, and run these in its Developer PowerShell):
   ```
   git clone -b raon-1-nano https://github.com/krafton-ai/llama.cpp
   cd llama.cpp
   cmake -B build
   cmake --build build --config Release -j --target llama-server
   ```
   For an NVIDIA card, add `-DGGML_CUDA=ON` to the first cmake line; for AMD, `-DGGML_VULKAN=ON`. Apple silicon needs nothing extra. If cmake stops because it can't find CURL, add `-DLLAMA_CURL=OFF` and use a downloaded model file (below).
2. Start it (on Windows the program is `build\bin\Release\llama-server.exe`). The first time, it downloads the model itself:
   ```
   ./build/bin/llama-server -hf KRAFTON/Raon-1-nano-gguf:Q4_K_M --host 127.0.0.1 --port 8000 --alias Raon-1-nano --ctx-size 8192 --parallel 1
   ```
   If it can't download, get the `Q4_K_M` file from the Files tab of KRAFTON/Raon-1-nano-gguf on Hugging Face and start it with `-m <that file>` in place of `-hf ...`.
3. In the game, type `/wildminds ai preset raon`. This sets everything at once: the server's address and model, the sampling KRAFTON advises (temperature 0.1, presence penalty 1.5), and thinking off.

Raon-1 Nano thinks before it answers, and KRAFTON made it to work that way. Thinking off makes villagers answer in a second or two, at some cost in cleverness. On a strong graphics card, `/wildminds set ai.thinking on` lets it think first; answers then take several seconds longer, and its thoughts are never said aloud. `ai.thinkingTokens` caps how long it may think, and if it runs out of room while still thinking, the villager answers in its own words. On a Mac, KRAFTON's MLX build also works: `python -m mlx_lm server --model KRAFTON/Raon-1-nano-mlx --trust-remote-code --host 127.0.0.1 --port 8000 --chat-template-args '{"enable_thinking": false}'` (it needs `mlx==0.32.4` and `mlx-lm==0.32.2`), then the preset, then `/wildminds set ai.model KRAFTON/Raon-1-nano-mlx`. `/wildminds ai preset ollama` puts everything back.

`ai.thinking` works for other models that think too, such as Qwen3 or DeepSeek-R1, with Ollama or OpenAI-style servers. Leave it at `default` for a server that knows nothing of thinking.

`/wildminds ai` shows the model's status, `/wildminds ai check` looks for the server again, `/wildminds ai download` downloads the model, and `/wildminds ai preset raon` (or `ollama`) sets everything for that server at once. Set `ai.provider` to `off` to turn AI mode off.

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
| `ai.thinking` | `"default"` | For models that think before they answer: `"off"` (asked not to: quicker), `"on"` (allowed, with room to think), `"default"` (nothing asked) |
| `ai.thinkingTokens` | `1024` | With thinking on: how long its thinking may run (tokens), on top of the answer |
| `ai.presencePenalty` | `0` | How strongly the model avoids using the same words again (0 to 2; 0: not sent). The `raon` preset sets 1.5 |
| `jobs.limit` | `2` | At most this many villagers per job in a village (0: no limit) |
| `jobs.limitRadius` | `64` | How far (blocks) a village reaches, for the limit |
| `jobs.crafting` | `true` | Villagers make things at their workstations |
| `jobs.orders` | `true` | Players can order things in chat |
| `jobs.counter` | `true` | Right-clicking a villager who makes things opens its workshop counter (sneak for the classic trades) |
| `jobs.steps` | `true` | Work goes step by step, each step at its own station near the workstation (or making do, slower) |
| `jobs.quality` | `true` | What they make comes out crude, common, fine, superior or a masterwork, with higher grades for custom orders |
| `jobs.mishaps` | `true` | Now and then something goes wrong and a step is done again |
| `jobs.helping` | `true` | Crouch and use the block a villager is working at to lend a hand |
| `jobs.practice` | `true` | Villagers get better at their trade by working at it (and practise between jobs); a level a day at most |
| `jobs.learning` | `1.0` | How fast they learn by their own work (2: twice as fast) |
| `villagers.families` | `true` | Courtship, weddings at the bell, family names, children who know their parents |
| `villagers.meals` | `true` | Lunch and supper eaten from the cooks' shelves; hungry with none to be had |
| `villagers.requests` | `true` | Villagers ask players for materials nobody brings, and pay for them |
| `jobs.apprentices` | `true` | Children watch workers and learn their trades; novices learn from masters |
| `villages.smithies` | `true` | Workers build the stations their workshops lack (furnace, anvil, water...) |
| `villages.market` | `true` | Market day: stalls about the bell, what is ready a quarter cheaper |
| `villages.marketEvery` | `7` | Market day comes every so many days |
| `villages.marketTraders` | `true` | A wandering trader may come to market to buy |
| `villages.kingdoms` | `true` | Every village is a named settlement of a kingdom (by its land); arriving shows its name |
| `villages.crown` | `true` | Each kingdom's biggest settlement is its capital, with a Sovereign, a Hand and a Commander; heirs succeed |
| `villages.crownMinimum` | `6` | How many grown villagers a settlement needs to be a capital |
| `villages.decrees` | `true` | The Sovereign now and then decrees a feast or a market day |
| `villages.knightStanding` | `20` | The reputation with the Sovereign a player needs to be knighted (a Hero of the Village always may) |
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
| `villages.territories` | `true` | Settlements hold land, more as they grow; crossings are told; its people mind their buildings; plots of it are for sale |
| `villages.borderPosts` | `true` | Where a road leaves a settlement's land, a border post with its kingdom's banner |
| `villages.landSize` | `1.0` | How far settlements' lands reach (2: twice as far) |
| `villages.plotPrice` | `6` | What a plot of a village's land costs, in emeralds |
| `villages.pyramid` | `true` | A settlement rises only on what is beneath it: farms (two for a village, three for a town, four for a city), settlements of its kingdom about a town, towns about a city |
| `villages.maxTowns` | `12` | The most towns a kingdom has |
| `villages.maxCities` | `3` | The most cities a kingdom has |
| `villages.tradeRoutes` | `true` | Roads between each settlement and the nearest greater one of its kingdom, and caravans on them |
| `villages.wilds` | `true` | Landmarks, bandit camps and ruins about settlements |
| `villages.kingdomRegions` | `true` | Kingdoms hold whole countries: a settlement is of the country it stands in, not of its own patch of land |
| `villages.kingdomSize` | `1.0` | How big the kingdoms' countries are (2: twice as wide) |
| `villages.blend` | `true` | What villages build, and the landmarks, camps and ruins, settle into the land: trees felled, footings, sloped ground, the land's plants, snow, weathered ruins |
| `villages.library` | `true` | The structure library: its homes and workshops in new villages; growing villages build its homes, workshops for missing trades, town buildings and a capital's hall |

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

All of these need operator rights except `/wildminds village`, `/wildminds kingdoms`, `/wildminds land` and `/wildminds map`.

- `/wildminds get <setting>`: show one setting, for example `/wildminds get villagers.mode`.
- `/wildminds set <setting> <value>`: change one setting and save it. Examples:
  - `/wildminds set villagers.mode vanilla`
  - `/wildminds set animals.mobs minecraft:cow,minecraft:sheep`
- `/wildminds reload`: read the file again after editing it by hand.
- `/wildminds village` (anyone): the villagers near you, their jobs, work, materials and orders.
- `/wildminds land` (anyone): whose land you're in, its size and how far its edge is, and whose plot it is; in the wild, the nearest settlement.
- `/wildminds map` (anyone): the realm's map, a thousand blocks about you (as the Realm Map item shows it).
- `/wildminds kingdoms` (anyone): every kingdom, its settlements and capital, its Sovereign, Hand, Commander and knights.
- `/wildminds mind`: show the mind of the nearest creature that has one: its personality, what it is doing, how strongly it wants each thing, its needs, how afraid it is and how much of that fear came from its herd, and how it feels about each creature it knows.

Villager changes apply right away to the villagers nearby. The animal list applies to animals as they load.

## Building and testing

The project builds on its own with `./gradlew build`. That also runs the server game tests, which cover:
- herds, stampedes, startling, strays, food holders and tamed animals;
- each villager behaviour, and the settings;
- names, a trade being thanked and remembered, grief, wolves frightening sheep, grazing, drinking, a wolf's fury for her pup, an animal's "!", and memories surviving a reload;
- chat: a villager you look at answers and gives its name, a villager called by name from far away answers, chat aimed at no one gets no answer, rudeness and kindness, following, directions home, and opinions of a neighbour;
- gifts: flowers tossed, caught, held and pocketed; bread dropped, taken and eaten;
- its own words: counting, remembering a name, steady favourites, opinions;
- jobs: four jobless villagers with three bread ovens and a lectern end up as two bakers and a librarian, and the fourth may not take the third oven; a weaponsmith makes an iron sword from the iron and stick in the chest by its grindstone, into the chest; an order in chat is priced, paid (three emeralds), made, called out and handed over, and saved; asked for arrows, a smith names the fletcher; a smith's order waits for iron until the miner washes some and brings it, then is forged; a lumberjack fells a naturally grown tree but not a built log column with placed leaves, plants a sapling, and brings the wood to a carpenter whose order waits on it; requests are read correctly ("16 arrows" is two batches); every level of every new job makes real trades, never an empty one; a farmer's harvest feeds a baker's order; a shepherd shears its sheep and brings the wool to a leatherworker; a miner digs ore out of a rock face (leaving the rock) for a smith's order;
- the workshop counter: every smith makes every kind of thing in every material the game has, each with its price, time, level and steps (finer materials cost more and take longer); at the counter a netherite sword is refused until a netherite ingot is brought, then paid for (ingot and emeralds) and the smith gains experience; called off, everything comes back; an iron sword is ordered and seen made step by step (heating the iron, hammering the blade, quenching it, grinding the edge, fitting the hilt), the smith holding the iron and then the sword, the counter told each step; and it is collected at the counter, not thrown; each material is made its own way (stone knapped, diamonds cut, netherite fused, gold heated as gold);
- the counter's options: leather dyed, wool, a bed and a shield coloured, a name engraved; prices with your materials, a master's care and an enchantment; requests cleaned to what can be done; an order made from the player's own iron (taken, and all given back when called off), enchanted no higher than the villager can (Sharpness II asked as V from a journeyman), made without waiting on anyone, and collected with its enchantment, engraving and maker's mark;
- village life: an armourer with no anvil or water builds both by its blast furnace from its own iron; a child watches a worker and learns its trade, a grown child who watched long enough takes up the trade as a journeyman with a journeyman's trades, and a novice working by a master rises a level; on market day a baker sets up a stall by the bell, sells a quarter cheaper, and a wandering trader buys from it;
- families, meals and requests: two good friends court and marry at the bell (a neighbour comes to the wedding), share a family name, and say to whom when asked; a baby born to two villagers knows them as its parents, takes their name, and its parents run to it when it is hurt and are angry with whoever did it; meals eat into the baker's shelf, a bare shelf leaves a villager hungry until it is fed; a smith short of iron nobody brings asks for exactly what its order needs, takes it when handed it, and pays;
- territories: a hamlet's land reaches 40 blocks but not 75, nor 60 blocks above it; grown into towns, two settlements 150 blocks apart meet, each holding what's nearer its bell; a player crossing over the border into another kingdom, and out into the wild, is told so; where a road leaves a hamlet's land, one border post stands (a banner on a fence post) at its edge, and a second survey sets no more; a player breaking a village's wall is thought the worse of, and on the third time held a vandal, but not on a plot of their own; a player buys a plot in chat (a price named, "deal", the emeralds paid, the plot theirs), but can't buy where the village lives;
- the kingdoms' styles: each has homes, three workshops, town buildings and a capital's, of its own village style only, each doorstep joined to that style's streets, its homes and workshops (and not the others) among that style's village houses; a home has beds for a couple and no workstation, a workshop its trade's workstation and no other; every one of the 57 buildings stands whole when placed, with a door, its beds, and room to stand at the doorstep;
- the structure library, with four test builds (`tools/fixtures.py` writes them as a builder would export them, one in each format the importer reads, and runs them through it; they're only in the tests): it's read, each build made in all five styles (sandstone in the desert) with its doorstep joined to the streets; its homes and workshops are among the game's village houses, its town and capital buildings aren't; a capital builds its Sovereign the hall, then, a town, its tavern, and then wants for nothing more; a village of five with nobody of a trade builds that trade's workshop, with its workstation in it, and a traveller comes for the work;
- natural progress: a novice baker gets better by baking, with no trade at all, rises to apprentice the game's own way (it glows, has an apprentice's trades and remembers it), and doesn't rise again the same day however much more it knows; a toolsmith with its shelf full works a practice piece between jobs and is the better for it, with nothing added to its shelf; newlyweds with no home get one built, by a carpenter who waits for the lumberjack's wood, with the couple lending a hand, and move in, each to a bed of it (a second bed put in for them);
- settlements and the crown: a bell is a named settlement of its land's kingdom (a hamlet, village, town or city by how many live there), another bell of the same town is of it and a far one is not, a player coming in is shown it, and its villagers say where they live; a capital of seven crowns its master smith Sovereign at the bell with a Hand and a Commander, its status tag says so, anyone says who rules, a stranger asking to be knighted is told to serve first while a friend of the crown is knighted and pays less after, and when the Sovereign dies the Hand is crowned and a market day decreed opens the capital's market;
- kingdoms and the land (2.8): a camp set down half way up a hillside, a tree where it goes, has the tree felled whole (crown too), its floor carried down to the ground everywhere, the ground beside it level with its floor and easing away with no step over two, and grass and flowers about it; a place's country is the same every time, the land about it mostly the same country, and a settlement founded there is of it;
- the realm (2.7): a hamlet without farms is held back from being a village, and with two farmers' composters may be one; a town wants three farms and two settlements of its kingdom about it, a city four farms and two towns about it, and not past the kingdom's cities; every kingdom has a homestead (a house of two beds, a watered field of sixteen farmland or more, a composter), a shrine, inn, guildhall, temple and manor, landmarks, a camp with a fire and a chest, a ruin with one spawner and a chest; a hamlet of four with no farms votes for a homestead of its own style first, a family of two to work it (and without the pyramid doesn't); a hamlet's road is planned to the town, none back, laid all the way leg by leg as a dirt path, a caravan sets out with two laden pack donkeys on leads, and the map shows both by rank, the road, the bell in Aldermere's held land on the plains, and comes to the client as sent; a town's camp is set beyond its land and its ruin further out, its people warn of the camp and the ruin, the bandits (four, near a town) gather when a player comes, die, and the camp is cleared, the ruin's spawner broken and it lies quiet, and its people say so;
- villages: a road to a new house goes round a wall through its gap, bridges a stream in planks and is laid as a dirt path; each village style's houses include the five workshops; a workshop placed over a drop stands on its stone footings carried down to the ground; a village with a spare workstation, nobody jobless and no spare bed votes, builds a cottage with its door toward the bell, lays a path to it, and a newcomer comes;
- the local model, against a stand-in server: through Ollama it answers as itself and its follow request is acted on, a missing model is downloaded, an OpenAI-style server is asked the right way with its key, and with no server it answers in its own words. With the `raon` preset, a stand-in for Raon-1 Nano's llama.cpp server is asked as KRAFTON advises (thinking off, temperature 0.1, presence penalty 1.5), and its thinking isn't said. With thinking on, it is given room to think, a thought ending in a lone closing mark isn't said, and a thought cut off by the token limit isn't said either (the villager uses its own words). Ollama, with thinking off, is told not to think.

The client tests (`xvfb-run -a ./gradlew runClientGameTest`): the first puts villagers and animals in front of the player, has them speak, shout, think and show marks, and checks the status tag of a villager being looked at. It then waits for two villagers to fall into conversation, types two messages to a villager in real chat and checks the answers, and saves screenshots of each stage. The second shows the five new jobs at their workstations, then orders an iron sword from a weaponsmith in real chat, watches it being forged, and checks the sword arrives and the emeralds were paid; then it watches a lumberjack fell a tree and carry the wood to a carpenter. The third places real plains villages until one has a workshop among its houses and photographs it, then watches a village vote, build a cottage and lay a road to it, and welcome a newcomer. The fourth right-clicks a journeyman toolsmith and checks its counter opens. It chooses an iron pickaxe (price, time, materials and steps) and a diamond one (greyed, needing an expert), orders two iron pickaxes, and watches the counter light each step as it is worked. The smith has a furnace, an anvil and a water cauldron by its smithing table, and the test photographs it at the anvil, not making do, collects both pickaxes at the counter, and checks that a sneaking right-click opens the classic trades. It also photographs the counter's options (a master's care, an enchantment, an engraving) and the details with them. The fifth sets up a market day around a bell, where a baker and a toolsmith take their stalls and a wandering trader comes to buy. Then a child watches one of them back at work, and an armourer with only a blast furnace builds an anvil and a water cauldron against its wall. The sixth watches two good friends wed at the bell, with hearts, vows and the chat announcement, then a lunch eaten from the baker's shelf. Last, a smith asks the player for iron, and the player hands it over in real chat and is paid. The seventh walks the player into a settlement and photographs its name and kingdom on screen, then waits for its townsfolk to crown their master smith Sovereign at the bell. The player, well thought of, asks "Your Majesty, will you knight me?" in real chat and is knighted, and `/wildminds kingdoms` lists the court. The eighth watches a novice baker rise to apprentice by its own baking and shows the ledger. Then newlyweds with no home get one: the village votes, the carpenter builds it with wood the lumberjack brings and neighbours lend a hand, and the couple move in. Last, the settlement grows into a town (fireworks, cheering, and "A town of the Kingdom of Aldermere" on coming back). The ninth sets two hamlets of two kingdoms a road apart and photographs the border post where the road leaves the first one's land. It then crosses over the border (told "Over the border, into the Kingdom of Thornwald"), goes off into the wild ("Leaving Haybury's land: the wild"), and runs `/wildminds land` back home. The tenth places a street of each style's homes and workshops, its town and capital buildings, and its shaped buildings, as a village would (villagers at their places), and photographs each. The realm's test (2.7) places each kingdom's homestead, its shrine, inn, guildhall, temple and manor, and its landmarks, and photographs them; then, in a world of its own land, founds a town with a bandit camp and a ruin about it, a hamlet a hundred blocks off and the settlements of each kingdom's country, lays the road between the two, photographs the camp with its bandits gathered, the ruin and a caravan on the road, and opens the realm's map, whole and zoomed in. The third test also passes with Just Enough Structures loaded (`-PwithJes`). In two of those runs, though, the test harness deadlocked while closing the world after every check had passed, so the normal run leaves Just Enough Structures out.
