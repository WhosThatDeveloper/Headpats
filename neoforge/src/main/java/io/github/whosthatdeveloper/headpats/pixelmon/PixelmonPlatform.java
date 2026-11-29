package io.github.whosthatdeveloper.headpats.pixelmon;

import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.storage.PlayerPartyStorage;
import com.pixelmonmod.pixelmon.api.storage.StorageProxy;
import com.pixelmonmod.pixelmon.battles.BattleRegistry;
import com.pixelmonmod.pixelmon.entities.pixelmon.PixelmonEntity;
import io.github.whosthatdeveloper.headpats.platform.PetMon;
import io.github.whosthatdeveloper.headpats.platform.Platform;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Pixelmon. Loaded by name only when Pixelmon is installed. */
public final class PixelmonPlatform implements Platform {

    @Override
    public String name() {
        return "Pixelmon";
    }

    @Override
    @Nullable
    public PetMon of(Entity entity) {
        if (entity instanceof PixelmonEntity pixelmon && pixelmon.getPokemon() != null) {
            return new PixelmonPetMon(pixelmon.getPokemon(), pixelmon);
        }
        return null;
    }

    @Override
    public List<PetMon> party(ServerPlayer player) {
        List<PetMon> out = new ArrayList<>(6);
        PlayerPartyStorage party = StorageProxy.getPartyNow(player);
        if (party == null) {
            return out;
        }
        for (int slot = 0; slot < 6; slot++) {
            Pokemon pokemon = party.get(slot);
            if (pokemon != null && !pokemon.isEgg()) {
                out.add(new PixelmonPetMon(pokemon, pokemon.getPixelmonEntity().orElse(null)));
            }
        }
        return out;
    }

    @Override
    public boolean inBattle(ServerPlayer player) {
        return BattleRegistry.getBattle(player) != null;
    }
}
