package com.bunnyscape;

import java.util.List;

/**
 * Bunny model and animation IDs, plus the source color slots that BunnyRecolor
 * will randomize per NPC.
 *
 * Source: OSRS Rabbit NPC (NPC ID 1852), via runemonk.com entity viewer.
 * The "find" colors are the HSL values baked into the model's faces; when we
 * call ModelData.recolor(find, replace), every face painted with `find` gets
 * repainted with our `replace` value.
 */
public final class BunnyData
{
	/** Model IDs that compose the bunny. */
	public static final List<Integer> MODEL_IDS = List.of(23901);

	/** Animation played when standing still. */
	public static final int STANDING_ANIM = 6089;

	/** Animation played when moving. */
	public static final int WALKING_ANIM = 6088;

	/** Render radius. */
	public static final int RADIUS = 60;

	/**
	 * The base rabbit model paints its body, ears, and tail using these three
	 * HSL color slots (from the NPC composition's recolorToFind array).
	 * We override these slots per NPC for color variety.
	 */
	public static final short[] RECOLOR_SLOTS = { 5413, 5417, 5421 };

	private BunnyData() {}
}
