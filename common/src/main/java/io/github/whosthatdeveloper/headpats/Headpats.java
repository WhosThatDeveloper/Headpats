package io.github.whosthatdeveloper.headpats;

import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** What both loaders share: the mod id and the log. */
public final class Headpats {

    public static final String MOD_ID = "headpats";
    public static final Logger LOGGER = LoggerFactory.getLogger("Headpats");

    private Headpats() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
