package com.emilio.emclib.settings;

import com.emilio.emclib.EmcLib;
import com.emilio.emclib.platform.Loader;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A mod's settings object kept as JSON in {@code <config>/<modid>.json}. Optionally the settings belong to the server:
 * a dedicated server keeps them in a file inside the world (picked up again when someone edits it by hand), players
 * get them through {@link ServerSettings}, and a client on someone else's server uses the copy that server sent.
 *
 * <pre>{@code
 * public static final ConfigFile<MyConfig> CONFIG = ConfigFile.of(MOD_ID, MyConfig.class, MyConfig::new)
 *         .sanitize(MyConfig::sanitize)
 *         .worldFile("myConfig.json")
 *         .serverSettings();
 * CONFIG.get().someValue;
 * }</pre>
 */
public final class ConfigFile<T> {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final List<ConfigFile<?>> WORLD_FILES = new CopyOnWriteArrayList<>();
	private static final List<ConfigFile<?>> SYNCED = new CopyOnWriteArrayList<>();
	private static @Nullable ClientSide clientSide;

	private final String modId;
	private final Class<T> type;
	private final Supplier<T> defaults;
	private Consumer<T> sanitizer = config -> {
	};
	private @Nullable String worldFileName;
	/** Fields that are this player's own choice: never sent to or taken from a server. */
	private Set<String> clientFields = Set.of();
	private boolean synced;
	private final List<BiConsumer<T, T>> changeListeners = new CopyOnWriteArrayList<>();
	/** The server's settings as last applied ({@link #serverJson}), to tell real changes and give the old copy. */
	private volatile @Nullable String appliedJson;

	private @Nullable T local;
	private volatile @Nullable T remote;
	private @Nullable Path worldFile;
	private long worldFileStamp;

	private ConfigFile(String modId, Class<T> type, Supplier<T> defaults) {
		this.modId = modId;
		this.type = type;
		this.defaults = defaults;
	}

	/** Read lazily, the first time the settings are needed. */
	public static <T> ConfigFile<T> of(String modId, Class<T> type, Supplier<T> defaults) {
		return new ConfigFile<>(modId, type, defaults);
	}

	/** Fixes impossible values in place. Runs after every read or receive and before every save. */
	public ConfigFile<T> sanitize(Consumer<T> sanitizer) {
		this.sanitizer = sanitizer;
		return this;
	}

	/**
	 * Fields that belong to each player, not to the server (camera, particles...). They are left out of what the server
	 * sends, of the world file and of operators' edits; on someone else's server the player keeps their own values, and
	 * changing them there saves them locally.
	 */
	public ConfigFile<T> clientFields(String... names) {
		this.clientFields = Set.of(names);
		return this;
	}

	/**
	 * Server: called on the server thread with the old and the new settings after they really changed while it runs:
	 * an operator's edit, the host's own settings screen in singleplayer/LAN, or the world file edited by hand. Not
	 * called for loading at start, nor when only client fields changed.
	 */
	public ConfigFile<T> onChanged(BiConsumer<T, T> listener) {
		this.changeListeners.add(listener);
		return this;
	}

	/** On a dedicated server, keep the settings in this file inside the world folder instead, while it runs. */
	public ConfigFile<T> worldFile(String fileName) {
		this.worldFileName = fileName;
		WORLD_FILES.add(this);
		return this;
	}

	/**
	 * Registers the settings with {@link ServerSettings} under the mod id, and on the client takes the copy the server
	 * sends. Changes an operator sends are saved, and a reloaded world file is sent to everyone.
	 */
	public ConfigFile<T> serverSettings() {
		if (this.synced) {
			return this;
		}
		this.synced = true;
		ServerSettings.register(this.modId, server -> this.serverJson(this.local()), (editor, json) -> this.applyFromClient(json));
		synchronized (SYNCED) {
			SYNCED.add(this);
			if (clientSide != null) {
				clientSide.register(this);
			}
		}
		return this;
	}

