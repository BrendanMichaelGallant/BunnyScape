package com.bunnyscape;

import java.util.Random;
import net.runelite.api.JagexColor;

/**
 * Per-NPC color variants. Each "variant" is a triple of HSL colors that get
 * substituted into the three recolor slots on the rabbit model
 * (see {@link BunnyData#RECOLOR_SLOTS}).
 *
 * We pick from a small curated palette rather than rolling random HSLs, because
 * random HSLs produce nightmarish neon rabbits ~80% of the time. Real rabbit
 * fur colors live in a narrow band of the HSL cube: low-to-mid saturation,
 * mid-range luminance, hues clustered around brown/grey/cream.
 *
 * Each variant uses three HSL values — typically slight shading variations of
 * one color (body color, slightly darker for shadows/ears, slightly lighter
 * for highlights) so the rabbit looks like a coherent creature rather than a
 * three-color clown.
 */
public final class BunnyRecolor
{
	/**
	 * Pre-packed HSL color triples. Order: [body, ear/shadow, highlight].
	 * Generated via JagexColor.packHSL at class load.
	 */
	private static final short[][] VARIANTS = new short[][] {
		// Classic brown rabbit
		{ pack(6, 5, 50), pack(6, 5, 35), pack(6, 4, 70) },
		// White rabbit
		{ pack(0, 0, 110), pack(0, 0, 90), pack(0, 0, 125) },
		// Grey rabbit
		{ pack(0, 1, 60), pack(0, 1, 40), pack(0, 1, 80) },
		// Ginger rabbit
		{ pack(4, 6, 55), pack(4, 6, 40), pack(4, 5, 75) },
		// Black rabbit
		{ pack(0, 0, 20), pack(0, 0, 10), pack(0, 0, 35) },
		// Cream rabbit
		{ pack(8, 3, 90), pack(8, 4, 70), pack(8, 2, 110) },
		// Chestnut rabbit
		{ pack(3, 6, 35), pack(3, 6, 22), pack(3, 5, 55) },
		// Silver rabbit
		{ pack(40, 1, 75), pack(40, 1, 55), pack(40, 0, 95) },
	};

	private static final Random RNG = new Random();

	/** Picks a random variant. Returns a 3-element short[] replacement palette. */
	public static short[] pickRandomVariant()
	{
		return VARIANTS[RNG.nextInt(VARIANTS.length)];
	}

	private static short pack(int hue, int sat, int lum)
	{
		return JagexColor.packHSL(hue, sat, lum);
	}

	private BunnyRecolor() {}
}
