package com.emilio.emclib.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Reads Bedrock geometry and animation files. Written from the format, not from any other library. */
final class GeoLoader {
	private GeoLoader() {
	}

	// ---------------------------------------------------------------- geometry

	static GeoModel model(Reader reader) {
		JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
		JsonArray geometries = root.getAsJsonArray("minecraft:geometry");
		if (geometries == null || geometries.isEmpty()) {
			throw new IllegalArgumentException("no \"minecraft:geometry\"");
		}
		JsonObject geometry = geometries.get(0).getAsJsonObject();
		JsonObject description = geometry.has("description") ? geometry.getAsJsonObject("description") : new JsonObject();
		int texWidth = description.has("texture_width") ? description.get("texture_width").getAsInt() : 16;
		int texHeight = description.has("texture_height") ? description.get("texture_height").getAsInt() : 16;

		List<JsonObject> raw = new ArrayList<>();
		if (geometry.has("bones")) {
			for (JsonElement element : geometry.getAsJsonArray("bones")) {
				raw.add(element.getAsJsonObject());
			}
		}
		Map<String, JsonObject> byName = new HashMap<>();
		for (JsonObject bone : raw) {
			byName.putIfAbsent(bone.get("name").getAsString(), bone);
		}
		// Parents first: depth-first from the roots, in file order.
		Map<String, List<JsonObject>> children = new LinkedHashMap<>();
		List<JsonObject> roots = new ArrayList<>();
		for (JsonObject bone : raw) {
			String parent = bone.has("parent") ? bone.get("parent").getAsString() : null;
			if (parent == null || !byName.containsKey(parent)) {
				roots.add(bone);
			} else {
				children.computeIfAbsent(parent, k -> new ArrayList<>()).add(bone);
			}
		}
		List<GeoModel.Bone> out = new ArrayList<>();
		Map<GeoModel.Bone, List<GeoModel.Bone>> kids = new HashMap<>();
		for (JsonObject bone : roots) {
			bake(bone, null, children, out, kids, texWidth, texHeight);
		}
		for (Map.Entry<GeoModel.Bone, List<GeoModel.Bone>> entry : kids.entrySet()) {
			entry.getKey().children = entry.getValue().toArray(new GeoModel.Bone[0]);
		}
		return new GeoModel(out.toArray(new GeoModel.Bone[0]), texWidth, texHeight);
	}

	private static void bake(JsonObject json, GeoModel.Bone parent, Map<String, List<JsonObject>> children, List<GeoModel.Bone> out,
			Map<GeoModel.Bone, List<GeoModel.Bone>> kids, int texWidth, int texHeight) {
		String name = json.get("name").getAsString();
		float[] pivot = vec(json, "pivot");
		float[] rotation = vec(json, "rotation");
		float boneInflate = json.has("inflate") ? json.get("inflate").getAsFloat() : 0;
		List<float[]> quads = new ArrayList<>();
		if (json.has("cubes")) {
			for (JsonElement cube : json.getAsJsonArray("cubes")) {
				cube(cube.getAsJsonObject(), boneInflate, texWidth, texHeight, quads);
			}
		}
		float[] flat = new float[quads.size() * GeoModel.QUAD];
		for (int i = 0; i < quads.size(); i++) {
			System.arraycopy(quads.get(i), 0, flat, i * GeoModel.QUAD, GeoModel.QUAD);
		}
		GeoModel.Bone bone = new GeoModel.Bone(name, out.size(), parent, -pivot[0], pivot[1], pivot[2],
				(float) Math.toRadians(-rotation[0]), (float) Math.toRadians(-rotation[1]), (float) Math.toRadians(rotation[2]), flat);
		out.add(bone);
		if (parent != null) {
			kids.computeIfAbsent(parent, k -> new ArrayList<>()).add(bone);
		}
		for (JsonObject child : children.getOrDefault(name, List.of())) {
			bake(child, bone, children, out, kids, texWidth, texHeight);
		}
	}

	private enum Face {
		WEST(-1, 0, 0), EAST(1, 0, 0), NORTH(0, 0, -1), SOUTH(0, 0, 1), UP(0, 1, 0), DOWN(0, -1, 0);

		final float nx;
		final float ny;
		final float nz;

		Face(float nx, float ny, float nz) {
			this.nx = nx;
			this.ny = ny;
			this.nz = nz;
		}

