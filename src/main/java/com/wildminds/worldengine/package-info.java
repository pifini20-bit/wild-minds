/**
 * The World Engine: a modified copy of the Live Engine ({@code com.wildminds.liveengine}) for the world itself, in
 * charge of the events that happen in it. Where the Live Engine gives a creature a mind, this gives one to a world:
 * <ul>
 * <li>its temper (Temper, Trait) is drawn from the world's seed, so it is the same world every time it loads: how fierce
 * it is, how kind to those having a hard time, how restless, how full of wonders, how much it lets the realm run its own
 * life, how capricious;</li>
 * <li>it knows the players in it (Knowledge, Representation) as a creature knows those about it: where they are, how
 * they have been faring, how long since anything happened about them, and the places near them its events may be about
 * (a settlement, a bandit camp, a road);</li>
 * <li>its needs are pressures that build and are spent (Reservoirs): tension builds through quiet and is spent by
 * danger, the sky's pressure through fair weather and is spent by a storm, wonder by a wonder, bounty by hardship and is
 * spent by a boon, trade along the roads by a caravan, stillness by nothing happening at all;</li>
 * <li>its drives are the events (Drives); each bids, the arbiter (Arbiter) gives the world to the strongest, and the
 * event (Behavior) runs.</li>
 * </ul>
 * What it changes from the Live Engine: it thinks once a second, not five times; an event, once begun, runs its course
 * (a creature changes its mind mid-stride, a world does not), then rests a while; an event that cannot happen here and
 * now lets go at once; the store an event spends is spent as it begins, not as it goes; and its caprice jitters its
 * bids. It uses the Live Engine's BidShape, Seeds and Election as they are.
 *
 * <p>What each event does in the game is Wild Minds' ({@code com.wildminds.world}), as the animals' behaviours are.
 */
package com.wildminds.worldengine;
