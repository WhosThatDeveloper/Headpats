package io.github.whosthatdeveloper.headpats.platform;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A Pokémon mod: Pixelmon or Cobblemon. Only one is active, picked at startup from what is installed. */
public interface Platform {

    String name();

    /** The Pokémon this entity is, if it is a Pokémon entity at all. Called on the server thread. */
    @Nullable
    PetMon of(Entity entity);

    /** The player's party Pokémon that aren't eggs, in slot order, for {@code /headpats stats}. */
    List<PetMon> party(ServerPlayer player);

    /** True while the player is in a battle. */
    boolean inBattle(ServerPlayer player);
}