		String key() {
			return this.name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private static void cube(JsonObject json, float boneInflate, int texWidth, int texHeight, List<float[]> quads) {
		float[] origin = vec(json, "origin");
		float[] size = vec(json, "size");
		float[] pivot = vec(json, "pivot");
		float[] rotation = vec(json, "rotation");
		boolean mirror = json.has("mirror") && json.get("mirror").getAsBoolean();
		float inflate = (json.has("inflate") ? json.get("inflate").getAsFloat() : boneInflate) / 16f;

		// Converted space: X mirrored, blocks instead of pixels.
		float x0 = -(origin[0] + size[0]) / 16f - inflate;
		float y0 = origin[1] / 16f - inflate;
		float z0 = origin[2] / 16f - inflate;
		float x1 = x0 + size[0] / 16f + 2 * inflate;
		float y1 = y0 + size[1] / 16f + 2 * inflate;
		float z1 = z0 + size[2] / 16f + 2 * inflate;

		// The cube's own rotation, around the cube's pivot, baked into the vertices.
		Matrix4f transform = new Matrix4f()
				.translate(-pivot[0] / 16f, pivot[1] / 16f, pivot[2] / 16f)
				.rotateZ((float) Math.toRadians(rotation[2]))
				.rotateY((float) Math.toRadians(-rotation[1]))
				.rotateX((float) Math.toRadians(-rotation[0]))
				.translate(pivot[0] / 16f, -pivot[1] / 16f, -pivot[2] / 16f);
		Matrix3f normals = new Matrix3f();
		transform.get3x3(normals);
		int flatFlags = ((size[1] == 0 || size[2] == 0) ? 1 : 0) | ((size[0] == 0 || size[2] == 0) ? 2 : 0) | ((size[0] == 0 || size[1] == 0) ? 4 : 0);

		JsonElement uv = json.get("uv");
		boolean boxUv = uv == null || uv.isJsonArray();
		float u = 0;
		float v = 0;
		if (uv != null && uv.isJsonArray()) {
			u = uv.getAsJsonArray().get(0).getAsFloat();
			v = uv.getAsJsonArray().get(1).getAsFloat();
		}
		float sx = (float) Math.floor(size[0]);
		float sy = (float) Math.floor(size[1]);
		float sz = (float) Math.floor(size[2]);

		for (Face face : Face.values()) {
			float fu;
			float fv;
			float fw;
			float fh;
			if (boxUv) {
				switch (face) {
					case EAST -> { fu = u; fv = v + sz; fw = sz; fh = sy; }
					case NORTH -> { fu = u + sz; fv = v + sz; fw = sx; fh = sy; }
					case WEST -> { fu = u + sz + sx; fv = v + sz; fw = sz; fh = sy; }
					case SOUTH -> { fu = u + 2 * sz + sx; fv = v + sz; fw = sx; fh = sy; }
					case UP -> { fu = u + sz; fv = v; fw = sx; fh = sz; }
					default -> { fu = u + sz + sx; fv = v + sz; fw = sx; fh = -sz; }
				}
			} else {
				JsonObject faces = uv.getAsJsonObject();
				if (!faces.has(face.key())) {
					continue;
				}
				JsonObject faceUv = faces.getAsJsonObject(face.key());
				float[] start = arr(faceUv, "uv", 2);
				float[] extent = arr(faceUv, "uv_size", 2);
				fu = start[0];
				fv = start[1];
				fw = extent[0];
				fh = extent[1];
			}
			float[] corners = corners(face, mirror, boxUv, x0, y0, z0, x1, y1, z1);
			float uA = fu / texWidth;
			float uB = (fu + fw) / texWidth;
			float vA = fv / texHeight;
			float vB = (fv + fh) / texHeight;
			float nx = face.nx;
			if (mirror) {
				nx = -nx;
			} else {
				// Without mirror the U runs backwards: the first corner takes the far edge.
				float swap = uA;
				uA = uB;
				uB = swap;
			}
			float[] us = {uA, uB, uB, uA};
			float[] vs = {vA, vA, vB, vB};
			float[] quad = new float[GeoModel.QUAD];
			Vector3f p = new Vector3f();
			for (int i = 0; i < 4; i++) {
				transform.transformPosition(corners[i * 3], corners[i * 3 + 1], corners[i * 3 + 2], p);
				quad[i * 5] = p.x;
				quad[i * 5 + 1] = p.y;
				quad[i * 5 + 2] = p.z;
				quad[i * 5 + 3] = us[i];
				quad[i * 5 + 4] = vs[i];
			}
			Vector3f n = normals.transform(new Vector3f(nx, face.ny, face.nz));
			quad[20] = n.x;
			quad[21] = n.y;
			quad[22] = n.z;
			quad[23] = flatFlags;
			quads.add(quad);
		}
	}

	/** The four corners of a face, in the order that gives the UV corners above. */
	private static float[] corners(Face face, boolean mirror, boolean boxUv, float x0, float y0, float z0, float x1, float y1, float z1) {
		Face side = face;
		if (mirror) {
			if (face == Face.WEST) {
				side = Face.EAST;
			} else if (face == Face.EAST) {
				side = Face.WEST;
			} else if (!boxUv && face == Face.UP) {
				side = Face.DOWN;
			} else if (!boxUv && face == Face.DOWN) {
				side = Face.UP;
			}
		}
		return switch (side) {
			case WEST -> new float[] {x0, y1, z1, x0, y1, z0, x0, y0, z0, x0, y0, z1};
			case EAST -> new float[] {x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0};
			case NORTH -> new float[] {x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0};
			case SOUTH -> new float[] {x1, y1, z1, x0, y1, z1, x0, y0, z1, x1, y0, z1};
			case UP -> new float[] {x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0};
			case DOWN -> new float[] {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1};
		};
	}

	// ---------------------------------------------------------------- animations

	static GeoAnimations animations(Reader reader) {
		JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
		Map<String, GeoAnimations.Animation> out = new HashMap<>();
		if (!root.has("animations")) {
			return new GeoAnimations(out);
		}
		for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("animations").entrySet()) {
			JsonObject json = entry.getValue().getAsJsonObject();
			GeoAnimations.Loop loop = GeoAnimations.Loop.ONCE;
			if (json.has("loop")) {
				JsonElement l = json.get("loop");
				if (l.isJsonPrimitive() && l.getAsJsonPrimitive().isBoolean()) {
					loop = l.getAsBoolean() ? GeoAnimations.Loop.LOOP : GeoAnimations.Loop.ONCE;
				} else if ("hold_on_last_frame".equals(l.getAsString())) {
					loop = GeoAnimations.Loop.HOLD;
				} else if ("true".equals(l.getAsString())) {
					loop = GeoAnimations.Loop.LOOP;
				}
			}
			Map<String, GeoAnimations.BoneTrack> tracks = new HashMap<>();
			float last = 0;
			if (json.has("bones")) {
				for (Map.Entry<String, JsonElement> bone : json.getAsJsonObject("bones").entrySet()) {
					JsonObject channels = bone.getValue().getAsJsonObject();
					GeoAnimations.Channel rotation = channel(channels.get("rotation"));
					GeoAnimations.Channel position = channel(channels.get("position"));
					if (rotation != null) {
						last = Math.max(last, rotation.lastTime());
					}
					if (position != null) {
						last = Math.max(last, position.lastTime());
					}
					if (rotation != null || position != null) {
						tracks.put(bone.getKey(), new GeoAnimations.BoneTrack(rotation, position));
					}
				}
			}
			float length = json.has("animation_length") ? json.get("animation_length").getAsFloat() : last;
			out.put(entry.getKey(), new GeoAnimations.Animation(entry.getKey(), length, loop, tracks));
		}
		return new GeoAnimations(out);
	}

