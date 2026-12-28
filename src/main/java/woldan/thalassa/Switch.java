/*
 * Thalassa
 * woldan wno91x xafterman xaeonn
 * Copyright 2026. All rights reserved.
 *
 * The switches of the mod, one for every feature.
 * In: config/thalassa.json, a flat list of names and true or false. Out: the same file with every switch in it.
 * They are read once when the game starts, a change needs a restart.
 */
package woldan.thalassa;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
//? if fabric
import net.fabricmc.loader.api.FabricLoader;
//? elif neoforge
//~ import net.neoforged.fml.loading.FMLPaths;
//? else
//~ import net.minecraftforge.fml.loading.FMLPaths;
//? end
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public enum Switch {
    /** Trees, ores and buildings of many chunks at the same time, neighbours stay in order. */
    FEATURES("threads.features", true)
    //? if <26.4
    /** The plans of buildings in many chunks at the same time. From 26.4 on the game does it itself. */
    , STARTS("threads.starts", true)
    //? end
    //? if <26.3
    /** Surface and caves of many chunks at the same time. From 26.3 on the game does it itself. */
    , STEPS("threads.steps", true)
    /** Values between the points of the land only where somebody reads them. C2ME reads them in its own way and would get old ones. */
    , LINES("land.lines", true)
    /** Noise in one loop. */
    , NOISE("land.noise", false)
    /** A shorter way through the list of biomes. Nothing to win next to C2ME. */
    , BIOMES("land.biomes", true)
    //? end
    //? if <26.2
    /** Branches that the formulas of the land share are walked once for a chunk. */
    , WIRING("land.wiring", false)
    //? end
    //? if <1.21.9
    /** Every block asks only the buildings that can reach it. From 1.21.9 on the game has its own way. */
    , BEARD("land.beard", false)
    /** No search for water and lava far above all of it. From 1.21.9 on the game does it itself. */
    , SPRINGS("land.springs", false)
    //? end
    ;

    public static final Logger LOG = LoggerFactory.getLogger("Thalassa");
    private final String key;
    /** C2ME does the same work, does not get along with it or leaves nothing to win, so it is off next to that mod. */
    private final boolean shared;
    private boolean on = true;

    Switch(String key, boolean shared) {
        this.key = key;
        this.shared = shared;
    }

    public boolean on() {
        return on;
    }

    static {
        Path file = folder().resolve("thalassa.json");
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        JsonObject known = new JsonObject();
        boolean readable = true;
        if (Files.isRegularFile(file)) {
            try {
                JsonObject read = gson.fromJson(Files.readString(file), JsonObject.class);
                known = read == null ? known : read;
            } catch (IOException | JsonParseException e) {
                readable = false;
                LOG.error("{} can not be read, every switch is on and the file stays as it is", file, e);
            }
        }
        JsonObject out = new JsonObject();
        for (Switch one : values()) {
            JsonElement value = known.get(one.key);
            one.on = value == null || !value.isJsonPrimitive() || value.getAsBoolean();
            out.addProperty(one.key, one.on);
        }
        if (readable && !out.equals(known)) {
            try {
                Files.createDirectories(file.getParent());
                Files.writeString(file, gson.toJson(out) + "\n");
            } catch (IOException e) {
                LOG.warn("{} can not be written", file, e);
            }
        }
        if (other("com/ishland/c2me/base/ModuleEntryPoint.class")) {
            for (Switch one : values()) {
                one.on &= !one.shared;
            }
            LOG.info("C2ME is here, the threads, land.lines and land.biomes stay off");
        }
    }

    private static Path folder() {
        //? if fabric
        return FabricLoader.getInstance().getConfigDir();
        //? else
        //~ return FMLPaths.CONFIGDIR.get();
        //? end
    }

    /** Whether the mod with this class is here. The list of mods is not ready on every loader when the first mixin asks. */
    private static boolean other(String file) {
        return Switch.class.getClassLoader().getResource(file) != null;
    }
}
