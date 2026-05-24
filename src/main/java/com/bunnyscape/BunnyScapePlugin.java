package com.bunnyscape;

import com.google.inject.Provides;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.Renderable;
import net.runelite.api.RuneLiteObject;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.NpcDespawned;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.Hooks;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@Slf4j
@PluginDescriptor(
	name = "BunnyScape",
	description = "Replaces every non-attackable 1x1 NPC with a randomly-colored bunny.",
	tags = {"bunny", "easter", "cosmetic", "fun", "transmog"}
)
public class BunnyScapePlugin extends Plugin
{
	private static final String CONFIG_GROUP = "bunnyscape";
	private static final String CONFIG_KEY_ENABLED = "enabled";

	@Inject private Client client;
	@Inject private ClientThread clientThread;
	@Inject private Hooks hooks;
	@Inject private EventBus eventBus;
	@Inject private BunnyScapeConfig config;
	@Inject private DialogueTransformer dialogueTransformer;

	private final Hooks.RenderableDrawListener drawListener = this::shouldDraw;

	private final Map<NPC, BunnyTransmog> transmogs = new HashMap<>();

	private Animation cachedStandingAnim = null;
	private Animation cachedWalkingAnim = null;
	private boolean animationsLoaded = false;

	@Provides
	BunnyScapeConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(BunnyScapeConfig.class);
	}

	@Override
	protected void startUp()
	{
		log.info("BunnyScape starting up.");
		hooks.registerRenderableDrawListener(drawListener);
		eventBus.register(dialogueTransformer);
	}

	@Override
	protected void shutDown() throws InterruptedException
	{
		log.info("BunnyScape shutting down.");
		hooks.unregisterRenderableDrawListener(drawListener);
		eventBus.unregister(dialogueTransformer);
		teardownAllTransmogsAndWait();
	}

	/**
	 * Wipe all bunny transmog objects from the scene. Called when the plugin
	 * is fully shutting down, or when the user toggles the "enabled" config
	 * setting to false.
	 */
	private void teardownAllTransmogsAndWait() throws InterruptedException
	{
		final CountDownLatch latch = new CountDownLatch(1);
		clientThread.invokeLater(() -> {
			transmogs.values().forEach(t -> {
				if (t.runeLiteObject != null)
				{
					t.runeLiteObject.setActive(false);
					t.runeLiteObject.setFinished(true);
				}
			});
			transmogs.clear();
			latch.countDown();
		});
		latch.await();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (!CONFIG_GROUP.equals(event.getGroup())) return;
		if (!CONFIG_KEY_ENABLED.equals(event.getKey())) return;

		// User toggled the enabled flag. If they toggled OFF, wipe all bunnies
		// from the scene right now so the originals can render again unobscured.
		// If they toggled ON, the next onClientTick will build new transmogs.
		if (!config.enabled())
		{
			clientThread.invokeLater(() -> {
				transmogs.values().forEach(t -> {
					if (t.runeLiteObject != null)
					{
						t.runeLiteObject.setActive(false);
						t.runeLiteObject.setFinished(true);
					}
				});
				transmogs.clear();
			});
		}
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		if (!config.enabled()) return;
		if (client.getLocalPlayer() == null) return;

		ensureAnimationsLoaded();

		Set<NPC> seenThisTick = new HashSet<>();

		for (NPC npc : client.getNpcs())
		{
			if (npc == null) continue;
			NPCComposition comp = npc.getTransformedComposition();
			if (comp == null) comp = npc.getComposition();
			if (comp == null) continue;
			if (!shouldBunnyify(comp)) continue;

			seenThisTick.add(npc);
			BunnyTransmog t = transmogs.get(npc);
			if (t == null)
			{
				t = createTransmog(npc);
				if (t == null) continue;
				transmogs.put(npc, t);
			}
			syncTransmog(npc, t);
		}

		transmogs.entrySet().removeIf(e -> {
			if (!seenThisTick.contains(e.getKey()))
			{
				BunnyTransmog t = e.getValue();
				if (t.runeLiteObject != null)
				{
					t.runeLiteObject.setActive(false);
					t.runeLiteObject.setFinished(true);
				}
				return true;
			}
			return false;
		});
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		BunnyTransmog t = transmogs.remove(event.getNpc());
		if (t != null && t.runeLiteObject != null)
		{
			t.runeLiteObject.setActive(false);
			t.runeLiteObject.setFinished(true);
		}
	}

	private void ensureAnimationsLoaded()
	{
		if (animationsLoaded) return;
		cachedStandingAnim = client.loadAnimation(BunnyData.STANDING_ANIM);
		cachedWalkingAnim = client.loadAnimation(BunnyData.WALKING_ANIM);
		animationsLoaded = true;
	}

	private Model buildRecoloredBunnyModel()
	{
		ModelData[] datas = BunnyData.MODEL_IDS.stream()
			.map(client::loadModelData)
			.toArray(ModelData[]::new);
		if (Arrays.stream(datas).anyMatch(Objects::isNull))
		{
			log.warn("BunnyScape: one or more bunny model IDs failed to load: {}", BunnyData.MODEL_IDS);
			return null;
		}
		ModelData merged = client.mergeModels(datas);
		if (merged == null) return null;

		short[] replacement = BunnyRecolor.pickRandomVariant();
		merged.cloneColors();
		for (int i = 0; i < BunnyData.RECOLOR_SLOTS.length && i < replacement.length; i++)
		{
			merged.recolor(BunnyData.RECOLOR_SLOTS[i], replacement[i]);
		}

		return merged.light();
	}

	private BunnyTransmog createTransmog(NPC npc)
	{
		Model model = buildRecoloredBunnyModel();
		if (model == null) return null;

		RuneLiteObject obj = client.createRuneLiteObject();
		if (obj == null) return null;
		obj.setModel(model);
		obj.setRadius(BunnyData.RADIUS);
		obj.setShouldLoop(true);
		obj.setAnimation(cachedStandingAnim);
		obj.setActive(true);

		BunnyTransmog t = new BunnyTransmog();
		t.runeLiteObject = obj;
		t.lastX = npc.getLocalLocation().getX();
		t.lastY = npc.getLocalLocation().getY();
		t.wasWalking = false;
		return t;
	}

	private void syncTransmog(NPC npc, BunnyTransmog t)
	{
		LocalPoint loc = npc.getLocalLocation();
		if (loc == null || !loc.isInScene()) return;

		t.runeLiteObject.setLocation(loc, client.getPlane());
		t.runeLiteObject.setOrientation(npc.getCurrentOrientation());

		boolean walkingNow = (loc.getX() != t.lastX) || (loc.getY() != t.lastY);
		t.lastX = loc.getX();
		t.lastY = loc.getY();

		if (walkingNow && !t.wasWalking)
		{
			t.runeLiteObject.setAnimation(cachedWalkingAnim);
		}
		else if (!walkingNow && t.wasWalking)
		{
			t.runeLiteObject.setAnimation(cachedStandingAnim);
		}
		t.wasWalking = walkingNow;
	}

	/**
	 * Hide the original NPC when we have an active bunny for it. The
	 * transmogs map is cleared when the user toggles off, so this returns
	 * true (render normally) whenever the plugin is disabled.
	 */
	private boolean shouldDraw(Renderable renderable, boolean drawingUI)
	{
		if (renderable instanceof NPC)
		{
			NPC npc = (NPC) renderable;
			if (transmogs.containsKey(npc))
			{
				return false;
			}
		}
		return true;
	}

	static boolean shouldBunnyify(NPCComposition comp)
	{
		if (comp.getSize() != 1) return false;
		String[] actions = comp.getActions();
		if (actions == null) return true;
		for (String a : actions)
		{
			if (a != null && "Attack".equalsIgnoreCase(a)) return false;
		}
		return true;
	}

	private static class BunnyTransmog
	{
		RuneLiteObject runeLiteObject;
		int lastX;
		int lastY;
		boolean wasWalking;
	}
}
