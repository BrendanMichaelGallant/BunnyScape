package com.bunnyscape;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("bunnyscape")
public interface BunnyScapeConfig extends Config
{
	@ConfigItem(
		keyName = "enabled",
		name = "Enabled",
		description = "Turn every non-attackable 1x1 NPC into a bunny and bunny-ify their dialogue.",
		position = 1
	)
	default boolean enabled() { return true; }
}
