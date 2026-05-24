package com.bunnyscape;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class BunnyScapeTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(BunnyScapePlugin.class);
		RuneLite.main(args);
	}
}