	public String modId() {
		return this.modId;
	}

	/** The settings in use: the server's copy while on someone else's server, otherwise this game's own. */
	public T get() {
		T remote = this.remote;
		return remote != null ? remote : this.local();
	}

	/** This game's own settings, never the server's copy. */
	public T local() {
		if (this.local == null) {
			this.load();
		}
		return this.local;
	}

	/** Puts back the defaults, in the copy in use. Call {@link #save} or {@code commit} after. */
	public T reset() {
		T fresh = this.defaults.get();
		if (this.remote != null) {
			this.remote = fresh;
		} else {
			this.local = fresh;
		}
		return fresh;
	}

	/** Using the copy that someone else's server sent. */
	public boolean isRemote() {
		return this.remote != null;
	}

	public void useRemote(String json) {
		T parsed = this.parse(this.withClientFields(json, this.local()));
		if (parsed != null) {
			this.remote = parsed;
		}
	}

	public void dropRemote() {
		this.remote = null;
	}

	public String json() {
		return this.json(this.get());
	}

	public String json(T config) {
		return GSON.toJson(config);
	}

	/** The settings without the client fields: what a server sends and keeps in its world file. */
	public String serverJson(T config) {
		if (this.clientFields.isEmpty()) {
			return this.json(config);
		}
		JsonObject tree = GSON.toJsonTree(config).getAsJsonObject();
		this.clientFields.forEach(tree::remove);
		return GSON.toJson(tree);
	}

	/** The JSON with the client fields taken from {@code source}. */
	private String withClientFields(String json, T source) {
		if (this.clientFields.isEmpty()) {
			return json;
		}
		try {
			JsonObject tree = JsonParser.parseString(json).getAsJsonObject();
			JsonObject own = GSON.toJsonTree(source).getAsJsonObject();
			for (String field : this.clientFields) {
				JsonElement value = own.get(field);
				if (value != null) {
					tree.add(field, value);
				}
			}
			return GSON.toJson(tree);
		} catch (Exception e) {
			return json;
		}
	}

	/** The settings in the text, fixed up, or null when it is not valid JSON for them. */
	public @Nullable T parse(String json) {
		try {
			T parsed = GSON.fromJson(json, this.type);
			if (parsed != null) {
				this.sanitizer.accept(parsed);
			}
			return parsed;
		} catch (Exception e) {
			return null;
		}
	}

	/** Server: settings an operator sent. False when they are not valid. */
	public boolean applyFromClient(String json) {
		T parsed = this.parse(this.withClientFields(json, this.local()));
		if (parsed == null) {
			return false;
		}
		this.local = parsed;
		this.save();
		this.changed(parsed);
		return true;
	}

	/** Reads the file again; a missing or broken file gives the defaults, written back. */
	public void load() {
		Path path = this.path();
		this.local = this.read(path);
		this.appliedJson = this.serverJson(this.local);
		this.save();
	}

