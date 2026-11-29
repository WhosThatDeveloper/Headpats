package io.github.whosthatdeveloper.headpats.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * One Pokémon, as the petting logic sees it. Pixelmon and Cobblemon each wrap their own Pokémon in this, so the rules
 * (who may pet what, when) live once, in the core. Every method is called on the server thread.
 */
public interface PetMon {

    UUID uuid();

    /** The trainer's UUID, or null for a wild Pokémon (or one an NPC trainer owns). */
    @Nullable
    UUID owner();

    /** Lower-case species name without a namespace, e.g. {@code pikachu}. */
    String species();

    Component name();

    /** The nature's plain lower-case name, e.g. {@code adamant}: the minted nature, if it has one. */
    String nature();

    boolean isEgg();

    boolean isFainted();

    /** True if this Pokémon, or the trainer whose party it is in, is in a battle right now. */
    boolean isInBattle();

    /** True if it is out of its ball but not free to be petted: evolving, being sent out or recalled, a battle clone. */
    boolean isBusy();

    boolean hasLabel(String label);

    /** Matches the platform's own spec syntax (a Pixelmon spec or Cobblemon properties). */
    boolean matchesSpec(String spec);

    int friendship();

    int maxFriendship();

    void setFriendship(int value);

    /**
     * Whether the Pokémon mod itself does something when this player right-clicks this Pokémon with an empty main hand
     * without sneaking (Pixelmon: rides it).
     */
    boolean modUsesPlainClick(ServerPlayer player);

    /**
     * Whether the Pokémon mod itself does something when this player sneaks and right-clicks this Pokémon with an empty
     * main hand (Cobblemon: opens the interaction wheel; Pixelmon: puts it on the player's shoulder).
     */
    boolean modUsesSneakClick(ServerPlayer player);

    /** The Pokémon's own cry, played by the mod for everyone nearby. Does nothing if it has none. */
    void cry(Entity entity);
}
