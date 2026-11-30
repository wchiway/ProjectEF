# ProjectEF Neo

**Equivalent Exchange: Reborn for Fabric**

Chinese name: [Fabric]等价交换 Neo

ProjectEF Neo is a Fabric port of the classic **ProjectE** mod, bringing the **Equivalent Exchange** experience to modern Minecraft. The **F** stands for **Fabric**.

> **About this branch:** `main` is the project overview branch. It intentionally contains only this README and the license. Source code, build files, and developer documentation live on the version-specific branches below.

[Download on CurseForge](https://www.curseforge.com/minecraft/mc-mods/projectef) · [GitHub Releases](https://github.com/wchiway/ProjectEF/releases) · [Report an Issue](https://github.com/wchiway/ProjectEF/issues) · [MIT License](LICENSE)

## Source Branches

| Branch | Purpose |
|---|---|
| [`main`](https://github.com/wchiway/ProjectEF/tree/main) | Project overview and license; no source code |
| [`mc1.21.1`](https://github.com/wchiway/ProjectEF/tree/mc1.21.1) | Minecraft 1.21.1 Fabric source and documentation |
| [`mc1.21.10`](https://github.com/wchiway/ProjectEF/tree/mc1.21.10) | Minecraft 1.21.10 source branch |
| [`mc26.1`](https://github.com/wchiway/ProjectEF/tree/mc26.1) | Minecraft 26.1 port in progress |

A source branch is not a release announcement. Check the download page for available builds and select a release that matches your Minecraft version.

## Gameplay Overview

ProjectEF Neo preserves the classic **EMC (Energy-Matter Covalence)** gameplay:

- Convert items into EMC and permanently learn them.
- Recreate learned items through the Transmutation Table or portable Transmutation Tablet.
- Automate EMC production with Energy Collectors, Anti-Matter Relays, and Energy Condensers.
- Progress from the Philosopher's Stone to Dark Matter / Red Matter tools and GEM armor.

The features below describe the established Fabric baseline. Availability and validation status may differ between Minecraft branches, especially the ongoing `mc26.1` port.

### EMC and Transmutation

- Item-to-EMC conversion and permanent item knowledge.
- Transmutation Table and portable Transmutation Tablet.
- Custom EMC values through `custom_emc.json`, commands, or the in-game EMC Manager.
- Open the EMC Manager with **F8** or the pause-menu button. Search by item name or ID, save/remove/reset a base item's EMC, then click **Apply** to recalculate and synchronize changes server-wide.
- EMC editing requires the corresponding ProjectE command permissions; applying requires set, remove, and reset permissions. The interface does not edit tags, component-specific variants, or player EMC balances.

### Automation and Equipment

- Energy Collectors (MK1–MK3), Anti-Matter Relays (MK1–MK3), and Energy Condensers (MK1/MK2).
- Dark Matter Pedestal, Dark Matter Furnace, and Red Matter Furnace.
- Philosopher's Stone block transmutation and world conversion.
- Dark Matter and Red Matter tools with configurable area mining.
- Alchemical Bags, Eternal Density gems, and Swiftwolf's Rending Gale.
- GEM armor abilities, including night vision, step assist, flight, and combat effects.

### Compatibility and Localization

- Simplified Chinese and English localization.
- The original `projecte` mod ID, configuration format, and resource identifiers are retained wherever possible.
- Optional recipe-viewer, information-overlay, accessory, and Avaritia integrations vary by branch and upstream availability.
- NeoForge add-ons are not binary-compatible with the Fabric port and must be ported separately. Cross-version world-data compatibility must be verified rather than assumed.

## Installation

1. Choose a ProjectEF Neo release for your Minecraft version from [CurseForge](https://www.curseforge.com/minecraft/mc-mods/projectef) or [GitHub Releases](https://github.com/wchiway/ProjectEF/releases).
2. Install the matching Fabric Loader and Fabric API, and use the Java version required by that release.
3. Place the ProjectEF Neo JAR in your Minecraft `mods` folder.
4. Add any optional integrations supported by that release.

Forge Config API Port and fabric-permissions-api are bundled in the ProjectEF Neo JAR and do not require separate downloads.

For version-specific requirements, configuration details, and optional integrations, read the README on the corresponding source branch. Do not mix dependencies or mod builds intended for different Minecraft versions.

## Development

Check out a source branch rather than `main` to build or run the mod. Each version branch contains its own build configuration and documentation.

- [Minecraft 1.21.1 README](https://github.com/wchiway/ProjectEF/blob/mc1.21.1/README.md)
- [Minecraft 1.21.10 README](https://github.com/wchiway/ProjectEF/blob/mc1.21.10/README.md)
- [Minecraft 26.1 developer guide](https://github.com/wchiway/ProjectEF/blob/mc26.1/DEV.md)
- [Minecraft 26.1 documentation index](https://github.com/wchiway/ProjectEF/blob/mc26.1/docs/README.md)

The `mc26.1` port remains under runtime validation. EMI and Trinkets are temporarily excluded from compilation and loading on that branch, with their source retained. A successful build does not establish complete client, dedicated-server, or multiplayer compatibility.

## Reporting Issues

Please [open an issue](https://github.com/wchiway/ProjectEF/issues) and include:

- ProjectEF Neo version and source branch, if applicable.
- Minecraft, Fabric Loader, and Fabric API versions.
- Steps to reproduce the problem.
- Relevant game logs.

Attach logs as files or paste links rather than posting complete logs directly in the issue.

## Maintainer and Credits

**Chiway Wang** — Fabric port developer and maintainer.

ProjectEF Neo is based on the original **ProjectE** project. Thanks to the ProjectE developers and contributors, the original EE2 creators, and the Minecraft modding community.

Original contributors include SinKillerJ, pupnewfster, MaPePeR, williewillus, Lilylicious, MozeIntel, and Kolatra.

Additional credits:

- x3n0ph0b3 — EE2 creator and original asset permissions.
- MidnightLightning — EE2 GUI textures.

## License

ProjectEF Neo is released under the **MIT License**. See [LICENSE](LICENSE) for the full terms.
