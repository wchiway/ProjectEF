# Historical Archive: July 2026 Fabric Port Plan

> This file preserves the migration record from before the documentation reorganization. It is for historical reference only and is no longer updated.
> Dependency versions, API mappings, progress, and outstanding tasks may be outdated and must not be used directly as an implementation guide for the current branch.
> For the current branch's published migration and validation status, see the [developer guide](../../../DEV.md#porting-notes). Detailed `FABRIC_PORT_PLAN.md` working notes are kept locally and are no longer tracked.

## Original Record

# ProjectE NeoForge → Fabric 1.21.1 Port Plan

> Status document: records migration decisions, phase progress, and outstanding work. Update the corresponding status markers after completing each phase.
> Goal: fully port ProjectE (currently based on NeoForge 21.1.148 / MC 1.21.1) to Fabric.

## 1. Baseline Assessment (Findings from 2026-07-19)

- Code size: 480 Java files (api 69 / main 373 / datagen 28 / test 10); 221 files directly import `net.neoforged.*`.
- Mappings: official Mojang mappings + Parchment (2024.11.17), also supported by Loom. **Keep all vanilla class references unchanged.**
- Registration: the custom `gameObjs/registration` wrapper layer (24 classes, including PEDeferredRegister/PEDeferredHolder) wraps NeoForge DeferredRegister; call sites in the 15 registry classes do not need major changes.
- Networking: vanilla `CustomPacketPayload` + `StreamCodec`, centrally registered by `network/PacketHandler`; approximately 20 packets.
- Capabilities: 8 item capability interfaces (IItemEmcHolder/IItemCharge/IPedestalItem/IModeChanger/IAlchBagItem/IAlchChestItem/IExtraFunction/IProjectileShooter), player entity capabilities (Knowledge/AlchBag), and block IItemHandler exposure; 54 files use IItemHandler/ItemStackHandler.
- Attachments: 3 player attachments (alchemical_bags / knowledge / gem_armor_state), all using copyOnDeath + Codec serialization.
- Configuration: NeoForge `ModConfigSpec` (three TOML files: client/common/server), with cached configuration values used throughout the mod.
- Resources: 792 generated files under `src/datagen/generated` are tracked (recipes/models/loot tables/tags); 1.21.1 uses shared `c:` tags across both loaders.
- Events: 12 @SubscribeEvent usages, approximately 20 addListener calls in PECore, and 4 API events (NeoForge Event subclasses).
- Integrations: JEI, EMI, Curios, Jade, WTHIT, TOP, and CraftTweaker.

## 2. Confirmed Decisions (Approved by the User)

| Topic | Decision |
|---|---|
| Loader | Fabric only; replace the existing loader in place, without an Architectury dual-loader setup |
| Mappings | Mojmap + Parchment (Loom layered mappings) |
| Configuration system | **Forge Config API Port** (Fuzs); retain the ModConfigSpec API unchanged and embed it via JiJ |
| Recipe viewers | **Support all three: JEI + EMI + REI**. Port the existing JEI/EMI plugins and write a new native REI plugin on the shared abstraction layer |
| Block information | Jade + WTHIT (both have Fabric versions) |
| Accessory slots | Rewrite Curios integration for **Trinkets** |
| Dropped integrations | TOP (no Fabric 1.21.1 version) and CraftTweaker (substantial work; defer for later) |
| datagen/test | Temporarily exclude from compilation and reuse generated resources; port to Fabric Datagen later |

## 3. Technical Mapping

