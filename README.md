# EMCLib

Shared code for emiliomanco's mods (EMC's Ragdolls, Lasso, Liquified, ...). Mod id `emclib`, package `com.emilio.emclib`.
Same four builds as the other mods: Fabric 26.3 (root), Forge 26.3 (`forge-26.3/`, compiles the root sources),
Fabric 1.20.1 (`fabric-1.20.1/`) and Forge 1.20.1 (`forge-1.20.1/`, compiles the Fabric 1.20.1 sources).
Only the loader glue differs: `EmcLibMod`, `platform/NetPlatform`, `platform/Loader`, `platform/Tags`, `client/EmcLibClient`,
`platform/RegPlatform`, `client/platform/ClientNetPlatform`, `client/platform/ClientPlatform` (and on Fabric 1.20.1 the
mixins `client/mixin/GuiMixin`, `client/mixin/MouseHandlerMixin`, `mixin/fabric/LivingEntityMixin`, `mixin/fabric/ServerLevelMixin`).

Version: 1.1.0. The number only changes when emiliomanco says so; until then new API is added to the current one.
Mods that use something marked "1.1.0" here must ask for EMCLib 1.1.0 or newer in `fabric.mod.json` / `mods.toml`.
Registrations and settings sources are safe to make from Forge's parallel mod constructors.

EMCLib is installed on its own; mods that use it list it as a required dependency (`depends` in `fabric.mod.json`,
`mandatory=true` in `mods.toml`) and do not bundle it.

## Networking (`net`)

```java
// In the mod's initializer (Forge: its constructor)
Net.channel(MOD_ID)
		.toClient(MyPayloads.Sync.TYPE, MyPayloads.Sync.CODEC)
		.toServer(MyPayloads.Push.TYPE, MyPayloads.Push.CODEC, MyServer::handlePush)
		.register();

Net.send(player, payload);          // only if that player's game has it
Net.tracking(entity);               // players that see the entity
Net.sendTracking(entity, payload);  // those players, plus the entity itself if it is a player
Net.sendTrackingExcept(entity, payload, sender); // the same, leaving out one player

// Client initializer
ClientNet.receive(MyPayloads.Sync.TYPE, MyClient::onSync);
ClientNet.send(payload);
```

On 1.20.1 payloads implement `com.emilio.emclib.net.Payload` (`type()`, `write`) with
`Payload.Type(id, class, reader)`, and `toClient`/`toServer` take only the type.
Forge gets one optional channel per mod named `<modid>:main`, the name the mods already used.

## Loader (`platform`)

```java
Loader.configDir();          // the config folder
Loader.isLoaded("other_mod");
Loader.modName("other_mod"); // its display name, or the id when missing
Tags.isGlass(state);         // glass blocks and panes, with the loader's common tags
```

## Config files (`settings.ConfigFile`)

```java
public static final ConfigFile<MyConfig> CONFIG = ConfigFile.of(MOD_ID, MyConfig.class, MyConfig::new)
		.sanitize(MyConfig::sanitize)  // after every read or receive, before every save
		.worldFile("myConfig.json")    // optional: a dedicated server keeps it in the world folder
		.serverSettings()              // optional: registers ServerSettings + ClientSettings for it
		// optional: per-player fields, never sent to / taken from a server nor kept in the world file
		.clientFields("cameraMode", "particles")
		// optional, server thread: the settings really changed while it runs (an operator's edit, the host's screen
		// in singleplayer/LAN, the world file edited by hand). Not on load, not for client fields only.
		.onChanged((before, after) -> { if (!before.dragons && after.dragons) announce(); });

CONFIG.get();      // the server's copy while on someone else's server, otherwise this game's own
CONFIG.save();
CONFIG.isRemote();
CONFIG.reset();    // the defaults, in the copy in use
CONFIG.serverJson(config); // without the client fields

// Settings screen: remember CONFIG.json() when it opens, then on close
CONFIG.commit(before); // saves locally, or sends the change to the server if this player may
ClientSettings.handle(MOD_ID).canEdit();
```

Kept as `<config>/<modid>.json`, read the first time it is needed. A broken file logs a warning and gives the
defaults. With `worldFile`, a dedicated server switches to `<world>/<name>` while it runs, reads it again when someone
edits it by hand (checked every 40 ticks) and sends the new settings to everyone.

## Server settings (`settings`)