	private static GeoAnimations.Channel channel(JsonElement json) {
		if (json == null || json.isJsonNull()) {
			return null;
		}
		if (json.isJsonArray() || json.isJsonPrimitive()) {
			return new GeoAnimations.Channel(new float[] {0}, triple(json));
		}
		JsonObject obj = json.getAsJsonObject();
		if (obj.has("vector")) {
			return new GeoAnimations.Channel(new float[] {0}, triple(obj.get("vector")));
		}
		TreeMap<Float, float[]> frames = new TreeMap<>();
		for (Map.Entry<String, JsonElement> frame : obj.entrySet()) {
			float time;
			try {
				time = Float.parseFloat(frame.getKey());
			} catch (NumberFormatException e) {
				continue;
			}
			JsonElement value = frame.getValue();
			if (value.isJsonObject()) {
				JsonObject v = value.getAsJsonObject();
				value = v.has("vector") ? v.get("vector") : v.has("post") ? v.get("post") : v.get("pre");
			}
			if (value != null) {
				frames.put(time, triple(value));
			}
		}
		if (frames.isEmpty()) {
			return null;
		}
		float[] times = new float[frames.size()];
		float[] values = new float[frames.size() * 3];
		int i = 0;
		for (Map.Entry<Float, float[]> frame : frames.entrySet()) {
			times[i] = frame.getKey();
			System.arraycopy(frame.getValue(), 0, values, i * 3, 3);
			i++;
		}
		return new GeoAnimations.Channel(times, values);
	}

	private static float[] triple(JsonElement json) {
		float[] out = new float[3];
		if (json.isJsonArray()) {
			JsonArray array = json.getAsJsonArray();
			for (int i = 0; i < 3 && i < array.size(); i++) {
				out[i] = number(array.get(i));
			}
		} else if (json.isJsonPrimitive()) {
			float value = number(json);
			out[0] = value;
			out[1] = value;
			out[2] = value;
		}
		return out;
	}

	/** Numbers only: a Molang expression counts as 0. */
	private static float number(JsonElement json) {
		try {
			return json.getAsFloat();
		} catch (RuntimeException e) {
			return 0;
		}
	}

	// ---------------------------------------------------------------- helpers

	private static float[] vec(JsonObject json, String key) {
		return arr(json, key, 3);
	}

	private static float[] arr(JsonObject json, String key, int size) {
		float[] out = new float[size];
		if (json.has(key) && json.get(key).isJsonArray()) {
			JsonArray array = json.getAsJsonArray(key);
			for (int i = 0; i < size && i < array.size(); i++) {
				out[i] = number(array.get(i));
			}
		}
		return out;
	}
}