	/** Writes this game's own settings (never the server's copy) to the file in use. */
	public void save() {
		T config = this.local();
		this.sanitizer.accept(config);
		Path path = this.path();
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, this.worldFile != null ? this.serverJson(config) : this.json(config));
		} catch (IOException e) {
			EmcLib.LOGGER.warn("Failed to write {}", path, e);
		}
		if (this.worldFile != null) {
			this.stamp();
		}
	}

	/**
	 * Client: a settings screen closed. Saves this game's own settings, or sends the server's copy back if it changed
	 * and this player may change it. {@code before} is {@link #json()} from when the screen opened.
	 */
	public void commit(String before) {
		this.sanitizer.accept(this.get());
		T remote = this.remote;
		if (remote != null && !this.clientFields.isEmpty()) {
			// Client fields changed on someone else's server are this player's own: keep them locally.
			T merged = this.parse(this.withClientFields(this.json(this.local()), remote));
			if (merged != null) {
				this.local = merged;
				this.save();
			}
		}
		if (clientSide != null && this.synced) {
			clientSide.commit(this, before);
		} else {
			this.save();
		}
	}

	/** Fires the change listeners when the server's part of the settings differs from what was last applied. */
	private void changed(T after) {
		String now = this.serverJson(after);
		String was = this.appliedJson;
		this.appliedJson = now;
		if (was == null || was.equals(now) || this.changeListeners.isEmpty()) {
			return;
		}
		T before = this.parse(was);
		if (before == null) {
			return;
		}
		for (BiConsumer<T, T> listener : this.changeListeners) {
			try {
				listener.accept(before, after);
			} catch (Exception e) {
				EmcLib.LOGGER.error("A settings listener of {} failed", this.modId, e);
			}
		}
	}

	private Path path() {
		return this.worldFile != null ? this.worldFile : Loader.configDir().resolve(this.modId + ".json");
	}

	private T read(Path path) {
		if (Files.exists(path)) {
			try {
				T parsed = this.parse(Files.readString(path));
				if (parsed != null) {
					return parsed;
				}
				EmcLib.LOGGER.warn("Ignoring {}: it is not valid JSON, using the defaults", path);
			} catch (IOException e) {
				EmcLib.LOGGER.warn("Failed to read {}", path, e);
			}
		}
		T fresh = this.defaults.get();
		this.sanitizer.accept(fresh);
		return fresh;
	}

	private void stamp() {
		try {
			this.worldFileStamp = Files.getLastModifiedTime(this.worldFile).toMillis();
		} catch (IOException ignored) {
		}
	}

	private void useWorldFile(Path path) {
		this.worldFile = path;
		if (Files.exists(path)) {
			this.local = this.read(path);
			this.stamp();
		} else {
			this.save();
		}
		this.appliedJson = this.serverJson(this.local());
	}

	private void leaveWorldFile() {
		this.worldFile = null;
		this.load();
	}

	/** @return whether the world file was edited by hand and read again */
	private boolean reloadIfEdited() {
		if (this.worldFile == null) {
			return false;
		}
		try {
			if (Files.getLastModifiedTime(this.worldFile).toMillis() == this.worldFileStamp) {
				return false;
			}
		} catch (IOException e) {
			return false;
		}
		this.local = this.read(this.worldFile);
		this.stamp();
		this.changed(this.local);
		return true;
	}

	// Called by EMCLib ----------------------------------------------------------------------------------------------

	public static void serverStarted(MinecraftServer server) {
		if (!server.isDedicatedServer()) {
			return;
		}
		Path world = server.getWorldPath(LevelResource.ROOT);
		for (ConfigFile<?> file : WORLD_FILES) {
			file.useWorldFile(world.resolve(file.worldFileName).normalize());
		}
	}

	public static void serverStopped(MinecraftServer server) {
		for (ConfigFile<?> file : WORLD_FILES) {
			if (file.worldFile != null) {
				file.leaveWorldFile();
			}
		}
	}

	static void tick(MinecraftServer server) {
		for (ConfigFile<?> file : WORLD_FILES) {
			if (file.reloadIfEdited() && file.synced) {
				ServerSettings.changed(server, file.modId);
			}
		}
	}

	/** The host changed this game's own settings in singleplayer/LAN: tells the listeners on the server thread. */
	public void hostChanged(MinecraftServer server) {
		server.execute(() -> this.changed(this.local()));
	}

	/** Set once by EMCLib's client side; files made before it are handed over then. */
	public static void clientSide(ClientSide side) {
		synchronized (SYNCED) {
			clientSide = side;
			for (ConfigFile<?> file : SYNCED) {
				side.register(file);
			}
		}
	}

	public interface ClientSide {
		void register(ConfigFile<?> file);

		void commit(ConfigFile<?> file, String before);
	}
}