```java
ServerSettings.register(MOD_ID, server -> MyConfig.get().serverJson(), (editor, json) -> MyConfig.applyFromClient(json));
ServerSettings.changed(server, MOD_ID);   // sent once, at the end of this tick, however many times it is called
ServerSettings.broadcast(server, MOD_ID); // sent right now

// Client
ClientSettings.Handle settings = ClientSettings.register(MOD_ID,
		(json, singleplayer) -> { if (!singleplayer) MyConfig.useRemote(json); },
		MyConfig::dropRemote);
settings.canEdit();
settings.push(before, MyConfig.get().serverJson());
```

`ClientSettings.register(MOD_ID, receive, reset, true)` for settings kept in world data (`editsThroughServer`). The
`Source` / `Target` interfaces still work for anything the lambdas do not cover.

Sent on join, again when a player is opped or deopped; only operators or the singleplayer owner may change them.
Settings kept in world data (game rules, saved data) read the server passed to `json`, and their client
target returns true from `editsThroughServer()` so singleplayer edits go through the server too.

## Screens (`client.screen`)

- `NumberBox`: caption plus typed number in one options row, red when the input is bad; a caption too long for it scrolls. Optional `max`, and
  `NumberBox.ofInt(font, width, label, value, min, max, editable, intSetter)` for whole numbers.
- `ServerSettingsRows.add(modId, label, lastScreen -> new MyScreen(lastScreen))`: a row in EMC's Ragdolls' server settings screen.
- `SettingsScreen` (1.1.0): base for a settings screen. Extend it, write `addRows()` and `reopen()`, and use `heading`,
  `toggle`, `cycle`, `number`, `edit`, `row` (caption + any control), `pair` (two controls) and `when(condition, rows)`, which
  darkens rows a setting switches off. Give it the mod's `ConfigFile` and it saves, or sends to the server, on closing;
  return something from `resetter()` to get a "Reset Defaults" button. `SettingsScreen.canEdit(modId)` for server settings.
- `SettingSlider` (1.1.0): a slider with free text on any scale; `SettingSlider.ofInt(width, value, min, max, step, ...)`.
  A stored value off the steps is shown as it is until the player moves the slider.
- 1.20.1 only: `ListScreen` and `RowList`, the scrolling option list.

## Keys and HUD (`client`, `client.hud`)

```java
KeyMapping key = ClientKeys.register(new KeyMapping(...)); // client initializer (Forge: mod constructor)

Hud.add(id, layer);                        // just under the chat
Hud.add(id, Hud.Position.OVERLAY, layer);  // with the vignette and other screen-wide effects
Hud.hideCrosshair(() -> MyCamera.isThirdPersonBody());
```

A layer is `(graphics, delta) -> ...` on 26.3 (`GuiGraphicsExtractor`, `DeltaTracker`) and `(graphics, partialTick) -> ...`
on 1.20.1 (`GuiGraphics`, `float`). Fabric 26.3 uses `HudElementRegistry`, Forge 26.3 `AddGuiOverlayLayersEvent`,
Forge 1.20.1 `RegisterGuiOverlaysEvent` and Fabric 1.20.1 a mixin in `Gui.render`.

## Ragdolls (`ragdoll`)

`Ragdolls.isRagdoll`, `limbs`, `isDowned`, `start`, `stop`, `push`: plain game types, so a mod can use the ragdolls when
they are installed without depending on the ragdoll mod. Without it nothing is a ragdoll. `isRagdoll` and `limbs` also
take any `Entity` (false / null when it is not living). `isDowned` is a default method of `Ragdolls.Bridge`, so bridges
written before it still load and answer false until the ragdoll mod implements it.

Since 1.1.0, `BloodEvents.LAND` `(Level, x, y, z, size, color, pool) -> boolean` is asked on the client before blood stains a
block (true = taken, no stain), and `Ragdolls.bloodSeconds()` says how long stains stay (`Bridge.bloodSeconds()`, 90 by default).

## Simple Soccer (`soccer`, 1.1.0)

`Soccer.present()`, `isSliding(entity)`, `isGoalieJumping(entity)`, `gloves(entity)`: the same idea for Simple Soccer. It may call
`Soccer.provide(...)` while loading; versions that do not are read by the names of `api.SoccerState` and `gloves.GlovesSlot`.

## Liquified (`liquid`)

