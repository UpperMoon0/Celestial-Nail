# Storm and impact preview

![Ten phases from the offline viewer](celestial-portal-sequence.png)

## Run without Minecraft

From the project root with a JDK configured for Gradle and FFmpeg with libmp3lame on PATH, run the following in PowerShell.

```powershell
.\gradlew.bat :common:classes
javac -cp common/build/classes/java/main -d build/fx-view tools/ExportNailEffects.java
java -cp "build/fx-view;common/build/classes/java/main" ExportNailEffects build/Nail-effects.html
```

Open `build/Nail-effects.html` in a WebGL 2 browser. **Bright flashes** occur at contact. Uncheck Flashes to skip the contact grade. Reduced-motion preferences disable it initially. Press Space to pause, drag to orbit and use the wheel to zoom. Impact pauses at 14.20 s. Burst shows the incandescent front at 14.70 s. Rubble pauses at 15.30 s for inspection from different angles.

The example places a 72-block Nail 96 blocks above a flat surface, triggers launch at 12 seconds and uses power 32. It shares the mesh, material atlas, animation poses, descent calculation, impact clock stages, vapor data and cinematic fragment shader with the mod. The studio camera uses orthographic rays and a flat grid. Select **Play with sound** to restart from the beginning with audio, or pause on a chapter before enabling sound to start there. The exporter writes WAV and MP3 files alongside the HTML and embeds the MP3 in the page. The stereo mix uses the same Ogg assets and one-shot clock as the game with a listener 24 blocks from contact. The fracture lands at 14.20 s, the boom at 14.70 s and the dust front at 14.80 s. At 19.20 s the viewer cuts to a separate hovering Nail. At 20.20 s it demonstrates `/celestialnail remove <id>` with the game’s fracture meshes, motion and crumble sound. Select **Crumble** to inspect the fragments, then **Play** to replay the breakup from the start. Impact alone leaves the Nail embedded. Extended idle creaks, later aftershocks, Minecraft volume settings, camera shake, world particles, destruction and shader packs are outside the demo. To recreate the sheet, install Playwright Core with Chromium and FFmpeg and run `node tools/preview_portal.cjs` after export.

## Visual references

* [Stone and Contracts at 1:04](https://www.youtube.com/watch?v=LpIv4B5oSlc&t=64s) and [activation footage](https://www.youtube.com/watch?v=tRXH_pFzxOA&t=76s) show cool light through fractured stone, suspended fragments and luminous linework. A depth-limited cyan halo gathers around the suspended body and collar, illuminating the space behind the hollow cubes. It recedes as the gold charge builds.
* [Zibai's Lantern Rite sequence at 1:44](https://www.youtube.com/watch?v=ps4-s7a6rus&t=104s) shows the backlit descending point. The later interception shield belongs to the scene and is excluded from the attack.
* [Ronova encounter recording](https://www.youtube.com/shorts/tepi8fpVp6M) and [the second edit from 0:17](https://www.youtube.com/watch?v=h_WoGMwCESU&t=17s) inform the storm, three overlapping loops inside a circular rim, ignition, hot leading point and contact frame. Around 0:20 the second edit briefly outlines the dark Nail between unequal rising white flares before cutting to gold light and airborne debris. The contact shader traces scene edges and sweeps the flares outward from the projected hit. These edited recordings provide visual cues. The relative loop radii are estimated from the bright outlines around 0:17.6. The Minecraft timing and interpretation of a loaded, suspended Nail are original design choices.
* For version 7.3, compare [The World She Loves](https://www.youtube.com/watch?v=v-8PXQzDsRg), [quest footage](https://www.youtube.com/watch?v=ueZxtQE5faY&t=31s), [M.E.T.A. cinematics and fight](https://www.youtube.com/watch?v=Am4xWAWKybo&t=68s) and [weekly gameplay](https://www.youtube.com/watch?v=2fiQ97K7yqA&t=46s). Sky marks, halos, columns and shattering light recur across these scenes. The footage does not establish that every meteor volley or beam is a Nail attack.

## Rendering

The storm and dust use the optical center recovered from the inverse world projection. Walking can translate that center. Sampling the direction independently of the depth buffer keeps nearby blocks from bending the sky. On 1.21.1 the renderer saves the world view and projection passed into the level draw before hand rendering can replace them.

Manual removal splits the Nail into 64 thick sections along angled planes. Each cut preserves the exterior texture and creates paired mineral faces with matching ridges and recesses. The sections tumble on independent axes over 54 ticks alongside 144 smaller stone and crystal chips. The dust rises along the fracture, picks up cyan light from the core, then settles behind the heavier fragments. Dust shares the impact volume budget and follows the client dust setting. Removal adds no server entities or block edits.

Following the general techniques discussed in [Guerrilla's Nubis presentation](https://www.guerrilla-games.com/read/nubis-authoring-real-time-volumetric-cloudscapes-with-the-decima-engine) and [Unreal's cloud documentation](https://dev.epicgames.com/documentation/en-us/unreal-engine/volumetric-cloud-component-in-unreal-engine), the compositor integrates opacity along depth-limited rays. A tileable RG8 field stores cellular distance and smoothed random values. Wind shear, uneven coverage and fine erosion shape the storm. Two samples toward the aperture estimate self-shadow. The pass selects a single strongest storm and a single dust volume to bound GPU work.

The emblem faces each camera while its center stays fixed above the Nail. A depth-tested mesh draws the loops. The storm shader leaves the full projected radius clear and fades vapor in beyond its edge. The emblem holds through charging and contracts in the final six ticks before release.

Launch bends the scene around the projected shaft. Impact emits small sparks, a pressure ring and illuminated dust. Twenty-one staggered fracture sites launch 168 tumbling slabs and smaller chips. Each piece has a fixed spin axis, gravity-driven arc and light from the blast on its inward faces. The studio viewer uses the same baked shapes and samples their transforms from the game code. Rocks use the Nail atlas stone colors. The trajectory assumes a flat impact plane with a circular crater, allowing one low bounce beyond the rim. Actual terrain can occlude fragments. These client visuals add no block edits, server entities, collision or damage. The ground front spreads and drops while the central plume rises and cools. The existing [client settings](REFERENCE.md) control flashes, shake and dust. Disabling dust leaves the overhead storm enabled. The volumetric effects require the OpenGL compositor. Geometry and ordinary particles remain if it fails.
