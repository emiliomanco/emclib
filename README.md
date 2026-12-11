# EMCLib

Shared code for emiliomanco's mods (EMC's Ragdolls, Lasso, Liquified, ...). Mod id `emclib`, package `com.emilio.emclib`.
Same four builds as the other mods: Fabric 26.3 (root), Forge 26.3 (`forge-26.3/`, compiles the root sources),
Fabric 1.20.1 (`fabric-1.20.1/`) and Forge 1.20.1 (`forge-1.20.1/`, compiles the Fabric 1.20.1 sources).
Only the loader glue differs: `EmcLibMod`, `platform/NetPlatform`, `client/EmcLibClient`, `client/platform/ClientNetPlatform`.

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

// Client initializer
ClientNet.receive(MyPayloads.Sync.TYPE, MyClient::onSync);
ClientNet.send(payload);
```

On 1.20.1 payloads implement `com.emilio.emclib.net.Payload` (`type()`, `write`) with
`Payload.Type(id, class, reader)`, and `toClient`/`toServer` take only the type.
Forge gets one optional channel per mod named `<modid>:main`, the name the mods already used.

## Server settings (`settings`)

```java
ServerSettings.register(MOD_ID, new ServerSettings.Source() {
	public String json(MinecraftServer server) { return MyConfig.get().serverJson(); }
	public boolean apply(ServerPlayer editor, String json) { return MyConfig.applyFromClient(json); }
});
ServerSettings.broadcast(server, MOD_ID); // after the server changed them itself

// Client
ClientSettings.Handle settings = ClientSettings.register(MOD_ID, new ClientSettings.Target() {
	public void receive(String json, boolean singleplayer) { if (!singleplayer) MyConfig.useRemote(json); }
	public void reset() { MyConfig.dropRemote(); }
});
settings.canEdit();
settings.push(before, MyConfig.get().serverJson());
```

Sent on join, again when a player is opped or deopped; only operators or the singleplayer owner may change them.
Settings kept in world data (game rules, saved data) read the server passed to `json`, and their client
target returns true from `editsThroughServer()` so singleplayer edits go through the server too.

## Screens (`client.screen`)

- `NumberBox`: caption plus typed number in one options row, red when the input is bad.
- `ServerSettingsRows.add(modId, label, lastScreen -> new MyScreen(lastScreen))`: a row in EMC's Ragdolls' server settings screen.
- 1.20.1 only: `ListScreen` and `RowList`, the scrolling option list.

## Ragdolls (`ragdoll`)

`Ragdolls.isRagdoll`, `limbs`, `start`, `stop`, `push`: plain game types, so a mod can use the ragdolls when they are
installed without depending on the ragdoll mod. Without it nothing is a ragdoll.

## Events (`event`)

`Event<T>`: listeners plus a combiner deciding how answers add up. EMC's Ragdolls builds its addon hooks on it
(`RagdollEvents.PASS_THROUGH`, `RagdollClientEvents.MAY_GRAB`, `RagdollClientEvents.BEFORE_PHYSICS`).
