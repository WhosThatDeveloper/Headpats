package io.github.whosthatdeveloper.headpats.cobblemon;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.storage.party.PlayerPartyStore;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.cobblemon.mod.common.pokemon.Pokemon;
import io.github.whosthatdeveloper.headpats.platform.PetMon;
import io.github.whosthatdeveloper.headpats.platform.Platform;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Cobblemon. Loaded by name only when Cobblemon is installed. */
public final class CobblemonPlatform implements Platform {

    @Override
    public String name() {
        return "Cobblemon";
    }

    @Override
    @Nullable
    public PetMon of(Entity entity) {
        if (entity instanceof PokemonEntity pokemonEntity) {
            return new CobblemonPetMon(pokemonEntity.getPokemon(), pokemonEntity);
        }
        return null;
    }

    @Override
    public List<PetMon> party(ServerPlayer player) {
        PlayerPartyStore party = Cobblemon.INSTANCE.getStorage().getParty(player);
        List<PetMon> out = new ArrayList<>(6);
        for (int slot = 0; slot < 6; slot++) {
            Pokemon pokemon = party.get(slot);
            if (pokemon != null) {
                out.add(new CobblemonPetMon(pokemon, pokemon.getEntity()));
            }
        }
        return out;
    }

    @Override
    public boolean inBattle(ServerPlayer player) {
        return BattleRegistry.getBattleByParticipatingPlayer(player) != null;
    }
}
