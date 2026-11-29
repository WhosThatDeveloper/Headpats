package io.github.whosthatdeveloper.headpats.cobblemon;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Nature;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.whosthatdeveloper.headpats.platform.PetMon;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;

/** A Cobblemon {@link Pokemon} as a {@link PetMon}; {@code entity} is null for one in its ball. */
final class CobblemonPetMon implements PetMon {

    private final Pokemon pokemon;
    @Nullable
    private final PokemonEntity entity;

    CobblemonPetMon(Pokemon pokemon, @Nullable PokemonEntity entity) {
        this.pokemon = pokemon;
        this.entity = entity;
    }

    @Override
    public UUID uuid() {
        return pokemon.getUuid();
    }

    @Override
    @Nullable
    public UUID owner() {
        // NPC trainers' Pokémon have an owner too, but no player owns them: treat them as wild.
        return pokemon.isPlayerOwned() ? pokemon.getOwnerUUID() : null;
    }

    @Override
    public String species() {
        return pokemon.getSpecies().getResourceIdentifier().getPath().toLowerCase(Locale.ROOT);
    }

    @Override
    public Component name() {
        return pokemon.getDisplayName(false);
    }

    @Override
    public String nature() {
        Nature nature = pokemon.getMintedNature() != null ? pokemon.getMintedNature() : pokemon.getNature();
        return nature.getName().getPath().toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean isEgg() {
        // Cobblemon 1.8 has no eggs that are Pokémon.
        return false;
    }

    @Override
    public boolean isFainted() {
        return pokemon.isFainted();
    }

    @Override
    public boolean isInBattle() {
        if (entity != null && entity.isBattling()) {
            return true;
        }
        ServerPlayer owner = pokemon.getOwnerPlayer();
        return owner != null && BattleRegistry.getBattleByParticipatingPlayer(owner) != null;
    }

    @Override
    public boolean isBusy() {
        return entity != null && (entity.isEvolving() || entity.isBusy() || entity.isBattleClone() || entity.getBeamMode() != 0);
    }

    @Override
    public boolean hasLabel(String label) {
        return pokemon.hasLabels(label.equals("ultrabeast") ? "ultra_beast" : label);
    }

    @Override
    public boolean matchesSpec(String spec) {
        return PokemonProperties.Companion.parse(spec).matches(pokemon);
    }

    @Override
    public int friendship() {
        return pokemon.getFriendship();
    }

    @Override
    public int maxFriendship() {
        return Cobblemon.INSTANCE.getConfig().getMaxPokemonFriendship();
    }

    @Override
    public void setFriendship(int value) {
        pokemon.setFriendship(value, true);
    }

    @Override
    public boolean modUsesPlainClick(ServerPlayer player) {
        // Cobblemon does nothing on a plain empty-handed right-click.
        return false;
    }

    @Override
    public boolean modUsesSneakClick(ServerPlayer player) {
        // Sneak + right-click opens the interaction wheel for the owner; for anyone else it may let them ride along.
        if (player.getUUID().equals(pokemon.getOwnerUUID())) {
            return true;
        }
        return entity != null && owner() != null && entity.isRideableFor(player);
    }

    @Override
    public void cry(Entity target) {
        if (target instanceof PokemonEntity pokemonEntity) {
            pokemonEntity.cry();
        }
    }
}
