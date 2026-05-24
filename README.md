# BunnyScape v3

A RuneLite plugin that replaces every non-attackable 1x1 NPC with a real 3D bunny model.

## How it actually works

Modeled directly on the Pet-to-NPC Transmog plugin (which is on the Plugin Hub and known to work). For every NPC matching the bunny filter, we:

1. Create a `RuneLiteObject` — a plugin-controlled scene object — via `client.createRuneLiteObject()`.
2. Build a bunny model from cache via `client.loadModelData(modelId)`, merge with `client.mergeModels(...)`, and finalize with `.light()`.
3. Load bunny animations via `client.loadAnimation(animId)`.
4. Each tick, position the RuneLiteObject at the NPC's location, set its orientation to match, and switch between standing and walking animations based on whether the NPC moved.
5. Hide the original NPC's model via `Hooks.RenderableDrawListener.shouldDraw()` returning false for any NPC we've bunny-ified.

This is **real model replacement** using 100% public RuneLite API — no reflection, no API hacks. Every method call is verified against the Pet-to-NPC plugin's working implementation.

## Filter rule

`comp.getSize() == 1 && !comp.getActions().contains("Attack")`

Catches shopkeepers, bankers, quest NPCs, tutors, wandering Lumbridge folk, pets, followers, and Examine-only scenery NPCs. Excludes anything attackable.

## Critical thing to verify on first run

`BunnyData.java` has **placeholder** model IDs and animation IDs. They might be wrong. To find the right ones:

1. Open https://runemonk.com/tools/entityviewer/
2. Search "rabbit" or "Easter bunny" — pick whichever bunny you want
3. Click the **Data** tab on the result
4. Use the IDs under `models:` (NOT the top-level `id:` — that's an NPC ID, useless to us)
5. Note the `standingAnimation` and `walkingAnimation` IDs
6. Edit `BunnyData.java`:
   - Replace `MODEL_IDS` with `List.of(yourModelId1, yourModelId2, ...)` — bunnies are usually 1-3 models
   - Set `STANDING_ANIM` and `WALKING_ANIM`
   - Tweak `RADIUS` if the bunny renders too small/large (60 is typical for small NPCs)

If the model/animation IDs are wrong, NPCs may render as nothing, as the wrong creature, or freeze in a T-pose. That's normal for first run with placeholder IDs.

## Build & Run

JDK 11 (Temurin or similar). Open in IntelliJ, let Gradle sync.

Right-click `BunnyScapeTest` in `src/test/java/com/bunnyscape/` → Run. RuneLite launches with the plugin loaded.

Log in to OSRS, enable BunnyScape from the plugin sidebar.

## Files

- `BunnyScapePlugin.java` — main plugin, manages a Map<NPC, BunnyTransmog> of fake bunny objects
- `BunnyData.java` — model IDs and animation IDs (this is what you edit)
- `BunnyScapeConfig.java` — toggles for transmog/dialogue/overhead/names
- `DialogueTransformer.java` — chat widget + overhead text rewriting
- `BunnyScapeTest.java` — IDE runner

## Performance note

Each tick we iterate every NPC in render distance and sync its transmog object. In a quiet area this is a handful of NPCs; in Lumbridge it might be 20-50. Should be fine on modern hardware. If it lags, add a max-distance filter in `onClientTick` that skips NPCs more than, say, 12 tiles from the player.
