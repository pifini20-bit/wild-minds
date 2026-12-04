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
