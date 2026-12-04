# Rounds

## Round 0: before (2.18.0)
Stills: `studio/stills/before/` (ForgeClientTest: smithy, items, Wild Forge screen). Eyeballed findings, worst first:
1. The four mythic forms are vanilla items renamed: the glaive is an iron sword, the warhammer an iron axe, the staff an iron hoe, the aegis a shield. No silhouette of their own.
2. Billets in a frame: a thin grey bar (iron block texture) whatever the metal; hot is a shroomlight smear; shaped looks the same as cold.
3. The Wild Forge screen: text only, no item imagery; the PATTERN label is overlapped by the ‹ button; the cost line mixes cost and powers.
4. Workstations: read as vanilla; acceptable.
Next: the ruin guardian (the brief's hardest part), then the forms, billets and screen.

## Round 1: the ruin guardian, first cut
Stills: `studio/stills/r01/` (GuardianClientTest: a vanilla iron golem in the same spot as the reference, then the guardian dormant, waking, slamming, falling). Sheets: `studio/compare/r01/`. Critic mode: **subagent** (fresh context, images only, never told who made the work): two art-direction critics, two motion critics, one verifier.

Scores (median of two; AD 0-100: composition, light, colour, materials, near detail, far detail):

| shot | comp | light | colour | materials | near | far |
|---|---|---|---|---|---|---|
| S01 dormant, far | 63.5 | 62.5 | 60 | 62 | 51.5 | **49** |
| S02 just risen | 65 | 64 | 61 | 64.5 | 56.5 | 58 |
| S03 close (slam) | 59.5 | 60.5 | 55.5 | 59 | 56 | 68 |

Motion (0-10): S02 wake 5.75, S03 slam 5.75 (one frame), S04 fall 4.75 (one frame). Weakest: S01 far detail.

Findings, after the verifier:
- KEEP: the body far too dark for the ruin it guards (a near-black lump at range); black debris particles that read as soot; the fall's arms locked straight as pillars (reads as bracing, not collapsing).
- DOWNGRADE: the purple crack line off the chest rune; the head lost between the raised arms at the rear; no face in the fall; the fall's mirror symmetry.
- REJECT: the staging (the presets stay fixed between rounds); no accent while dormant; the rune as a "sticker"; fist size; moss spread; the shadow; the rise "snapping" (measured: 40/45/53/23% of body pixels change per 0.4 s); a static start; clipping; the overhead V as a "cheer"; splayed legs (they were the arms).

What changed for round 2:
- Texture: stone lifted into vanilla stone-brick values (96-162, mortar 80; it was 72-134 with 54 mortar), upper rows of each face lit and lower ones shaded, moss only on what faces up and along top edges, the vanilla mossy-cobble greens. One accent: the eyes. The chest rune is a small stepped diamond, carved, glowing dim (plum and violet, one lilac pixel, no white), set lower; the crack line is gone.
- Model: fists 8 to 7, arms 6 to 5 (both critics raised it; the verifier called it taste, and the fists stay large), a knuckle groove and a band at the wrist.
- Motion: dormant pose asymmetric with the legs folded straight under it. Wake re-keyed: a dip, the head lifts first (by 0.35 s), hips-first push off the fists (0.5-1.1 s), a rear with the torso back 15 degrees and the arms high and wide (asymmetric), still moving two ticks after the torso stops, then a settle that swings past rest and dips at the knees. Slam lengthened to 1.1 s (hit at 0.6 s): fists brought together overhead, right a tick ahead, held, whipped down with the torso forward and a stride, a recoil. Fall re-staged: right knee, then left, knees under the hips; a hang with the arms dangling out; a topple that speeds up, head first, arms trailing then flung out ahead on impact (1.0 s); a rebound; it sinks as it crumbles.
- Particles: stone-brick and mossy chips shed when it wakes; dust of the ground it strikes at the push-off, the slam, the knees and the face-down impact; crumbling stone while it sinks.
- Evidence: the client test now freezes the world and steps it, so the motion comes as frame strips at known ticks (wake every 0.2 s, slam every 0.1 s, fall every 0.15 s), not single stills.

## Round 2: the guardian re-keyed, the forge's sprites, billets and screen
Stills: `studio/stills/r02/` (guardian) and `studio/stills/r02-forge/`. Sheets: `studio/compare/r02/`. Critic mode: **subagent**, eight fresh critics (two per lens: guardian art direction, guardian motion, forge art direction, forge detail), images only, never told who made the work; then a verifier on the findings only one critic raised.

Guardian, art direction (median of two; composition, light, colour, materials, near, far):

| shot | comp | light | colour | materials | near | far |
|---|---|---|---|---|---|---|
| S01 dormant, far | 54 | 64.5 | 61 | 55.5 | 43 | **36.5** |
| S02 just risen | 63.5 | 65.5 | 67 | 65 | 62.5 | 54 |
| S03 close (slam) | 57 | 65.5 | 69 | 71 | 68 | 48.5 |

Guardian motion (0-10): wake 5.75, slam 5.0, fall 5.0 (round 1: 5.75, 5.75, 4.75). The far reads got **worse** than round 1: the lighter texture did not carry, because the forward-leaning kneel turned its chest to the ground and an entity's downward faces are shaded dark.

Forge, art direction (median of two; same six; S08 the sprite sheet: silhouette, metal, style, near, far):

| shot | comp | light | colour | materials | near | far |
|---|---|---|---|---|---|---|
| S05 smithy | 67 | 61 | 65 | 62 | 59 | 60 |
| S06 items in frames | 64 | 58 | 65 | 58 | 61.5 | 58 |
| S07 Wild Forge screen | 71 | 61 | 61 | 59 | 66 | 65 |
| S08 sprites | 65 | 67 | 68 | 67 | 60 | |

Forge detail (median of two): near 68, mid 62, far 62, flat (the screen) 75. Both forge critics on the before/after: better in every shot.

Findings both critics of a lens raised (or critics of two lenses), acted on:
- Guardian: darker than the ruin it guards at range; the HUD, hand and crosshair over the creature in every shot; the slam lands on nothing (no dust, no beat at contact); the eyes never go out as it dies.
- Forge: the glaive reads as a shovel; the warhammer, staff and smith's hammer read as one head on one stick; the hot billet reads as bread or a cracker (a dot grid, no glow); netherite too dark against its haft; the screen's material name under the game's recipe toast; the cost as "24/4"; the aegis a plank door (two critics, two lenses).

Findings only one critic raised went to a fresh verifier (images only, measuring where it could). It kept none:
- DOWNGRADE: the fists side by side at the top of the slam read as ears in the still (the swing reads across the frames; clasped or apart is taste); the view jumps on the slam's impact frame (it is the hurt shake of the player struck, not a cut); the fall's arms vanish in one step over a sprawl that holds; the shaped billet differs from the hot one only subtly at frame size.
- REJECT: S01 reads as a spider or a heap (it reads as a crouched stone figure); a recoloured golem (a different body: stockier, about 1.3:1 against the golem's 1.7:1, short arms, sunken head, glowing eyes and core); a snout (the face is flat: a crack and three dark slots); the rise as a blend of two poses (measured: 9.4% and 10.2% of the body's pixels change in two even steps, the fists planted: a press); a purple crystal lit after death (it is the dropped amethyst or echo shard; the eyes and core do dim); the cold billet as a square tile (that is the flat texture; in the game it is a bar); the screen's style (the bar is met: forms as items, the chosen one large, cost as items with have/need, steps as pictures).

What changed for round 3. The consensus findings, all of them:
- Guardian: stone lifted again (118-192, mortar 98), with brick courses in the mortar; every shot without the HUD, hand or crosshair; the slam lands in a ring of dust of the ground it strikes (the dust pillars of the mace's smash, not white smoke), a burst of ground and stone chips and a heavy thud; at death the eyes flicker for a third of a second, then go dark by 1.1 s.
- Forge: every form redrawn on its silhouette: the glaive a long blade bellied toward its edge on a thin pole, with a back spike; the warhammer's head across its haft, a beak in front and a spike behind; the staff a crescent holding a gem; the smith's hammer a hammer, its head across the handle. Metal shaded flat with one highlight edge and a shadow band (the dot dither is gone). The hot billet a glowing bar with scale flakes, hottest at its heart; netherite lifted into its own warm dark; the screen's material line moved out from under the game's recipe toast; the cost as "need N, have M"; the aegis drawn as a heater shield of its metal (in the inventory, in frames and on the ground; in the hand it is still the game's shield).

Acted on before the verifier reported (single-critic findings): the dormant pose made a vigil (one knee down, the other up, head bowed); a broken column on its back, an outline no golem has; the fists brought together at the top of the slam; the push-up spread over more frames; the fall made 1.8 s with a crumble that ends in a last burst; the shaped billet faceted; the cold billet turned three-quarters in a frame; the Wild Forge screen re-skinned in the game's own container style. The verifier rejected the findings behind four of these (the pose, the golem, the rise, the screen). They stay only if round 3's scores do not drop where they touch; the brief's own lens ("reads as Minecraft") argues for the screen's container style either way.

Also: the head's brow widened over sunken eye sockets, so the eyes glow from under the brow; it breathes while it stands; the client test clears the slam's frozen dust before the fall begins (a test artefact, not the game).

## Round 3: the consensus fixes
Stills: `studio/stills/r03-forge/` (the guardian's raw frames are not committed; `GuardianClientTest` makes them again). Sheets: `studio/compare/r03/`. Critic mode: **subagent**, eight fresh critics, two per lens, images only, never told who made the work (one forge-detail critic stopped at a usage limit and was resumed to finish).

Guardian, art direction (median of two):

| shot | comp | light | colour | materials | near | far |
|---|---|---|---|---|---|---|
| S01 dormant, far | 65 | 87 | 66 | 74 | 78 | **53** |
| S02 rising | 70 | 86 | 71 | 75 | 71 | 72 |
| S03 slam | 64 | 82 | 71 | 71 | 70 | 60 |

Every cell is up on round 2 (S01 far 36.5 to 53, S02 far 54 to 72, light 65 to 86). Guardian motion (0-10): wake **5.0** (5.75), slam 5.25 (5.0), fall **4.25** (5.0): the wake and the fall fell.

Forge, art direction (median of two; S08: silhouette, metal, style, near, far):

| shot | comp | light | colour | materials | near | far |
|---|---|---|---|---|---|---|
| S05 smithy | 68 | 65 | 69 | 71 | 73 | 61 |
| S06 items in frames | 69 | 63 | 67 | 69 | 71.5 | 66 |
| S07 Wild Forge screen | 76 | 76 | 71 | 77 | 79 | 76 |
| S08 sprites | 71 | 77 | 74 | 74 | 67 | |

Forge detail (median of two): near 77, mid 63, far 67, flat 81.5 (round 2: 68, 62, 62, 75). All four forge critics: better than before in every shot. The screen's container style, which the verifier had called taste, gained the most (S07 light 61 to 76, materials 59 to 77).

Weakest, by every forge critic: the billet's heat. The hot billet reads as a gold ingot (it is shaded like a lit object, pale top and darker sides; its faces show only the middle of the heat texture, so no red edge), the shaped blank as a blaze rod or a carrot (it lost the billet's mass), and no frame shows it cooling. By the guardian critics: S01 far (it is the ruin's own stone and fuses with the pillar it kneels by) and the fall (nothing crumbles: the body lies still, then vanishes in one step).

Findings both critics of a lens raised (or critics of two lenses), to act on:
- Forge: the hot billet's glow (P0, all four); the shaped blank (P0, all four); the warhammer reads as an axe (P0/P1, all four); the aegis mostly brown wood with a black ring, edge to edge (all four); the forms a shade darker than the swords they should match, copper brown, diamond green (two); the glaive a quill at 10x (both detail critics); the smith's hammer too like the warhammer (three); the screen's accents (lavender slots, blue and violet stats, gold in four places: three), "x5" as text (three), the empty right third (four), heavy arrows (two); stray white particles, the hand, the action bar line and a block outline in the stills (three).
- Guardian: its own stone, a value step off the ruin (P0, both); the moss lime and sticker-like (both); no accent while it sleeps (both, P0: a dim pulse in the core; rejected in round 1, raised by both this round); a golem's body plan when standing (P0, both: the head on top of the shoulders, no feature of its own in the outline: the column on its back hides against the pillar); the eyes read as an Enderman's (both); the slam's apex reads as ears (P0, both AD critics, and both motion critics: fists a forearm above the head, clasped, the back arched); the core outshines the fists at the apex (both); the wake's reveal pops in one step, no head-first beat, no load before the push, the rear only in the arms (both motion critics); the slam's contact off frame with almost no impact, the windup on two arcs, the recovery too quick (both); the fall without a beat on the knees, a topple with no weight, no crumble, the dropped shard left hanging (both).
- Declined: moving the guardian or the camera (the presets stay fixed); the smithy's set dressing and the other workstations (outside this brief; the bar is "no worse"); fist size (round 1's critics asked for smaller fists, round 3's for bigger: taste).

What changed for round 4. The consensus findings, all of them:
- Forge: the billet rebuilt as a bar with its own faces (each face mapped to its own part of the heat texture, unshaded and lit from within, so the hot bar glows white-gold at its heart through orange to a red rim, with scale flakes) and the shaped billet as a forged blank (a body, a point and a tang, the billet's mass kept); the first blank hung warm, so the frames show it cooling; the warhammer a square block head with langets and a back spike; the smith's hammer a slim hammer with a banded head, unlike the warhammer; the aegis a heater shield of its metal (a rim, a cross band and a boss over wood); the forms in the swords' own seven tones (copper, diamond and netherite as the game's swords have them), drawn to the swords' conventions (one-pixel handles in two woods, dark outline on the lit side); the glaive slimmer, a cleaver's blade on a pole. The screen: one gold, on the selection only; the mythic forms marked by a violet edge under a divider; the cost as the ingot with its count and "have N"; steps with the blow count on the hammer, grey arrows; the right third holds the cost. Stills without HUD, hand, outline or particles.
- Guardian: its own stone, dark and cool (a deepslate family), its edges worn light, cut in larger blocks on the torso, cracked and chipped, so it reads against the ruin's lighter stone bricks by value; the moss olive and sparse, ragged, in its creases; one visor slit under the brow instead of two eyes; the glow split in two layers, the slit and the core, so the core breathes dimly while it sleeps, sits under the eyes while it is awake, and flares as the fists land; the head sunk between the pauldrons; the column on its back taller and leaning out over the shoulder, over the head. The wake 2.5 s: the head lifts on its own and the eyes flicker on at a quarter second, a load onto the fists, an eased push, the chest out at the rear with a hold at the top, then a settle; more stone and moss shed at the push. The slam 1.3 s: a dip and a backswing, both arms up the front on one arc, the fists clasped on the centre line over the head with the shoulders lifted and the back arched, a held contact with a squash, a slower recovery; the impact a bigger ring with a column of dust thrown up into view. The fall 2.2 s: a stagger back, the knees buckling under gravity, a swaying hold on the knees, a teeter and a topple that accelerates into a rebound, then a crumble in turn (head, arms, body, sinking), the chips skittering out low; its loot thrown up out of the rubble when the crumble ends, not left hanging at the death blow. In the test, the client player's knock-up is stopped too, so the slam's view holds still.
- Declined: as in round 3.

## Round 4: the consensus fixes, again
Stills: `studio/stills/r04-forge/`. Sheets: `studio/compare/r04/`. Critic mode: **subagent**, eight fresh critics, two per lens, images only, never told who made the work; briefs as in round 2, with the new timings and the sprite sheet's new columns.

Guardian, art direction (median of two):

| shot | comp | light | colour | materials | near | far |
|---|---|---|---|---|---|---|
| S01 dormant, far | 68.5 | 79 | 68 | **52** | **50** | **40** |
| S02 rising | 69 | 73 | 63 | **56** | 59 | **50** |
| S03 slam | 63 | 64 | 63 | 59 | 64 | 66 |

A regression on round 3 (materials 74 to 52, S02 far 72 to 50). Both critics: the new stone is near-black, the darkest value in the frame, so it reads as dark metal or a robot, not stone cut from the ruin; asleep, the kneel is a dark four-legged lump with an antenna (the taller, leaning column); no accent while it sleeps (the core's pulse is too dim to see from ten blocks); the moss is a sprinkle of dots; the joints on the legs read as stitched crosses; standing, still a golem's body plan with an Enderman's purple slit.

Guardian motion (0-10, median of two): wake **6** (5.0), slam **5.5** (5.25), fall **4.5** (4.25): every shot up. Both: the wake's rear-back is in the arms only (the torso's arch does not read from the front), the arms pass through a level T, the arms drop in one step at the settle, the load barely reads; the slam's lift out to the sides reads as a jumping jack, the fists part on the way down, the contact is still below the frame, a dirt chip flies into the lens; the fall's stagger does not read from the front, the kneel holds too long, the topple snaps, the crumble reads as the body shrinking, the debris goes up like an explosion, and the loot appears on the last frame with no time to land.

Forge, art direction (median of two; S08: silhouette, metal, style, near, far):

| shot | comp | light | colour | materials | near | far |
|---|---|---|---|---|---|---|
| S05 smithy | 65 | 60 | 65 | 70 | 71 | 61 |
| S06 items in frames | 68 | 62 | 66 | 68 | 66 | 67 |
| S07 Wild Forge screen | **81** | 78 | **79** | 77 | 75 | 76 |
| S08 sprites | **64** | 81 | 76 | 74 | 63 | |

Forge detail (median of two): near 80, mid 68, far 58, flat 84.5 (round 3: 77, 63, 67, 81.5). All four forge critics: better than before in every shot. The screen gained again; the sprites' silhouette fell (71 to 64): the warhammer's head is a rounded lump shaded light at its middle, so it reads as a mace, a mallet or an axe; the glaive's blade is short and square-ended, an oar or a spatula.

Findings both critics of a lens raised (or critics of two lenses), to act on:
- Guardian: its stone one step darker than the ruin, not three (P0, both); moss in a few connected patches on what faces up (both); no crossed joints on the limbs, cracks that branch along the seams, light top edges and dark undersides (both); a visible ember pulsing while it sleeps (P0, both); one bright accent while it is awake (both: the visor; the core a dull ember that flares as the fists land); the kneel a statue's, the fists on the raised knee, the spike gone (P0, both); a broken lintel slab across one shoulder for an outline no golem has (both); debris of its own stone and moss, falling close, no dirt specks in the sky (both).
- Motion: the wake's rear in the torso, the arms rising forward, an eased settle, a load that reads (both); the slam's lift in front with the fists together, kept together on the way down, the contact in frame, debris away from the target's eye (both); the fall's stagger that reads, a shorter swaying kneel, a heavier topple with a rebound, a crumble into pieces that fall (not a shrink), low debris, the loot out and settled before the end (both).
- Forge: the warhammer's head a bar across the haft, a flat face one end and a spike the other, planes lit from the top left (P0, all four); the glaive's blade longer and narrower, to a point, a bright cutting edge, a spine and a hook (all four); the cooling blank steel grey with scale and a dull red core, not maroon (P0, all four); the hot billet a deep-red outline and a white-yellow heart (three); the cost as had/needed side by side, the blows as "×5" (all four); netherite a darker body with a light edge (four, mixed).
- Declined: the camera and the staging (the presets stay fixed); the smithy's set (outside this brief); an amber accent (one critic; the other keeps the violet if the outline carries the difference); the material line running out of the screen (one critic, on a name the game does not use: "Abyssal netherite" is narrower than "Ember-forged iron").

What changed for round 5. The consensus findings, all of them:
- Forge: the warhammer redrawn on the grid: a square block of a head with a flat face lit full on the upper left, a beak tapering down the other side, across the haft, a dark collar (the sprites can now set a tone per pixel, so the head's planes are hard, not shaded by distance from its edge); the glaive a single-edged blade curving up to a point, a bright line along its edge, its back dark with a small hook by the socket, a collar; netherite darker with a light lilac edge. The hot billet's rim a deep red, not near-black; the cooling billet and blank grey steel with black scale and a light top edge, the heat left only as a small dull red core. The screen's cost as have/need ("24/5", green or red); the hammer's blows as a caption ("hammer ×5"), not a count on its icon.
- Guardian: its stone lifted to about the ruin's value (a step darker once lit), the mortar and the worn trim with it; moss in a few thick patches on what faces up (head, shoulders, back, lintel), grown over their top edges, dark at the rim; the limbs cut in courses only, the broad faces in blocks that meet as Ts; cracks that start at a seam and fork; the undersides dark. The column gone: a broken lintel fused across its right shoulder, resting on the pauldron, rising behind the head and snapped short past it. The kneel a statue's: right knee down, left raised, the torso upright, both fists stacked on the raised thigh, the head bowed under the lintel. The core an ember breathing while it sleeps (the one light on the statue); awake, a dull ember under the visor, flaring as the fists land. The wake: the head first, a load onto the fists on the knee (the torso forward, the shoulders down, a hold), the push, a rear with the back arched and the knees giving, the arms rising forward and up, the left a beat behind, then a half-second settle past rest and back. The slam: the fists brought together in front of the chest and raised together up the front, kept together down the centre line, the torso folding deep so they land close in front of its feet; the impact's stone and moss thrown back and to the sides, never toward the target. The fall: a jolt back with a twist, a step back and a lurch sideways onto the left foot, a sag to the knees in 0.3 s, a short sway, a topple that accelerates for half a second into a rebound, the arms trailing; then it comes apart, the head rolling off, each arm breaking away, the lintel sliding off its back, chips skittering low; its loot left at 1.8 s, 0.4 s before the end.
- Declined: as in round 4.