`Liquids.at(level, box)` tells how the particle liquid of EMC's Liquified runs inside a box, on either side: `Current(flow,
viscosity, density, share)`, or null without liquid or without Liquified. Liquified calls `Liquids.provide(...)` while loading;
`Liquids.present()` is false until then.

## Events (`event`, `client.event`)

`Event<T>`: listeners plus a combiner deciding how answers add up. EMCLib connects these to Fabric API or Forge, so
a mod's initializer can be the same file on every loader. Register from the initializer (Forge: the mod constructor).

```java
// Server (only the logical server fires these)
ServerEvents.STARTING / STARTED / STOPPING / STOPPED   // (MinecraftServer)
ServerEvents.END_TICK                                  // (MinecraftServer), end of every tick
ServerEvents.LEVEL_END_TICK / LEVEL_UNLOAD / LEVEL_SAVE // (ServerLevel)
ServerEvents.ENTITY_LOAD                               // (Entity, ServerLevel)
ServerEvents.REGISTER_COMMANDS                         // (CommandDispatcher<CommandSourceStack>)
PlayerEvents.JOIN / LEAVE                              // (ServerPlayer)
PlayerEvents.CHANGE_LEVEL                              // (ServerPlayer, ServerLevel from, ServerLevel to)
PlayerEvents.START_TRACKING                            // (Entity entity, ServerPlayer player)
LivingEvents.ALLOW_DAMAGE / ALLOW_DEATH                // (LivingEntity, DamageSource) -> boolean, any false cancels
LivingEvents.AFTER_DAMAGE                              // (LivingEntity, DamageSource, float taken), not when blocked;
                                                       // taken = health + absorption really lost, same on every loader
LivingEvents.AFTER_DEATH                               // (LivingEntity, DamageSource)

// Right clicks, both sides like the loaders' own events: the first result that is not PASS cancels vanilla
InteractEvents.USE_BLOCK   // (Player, Level, InteractionHand, BlockHitResult) -> InteractionResult
InteractEvents.USE_ENTITY  // (Player, Level, InteractionHand, Entity) -> InteractionResult
InteractEvents.USE_ITEM    // (Player, Level, InteractionHand) -> InteractionResult

// Client
ClientEvents.END_TICK      // (Minecraft)
ClientEvents.JOIN          // (Minecraft), on the game thread
ClientEvents.DISCONNECT    // (), on the game thread
ClientEvents.ALLOW_SCROLL  // (double dx, double dy) -> boolean, in game with no screen; any false keeps the hotbar slot
ClientEvents.ATTACK        // (Minecraft, LocalPlayer) -> boolean, true = used: no hit, no swing

// Drawing entities (1.1.0)
RenderEvents.HUMANOID_POSE // 26.3: (HumanoidModel, HumanoidRenderState); 1.20.1: (HumanoidModel, LivingEntity, float ageInTicks)
RenderEvents.EXTRACT       // 26.3 only: (Entity, EntityRenderState, float partialTick), the state already complete
RenderEvents.DRAW          // 26.3: (EntityRenderState, PoseStack, SubmitNodeCollector); 1.20.1: (Entity, float partialTick, PoseStack, MultiBufferSource)
RenderEvents.KEEP_VISIBLE  // 26.3: (Entity, Frustum, float partialTick) -> boolean; 1.20.1: (Entity, Frustum) -> boolean; true draws it off screen too
RenderEvents.OFFSET        // 26.3: (EntityRenderState) -> Vec3; 1.20.1: (Entity, float partialTick) -> Vec3; moves the drawing, Vec3.ZERO for none
```

On 26.3 use `EXTRACT` with `ModelData.set(state, KEY, value)` instead of a mixin that adds fields to `EntityRenderState`, and
read it in `HUMANOID_POSE` or while drawing with `ModelData.get(state, KEY)`.

`ClientModels.worn(entity -> stack, EquipmentSlot.CHEST, stack -> modelDef)` draws something worn in a slot of the mod's own on
any humanoid, without a render layer. Its models must be registered with `ClientModels.armor` or `ClientModels.load`.

Example: `ServerEvents.END_TICK.register(server -> MyMod.tick(server));`

`AFTER_DAMAGE` comes from EMCLib's own mixin on every loader (`LivingEntity.hurtServer` on 26.3, `hurt` on 1.20.1),
so a hit counts the same everywhere. Fabric 1.20.1 also fires `LEVEL_SAVE` (`ServerLevel.save`) and `ALLOW_SCROLL`
(`MouseHandler.onScroll`) from EMCLib mixins; Forge 1.20.1 only passes the vertical wheel to `ALLOW_SCROLL` (dx is 0).

The addon hooks of EMC's Ragdolls use the same `Event<T>` and live in the ragdoll mod:
`com.emilio.ragdoll.api.RagdollEvents.PASS_THROUGH` `(RagdollData data, int otherEntityId) -> boolean` (any true),
`com.emilio.ragdoll.client.api.RagdollClientEvents.MAY_GRAB` `(Player player, Entity body) -> boolean` (all true),
`RagdollClientEvents.BEFORE_PHYSICS` `(ClientRagdoll ragdoll)`, plus public `ClientRagdoll.rootBody()` and
`ignoreHulls()`. They are in the ragdoll mod's main and come with its next jar.

## Registering (`registry`, `client.registry`)

```java
// Initializer (Forge: constructor). Fabric registers right away, Forge on RegisterEvent.
// Forge refuses new items / entity types before RegisterEvent: give it a factory and keep the entry.
public static final ItemEntry<MyItem> MY_ITEM = Reg.item(id, () -> new MyItem(props));       // ItemLike once registered
public static final RegEntry<EntityType<MyMob>> MY_MOB = Reg.entity(id, () -> MyMob.TYPE_BUILDER.build(key), MyMob::createAttributes);
public static final RegEntry<MenuType<MyMenu>> MY_MENU = Reg.menu(id, () -> new MenuType<>(MyMenu::new, FeatureFlags.VANILLA_SET));
Reg.entry(BuiltInRegistries.DATA_COMPONENT_TYPE, id, () -> type);     // any registry, from a factory
// Lambdas need no type arguments: items and menus only take factories, and the factory for any registry is
// Reg.entry (not Reg.register), so no call matches two overloads.
MY_ITEM.get();                                                         // after registration (always, once in game)
// A block and its BlockItem in one go (26.3: the setId of both and the item's useBlockDescriptionPrefix are put for you).
public static final BlockEntry<MyBlock> MY_BLOCK = Reg.block(id, MyBlock::new, () -> BlockBehaviour.Properties.of().strength(3f));
Reg.block(id, MyBlock::new, blockProps, () -> new Item.Properties().stacksTo(16)); // with the item's own properties
MY_BLOCK.get();          // the block
MY_BLOCK.item();         // its ItemEntry<BlockItem>; MY_BLOCK itself is the ItemLike, so it goes into creativeAfter
// Game rules. 26.3:
GameRule<Boolean> RULE = Reg.gameRule(Identifier.withDefaultNamespace("my_rule"), GameRuleCategory.UPDATES, false);
GameRule<Integer> COUNT = Reg.gameRule(id, GameRuleCategory.MISC, 8);          // 0 up; or (id, category, 8, min, max)
// 1.20.1:
Reg.gameRule("myRule", GameRules.Category.UPDATES, false);             // also an int version

