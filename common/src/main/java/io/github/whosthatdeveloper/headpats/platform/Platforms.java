package io.github.whosthatdeveloper.headpats.platform;

import io.github.whosthatdeveloper.headpats.Headpats;
import org.jetbrains.annotations.Nullable;

/**
 * The Pokémon mod in use. Each loader picks it at start-up from the mods that are installed, and only then loads that
 * platform's classes, so the other mod's classes are never touched.
 */
public final class Platforms {

    @Nullable
    private static Platform active;

    private Platforms() {
    }

    public static void set(@Nullable Platform platform) {
        active = platform;
        if (platform == null) {
            Headpats.LOGGER.warn("Neither Pixelmon nor Cobblemon is installed; there is nothing to pet");
        } else {
            Headpats.LOGGER.info("Headpats is using {}", platform.name());
        }
    }

    @Nullable
    public static Platform get() {
        return active;
    }
}
