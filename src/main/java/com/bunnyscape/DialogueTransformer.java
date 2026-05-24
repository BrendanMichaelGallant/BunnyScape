package com.bunnyscape;

import java.util.Random;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.events.OverheadTextChanged;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.widgets.Widget;
import net.runelite.client.eventbus.Subscribe;

/**
 * Bunny-ifies NPC speech: dialogue widget text, name, and overhead floating chat.
 */
@Singleton
public class DialogueTransformer
{
	private static final int DIALOG_NPC_GROUP_ID = 231;
	private static final int DIALOG_NPC_HEAD_CHILD = 1;
	private static final int DIALOG_NPC_NAME_CHILD = 2;
	private static final int DIALOG_NPC_TEXT_CHILD = 4;
	private static final int NPC_DIALOGUE_SCRIPT_ID = 2379;

	private static final String[] BUNNY_LINES = {
		"Squeak!",
		"*twitches nose*",
		"Hop hop.",
		"Squeak squeak squeak!",
		"*nibbles a carrot*",
		"Sniff... sniff...",
		"*ear flop*",
		"Hop?",
		"Squeak!!",
		"*long, contemplative blink*",
		"Boing.",
		"*thumps foot*",
	};

	private static final String[] BUNNY_NAMES = {
		"Bunny", "Hare", "Cottontail", "Floppy", "Thumper",
		"Carrot-Muncher", "Hop-Hop", "Whiskers",
	};

	private final Random rng = new Random();

	@Inject private Client client;
	@Inject private BunnyScapeConfig config;

	@Subscribe
	public void onScriptPostFired(ScriptPostFired event)
	{
		if (!config.enabled()) return;
		if (event.getScriptId() != NPC_DIALOGUE_SCRIPT_ID) return;
		rewriteNpcDialogue();
	}

	@Subscribe
	public void onOverheadTextChanged(OverheadTextChanged event)
	{
		if (!config.enabled()) return;
		Actor actor = event.getActor();
		if (!(actor instanceof NPC)) return;
		NPC npc = (NPC) actor;
		NPCComposition comp = npc.getTransformedComposition();
		if (comp == null) comp = npc.getComposition();
		if (comp == null) return;
		if (!BunnyScapePlugin.shouldBunnyify(comp)) return;
		actor.setOverheadText(randomLine());
	}

	private void rewriteNpcDialogue()
	{
		Widget text = client.getWidget(DIALOG_NPC_GROUP_ID, DIALOG_NPC_TEXT_CHILD);
		Widget head = client.getWidget(DIALOG_NPC_GROUP_ID, DIALOG_NPC_HEAD_CHILD);
		Widget name = client.getWidget(DIALOG_NPC_GROUP_ID, DIALOG_NPC_NAME_CHILD);

		if (text == null) return;

		int npcId = head != null ? head.getModelId() : -1;
		if (npcId >= 0 && !isBunnyNpc(npcId)) return;

		text.setText(randomLine());
		if (name != null)
		{
			name.setText(randomName());
		}
	}

	private boolean isBunnyNpc(int npcId)
	{
		NPCComposition comp = client.getNpcDefinition(npcId);
		return comp != null && BunnyScapePlugin.shouldBunnyify(comp);
	}

	private String randomLine() { return BUNNY_LINES[rng.nextInt(BUNNY_LINES.length)]; }
	private String randomName() { return BUNNY_NAMES[rng.nextInt(BUNNY_NAMES.length)]; }
}