// Ready-made instances still work where the loader allows them (Fabric, or objects Forge lets you build early):
Reg.entity(id, type);
Reg.entity(id, type, MyMob::createAttributes);   // with default attributes
Reg.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id, value); // any other registry
Reg.entry(BuiltInRegistries.CREATIVE_MODE_TAB, id, () -> Reg.creativeTab().title(...).icon(...).displayItems(...).build()); // own tab (1.1.0)
Reg.creativeAfter(CreativeModeTabs.TOOLS_AND_UTILITIES, Items.LEAD, item);         // after LEAD, in order
Reg.creativeAfter(CreativeModeTabs.TOOLS_AND_UTILITIES, Items.MILK_BUCKET, MyItems::stacks); // stacks asked when the tab is built

// Client initializer
ClientReg.entityRenderer(type, MyRenderer::new);   // also takes the RegEntry / any Supplier
ClientReg.noopRenderer(type);                       // also takes a Supplier
ClientReg.menuScreen(menuType, MyScreen::new);      // also takes a Supplier
```

## The EMC screen (`client.screen`)

EMCLib puts one wide "EMC..." button in Options, right below Telemetry and Credits (like the old EMC's Ragdolls button), when any mod has a row, and it opens a list:

```java
ConfigScreens.register(MOD_ID, parent -> new MyOptionsScreen(parent)); // a row with the mod's name + the mods list
ConfigScreens.modsList(MOD_ID, parent -> new MyScreen(parent));        // only the mods list (no EMC row)
ClientRows.add(MOD_ID, label, parent -> new MyScreen(parent));         // a row with any label
```

`ServerSettingsRows` rows are not listed there: they only appear inside EMC's Ragdolls' server settings, next to its own tabs.
"Mods list" means Forge's Config button and, on Fabric, Mod Menu when it is installed (EMCLib's `modmenu` entrypoint;
mods do not need Mod Menu as a dependency).

## Updating the jars in a mod

While the version number stays the same, a new jar has the same file name as the old one and Gradle keeps the old one cached.
After copying new jars into `libs/`, clear the caches once: delete the mod's `build/` and `.gradle/` folders in every
build (root, `forge-26.3/`, `fabric-1.20.1/`, `forge-1.20.1/`) and run the next build with `--refresh-dependencies`.
If Forge 1.20.1 still sees the old classes, also delete any folder named `emclib*` under `~/.gradle/caches/forge_gradle/`
(ForgeGradle's deobf cache).
