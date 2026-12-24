package dev.amberkoukuro.mc.atherium.neo1_21_1.client;

import dev.amberkoukuro.mc.atherium.neo1_21_1.Atherium;
import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/** The jointed models written by assets-src/creatures.py, read once and cached until resources reload. */
record CreatureRig(List<Part> parts) {
    /** vertices holds 12 floats a face (four corners); normals 3; colors one RGB. */
    record Part(String name, int parent, float px, float py, float pz, String anim, float phase, float amp,
            String layer, float[] vertices, float[] normals, int[] colors) {}

    private static final Map<String, CreatureRig> CACHE = new HashMap<>();
    static final ResourceManagerReloadListener RELOAD = (ResourceManager manager) -> CACHE.clear();

    static CreatureRig of(String id) {
        return CACHE.computeIfAbsent(id, CreatureRig::load);
    }

    private static CreatureRig load(String id) {
        List<Part> parts = new ArrayList<>();
        try (Reader reader = Minecraft.getInstance().getResourceManager()
                .openAsReader(Atherium.id("creature/" + id + ".json"))) {
            for (var element : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("parts")) {
                var json = element.getAsJsonObject();
                JsonArray pivot = json.getAsJsonArray("pivot");
                JsonArray faces = json.getAsJsonArray("faces");
                float[] vertices = new float[faces.size() * 12];
                float[] normals = new float[faces.size() * 3];
                int[] colors = new int[faces.size()];
                for (int f = 0; f < faces.size(); f++) {
                    JsonArray face = faces.get(f).getAsJsonArray();
                    colors[f] = face.get(0).getAsInt();
                    int corners = (face.size() - 1) / 3;
                    for (int c = 0; c < 4; c++) {
                        // Triangles repeat their last corner to make a quad.
                        int from = 1 + Math.min(c, corners - 1) * 3;
                        for (int axis = 0; axis < 3; axis++) {
                            vertices[f * 12 + c * 3 + axis] = face.get(from + axis).getAsFloat();
                        }
                    }
                    int o = f * 12;
                    float ax = vertices[o + 3] - vertices[o], ay = vertices[o + 4] - vertices[o + 1],
                            az = vertices[o + 5] - vertices[o + 2];
                    float bx = vertices[o + 6] - vertices[o], by = vertices[o + 7] - vertices[o + 1],
                            bz = vertices[o + 8] - vertices[o + 2];
                    float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
                    float length = (float) Math.max(1e-9, Math.sqrt(nx * nx + ny * ny + nz * nz));
                    normals[f * 3] = nx / length;
                    normals[f * 3 + 1] = ny / length;
                    normals[f * 3 + 2] = nz / length;
                }
                parts.add(new Part(json.get("name").getAsString(), json.get("parent").getAsInt(),
                        pivot.get(0).getAsFloat(), pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat(),
                        json.get("anim").getAsString(), json.get("phase").getAsFloat(), json.get("amp").getAsFloat(),
                        json.get("layer").getAsString(), vertices, normals, colors));
            }
        } catch (IOException e) {
            LogUtils.getLogger().error("Missing creature model {}", id, e);
        }
        return new CreatureRig(parts);
    }
}