| NeoForge | Fabric replacement |
|---|---|
| `@Mod` + constructor-injected IEventBus | `ModInitializer` / `ClientModInitializer` entrypoints |
| DeferredRegister (inside the wrapper layer) | Direct `Registry.register` calls, preserving the wrapper's external API |
| `NeoForgeRegistries.Keys.ATTACHMENT_TYPES` | Fabric Data Attachment API (`AttachmentRegistry`, persistent + copyOnDeath) |
| NewRegistryEvent custom registry (NSS_SERIALIZER) | `FabricRegistryBuilder` |
| ItemCapability / EntityCapability / block capabilities | Fabric `ItemApiLookup` / `EntityApiLookup` / `BlockApiLookup` (fabric-api-lookup-api-v1) |
| `IItemHandler`/`ItemStackHandler` (neoforge.items) | **Clean-room implementation in the API source set** with interfaces matching the original shape (`moze_intel.projecte.api.item_handlers`); bridge block entities through `WorldlyContainer` for hopper/pipe interoperability (Fabric ItemStorage.SIDED automatically falls back to Container) |
| PayloadRegistrar / PacketDistributor | `PayloadTypeRegistry.playC2S/playS2C` + `ServerPlayNetworking`/`ClientPlayNetworking`; implement `PEPacketContext` to minimize changes to individual packets |
| ModConfigSpec + ModConfigEvent | Forge Config API Port v4 (`NeoForgeConfigRegistry` + `NeoForgeModConfigEvents`), with no changes to configuration classes |
| NeoForge event bus (game events) | Fabric callbacks: ServerLifecycleEvents / ServerTickEvents / CommandRegistrationCallback / ResourceManagerHelper (SERVER_DATA reload) / ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS (datapack sync), etc. |
| Events without Fabric equivalents (ItemAttributeModifierEvent and some player events) | Mixins for ItemStack attribute collection and attack/damage hooks as needed |
| PE API events (NeoForge Event subclasses) | Fabric `Event<T>` (EventFactory.createArrayBacked) |
| `ItemAbilities` / `getToolModifiedState` | Custom ability dispatch + AW access to vanilla mapping tables (AxeItem.STRIPPABLES / ShovelItem.FLATTENABLES / HoeItem.TILLABLES); replace external checks with internal predicates |
| `state.isFlammable` / `onCaughtFire` | `FlammableBlockRegistry` + special handling for TNT |
| FluidStack / IFluidHandler | Fabric Transfer API (FluidVariant / Storage<FluidVariant>); used only by the Evertide/Volcanite Amulets and recipe-viewer displays |
| NeoForge PermissionAPI (PEPermissions) | fabric-permissions-api (me.lucko, JiJ), falling back to OP levels by default |
| NeoForge conditional recipes (PERecipeConditions) | Fabric Resource Conditions (v1); convert `neoforge:conditions` → `fabric:load_conditions` in generated JSON |
| NeoForge data maps (furnace fuel/composting) | Runtime registration (`FuelRegistry` / `CompostingChanceRegistry`) |
| accesstransformer.cfg | `projecte.accesswidener` |
| neoforge.mods.toml | `fabric.mod.json` (entrypoints/depends/AW/mixins/icon) |
| commons-math3 shadow relocation | Loom `include` (JiJ; Fabric's nested-JAR mechanism does not require relocation) |
| NeoForge testframework unit tests | Temporarily disabled |

## 4. Phases (Tasks #1–#7)

1. **Build system** — Loom plugin, mojmap+parchment, fabric.mod.json, AW conversion, dependency coordinates (verify all current versions with context7/tavily), and exclusion of datagen/test from compilation. Acceptance: `gradlew tasks` configures successfully and dependencies resolve.
2. **Core compatibility layer** — Custom item handler API, capabilities → ApiLookup, registration-wrapper internals, attachments, API events, PacketHandler, configuration registration, and PECore → ModInitializer.
3. **Main source-set migration** — Proceed package by package: gameObjs → emc → impl → handlers → utils → world_transmutation → events (including Mixins).
4. **Client** — ClientModInitializer: screens/renderers/model layers/key bindings/item properties/tooltips/player rendering.
5. **Resource fixes** — Convert conditions, move data maps to runtime registration, and clean up NeoForge-only resources.
6. **Integrations** — Port JEI/EMI, write native REI support, adapt Jade/WTHIT, and rewrite Curios→Trinkets; gate all integrations with isModLoaded.
7. **Compilation fixes and validation** — Successful build, JAR structure checks, runServer smoke test, and an archived outstanding-work checklist.

## 5. Risks and Considerations

- **Breaking API changes**: the public PE API changes from NeoForge types to Fabric/custom types. Existing NeoForge add-ons are incompatible; this is unavoidable and must be documented in the README/API documentation.
- **Hopper/pipe interoperability**: block entities must implement `WorldlyContainer` (the Fabric ecosystem relies on Transfer API's automatic fallback). Sided access rules must match the original IItemHandler exposure logic.
- **Fabric Attachment copyOnDeath semantics**: these differ from NeoForge's copyHandler. Check the Fabric API documentation during implementation and copy manually on respawn if necessary.
- **Loss of external ItemAbilities interoperability**: other mods can no longer identify PE tools through NeoForge's ability system. Fabric has no equivalent standard; compensate with `c:` tool tags where possible.
- **Dependency coordinates**: verify all versions in real time with context7/tavily; do not supply version numbers from memory.
- **Local build environment**: GRADLE_USER_HOME is fixed to the repository's `.gradle-home/` by the gradlew scripts; Gradle distributions are downloaded from the Tencent Cloud mirror.
- Windows environment, primarily PowerShell; use `.\gradlew` for Gradle commands.

## 6. Progress Tracking

- [x] Investigation and decisions (this document)
- [x] Phase 1: Build system
- [x] Phase 2: Core compatibility layer
- [x] Phase 3: Main migration
- [x] Phase 4: Client
- [x] Phase 5: Resource fixes
- [x] Phase 6: Integrations (JEI/EMI/REI/WTHIT/Jade adapted; Curios→Trinkets rewritten)
- [ ] Phase 7: Runtime validation (runServer smoke test)

## 7. Outstanding Work (After the Port)

### Known Behavioral Differences/Gaps Introduced During Migration

- ~~**Missing block-entity hopper interoperability**:~~ ✅ Fixed (2026-07-20): the PEWorldlyContainer interface is implemented, and all 7 block entities with INVENTORY_PROVIDER have been adapted.
- ~~**Arcana/Swiftwolf's Rending Gale creative-flight conflict**:~~ ✅ Fixed (2026-07-20): InternalAbilities centrally manages mayfly, preventing Arcana from revoking the ring's flight permission in the same tick.
- ~~**Empty Philosopher's Stone world-transmutation table**:~~ ✅ Fixed (2026-07-20): WorldTransmutationManager is registered as a Fabric SERVER_DATA reload listener.
- ~~**Matter furnaces reject ProjectE fuels**:~~ ✅ Fixed (2026-07-20): the three fuel types and their block forms are registered at runtime with Fabric FuelRegistry. Furnace slots accept only ProjectE fuels or an EMC Holder.
- ~~**Matter-tool 3x mode has no effect**:~~ ✅ Fixed (2026-07-20): removed the requirement for a second hit at the original position after the block was deleted; hit-face inference is retained for area mining.
- **Katar shearing no longer doubles drops**: vanilla Shearable.shear() spawns item entities directly, so there is no drop list to double. A Mixin interception or reimplementation of shearing is needed later.
- **Hoe AOE tilling supports only vanilla conversion tables** (hard-coded [VanillaCopy]); modded tillable blocks do not participate in AOE.
- **Cancellable event hooks removed**: water-projectile stone creation, VoidRing teleportation, and Nova explosions can no longer be intercepted through other mods' event handlers.
- **GemLegs jump detection** now uses a velocity heuristic instead of LivingJumpEvent.
- **canPerformAction/ItemAbility system removed**: external mods can no longer identify PE tools through that system.
- **JEI screen-switch flag (switchingToJEI) temporarily missing**: restore in Phase 6.
- ~~**REI not adapted**~~: ✅ Adapted (2026-07-22): a native `REIClientPlugin` was written under `integration/recipe_viewer/rei` on the shared abstraction layer, with two categories (Collector + world transmutation), displays, and workstations; fabric.mod.json includes a `rei_client` entrypoint. **Remaining gap**: item subtype comparison, which treats modes/stored EMC as separate entries and already exists for EMI/JEI, has not been ported. REI's `ItemComparatorRegistry` uses a different API and can be supported later.
- ~~**Curios not adapted**~~: ✅ Rewritten for Trinkets (2026-07-22): three `IntegrationHelper` methods delegate to `integration/trinkets` behind `isModLoaded` checks. Thirteen accessories are registered through `registerCuriosCapability`→`TrinketsApi.registerTrinket`. `getCuriosInventory` returns an `IItemHandler` over the equipped inventory (a live reference supporting in-place changes), and `IExposesCurioAttributes` (Arcana) modifiers are exposed through `Trinket.getModifiers`. The datapack includes `data/trinkets/entities/projecte.json`, granting players hand/ring + chest/necklace slots, plus two slot item tags. **Remaining gaps**: active tick effects for equipped rings are still gated by each item's `inventoryTick` `hotBarOrOffHand` check, preserving the existing item design, so equipped items do not trigger them. Player-model rendering for equipped accessories (`TrinketRenderer`) is not implemented; this is cosmetic only.

### Pre-Existing Outstanding Work

- Port the datagen source set to the Fabric Data Generation API.
- Remove the test source set's dependency on NeoForge testframework.
- Evaluate CraftTweaker Fabric integration.
- Update the README with Fabric-version information and an API-change announcement.
