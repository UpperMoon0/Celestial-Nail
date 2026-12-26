# Celestial Nail

**Your world is corrupted, Heavenly One. Summon a colossal celestial Nail above a mortal settlement, send it crashing down, and replace its transgressions with a massive crater.** Through administrator commands, decree where the Nail appears, how large it stands, and how much terrain your judgment erases.

Your subjects have unearthed forbidden knowledge. They call it “the duper.”

Their corruption spreads across your world. They call it “a starter base.”

**You have heard their explanations. Send down the Nail.**

![A glowing Celestial Nail above the forest at dusk](https://raw.githubusercontent.com/UpperMoon0/Celestial-Nail/main/docs/gallery/hover.png)

## Restore order from above

Open a luminous sky rift and summon a towering Nail of stone and crystal. Leave it floating above the offending settlement while its inhabitants reconsider their relationship with the heavens.

Then launch it.

The Nail descends, unleashes an expanding destruction wave, and remains embedded in the crater as a lasting monument to your moderation policy.

- **A divine presence:** 72 blocks tall at default scale, with a gold emblem, gathering storm clouds and a blue crystal glow.
- **Judgment of your choosing:** adjust the Nail’s size independently of its crater radius.
- **An appropriately dramatic arrival:** a 750 ms cinematic impact sequence for nearby players, a white burst against black, rolling dust, flying rubble and a delayed boom.
- **Consequences that persist:** Nails and their impact progress save with the world. An embedded Nail retains a faint crystal resonance and quiet celestial atmosphere nearby.
- **Mercy, technically:** cancel an active strike with a harmless shower of tumbling stone, crystal chips and dust. Previously destroyed terrain remains destroyed. You are a god, not a backup service.

## In game

Captured in Minecraft 1.21.1 with Fabric, Iris and Complementary Reimagined r5.9.3. The clips are silent and shortened. Shaders are optional.

### Summon

A golden emblem opens in the storm. The crystal tip emerges first, then the Nail settles into a blue glow.

![Summoning a Celestial Nail above a forest](https://raw.githubusercontent.com/UpperMoon0/Celestial-Nail/main/docs/gallery/summon.gif)

### Launch and impact

The Nail plunges through the canopy and throws stone above the crater. This clip uses **Reduced** mode. Full mode includes bright flashes.

![The Nail drops into the forest and sends rubble and dust outward](https://raw.githubusercontent.com/UpperMoon0/Celestial-Nail/main/docs/gallery/impact.gif)

### Removal

Removing a Nail breaks it into tumbling stone and crystal. The debris is harmless. Terrain already cleared by the strike stays cleared.

![The Nail breaking apart in a cloud of dust](https://raw.githubusercontent.com/UpperMoon0/Celestial-Nail/main/docs/gallery/crumble.png)

Players can choose Full, Reduced or Off impact presentation and adjust impact and camera-shake intensity, reduce or disable the dust curtain, and turn off the lingering atmosphere in `config/celestial-nail-cinematics.properties`. The impact frame also follows Minecraft's Distortion Effects setting. Restart the client after changing the file.

## Issue your decree

With cheats enabled or game-master/operator permission:

```text
/celestialnail summon judgment ~ ~80 ~ 32 1
```

Wait for the Nail to finish emerging. Give your subjects a moment to appreciate the architecture.

```text
/celestialnail launch judgment
```

The final two summon arguments are **crater radius** and **visual scale**:

- **Power:** 4–128, default 32.
- **Scale:** 0.1–4, default 1.
- Larger appearance does not increase crater radius. Even divine administration has separate controls.

Manage your instruments:

```text
/celestialnail list
/celestialnail remove judgment
```

Use a unique ID for each Nail. Your bureaucracy should be more organized than theirs.

## Before you purify the server

**This is an administrator-controlled world-edit tool.** Impacts intentionally bypass `mobGriefing` and protection that only intercepts ordinary explosions or manual block breaking, including those FTB Chunks claim filters.

Cleared blocks and vanilla container contents **do not drop items**. Living entities can take damage. Removing a Nail stops further damage and clearing, but does not restore what has already been destroyed. Outside fluids may flow back into the crater.

Back up worlds you want to keep. If you share your realm, give your subjects an apocalypse they signed up for.

Terrain work is spread across server ticks through **Perfomant Boom**. Large strikes still take substantial work. Heavenly authority does not upgrade your CPU.

## Installation

Install **Celestial Nail** and **Perfomant Boom 1.1.3 or newer (no upper-version cap; verify newer API compatibility before deployment)** for the same Minecraft version and loader on both the server and every connecting client. For a local world, install both in your client instance.

| Minecraft | Loader | Other required mods | Java |
| --- | --- | --- | --- |
| 1.20.1 | Fabric | Fabric API, Architectury API 9.2.14+ | 17 |
| 1.20.1 | Forge | Architectury API 9.2.14+ | 17 |
| 1.21.1 | Fabric | Fabric API, Architectury API 13.0.8+ | 21 |
| 1.21.1 | NeoForge | None beyond Perfomant Boom | 21 |
| 26.1.2 | NeoForge | None beyond Perfomant Boom | 25 |

Fabric requires Loader **0.18.4+**. Choose the file for your exact game version and loader.

## Inspiration

A fan-made Minecraft interpretation of Genshin Impact’s Celestial Nails. The divine decrees above are roleplay; “purification” here means destructive terrain editing, not an implemented corruption or forbidden-knowledge system.

[Source and documentation](https://github.com/UpperMoon0/Celestial-Nail) · [Report a problem](https://github.com/UpperMoon0/Celestial-Nail/issues)

Created by **NsTut**. Licensed under the **MIT License**.

### Rendering compatibility

From 0.1.4, Nails are automatically exempt from Sodium Extras distance culling on Fabric/Forge 1.20.1 and Fabric/NeoForge 1.21.1. Sodium Extras remains optional, user configurations are preserved, and Nail's own distance and frustum checks still apply. No matching Extras 26.1.2 release was listed on 2026-10-02. See the [tested combinations and troubleshooting](https://github.com/UpperMoon0/Celestial-Nail/blob/main/docs/COMPATIBILITY.md#sodium-extras-distance-culling).

The Nail uses vanilla entity rendering with full-bright light coordinates and directional shading. The storm, heat distortion and volumetric dust require the OpenGL compositor. Crystals remain luminous; portal and impact effects use vanilla emissive rendering. Shader packs control bloom and fog. This replaces the custom core shader that could disappear under shader replacement. The mod does not add dynamic block lighting.
