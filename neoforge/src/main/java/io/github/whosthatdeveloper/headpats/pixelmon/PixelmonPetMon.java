package io.github.whosthatdeveloper.headpats.pixelmon;

import com.pixelmonmod.api.parsing.ParseAttempt;
import com.pixelmonmod.api.pokemon.PokemonSpecification;
import com.pixelmonmod.api.pokemon.PokemonSpecificationProxy;
import com.pixelmonmod.pixelmon.api.config.PixelmonConfigProxy;
import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.pokemon.species.tags.Tags;
import com.pixelmonmod.pixelmon.api.storage.PCBox;
import com.pixelmonmod.pixelmon.battles.BattleRegistry;
import com.pixelmonmod.pixelmon.entities.pixelmon.PixelmonEntity;
import io.github.whosthatdeveloper.headpats.platform.PetMon;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** A Pixelmon {@link Pokemon} as a {@link PetMon}; {@code entity} is null for one in its ball. */
final class PixelmonPetMon implements PetMon {

    private static final Map<String, PokemonSpecification> SPECS = new ConcurrentHashMap<>();

    private final Pokemon pokemon;
    @Nullable
    private final PixelmonEntity entity;

    PixelmonPetMon(Pokemon pokemon, @Nullable PixelmonEntity entity) {
        this.pokemon = pokemon;
        this.entity = entity;
    }

    @Override
    public UUID uuid() {
        return pokemon.getUUID();
    }

    @Override
    @Nullable
    public UUID owner() {
        // The player whose party or PC it is in; null for wild Pokémon and NPC trainers' Pokémon.
        return pokemon.getOwnerPlayerUUID();
    }

    @Override
    public String species() {
        return pokemon.getSpecies().getName().toLowerCase(Locale.ROOT);
    }

    @Override
    public Component name() {
        return pokemon.getDisplayName();
    }

    @Override
    public String nature() {
        return pokemon.getNature().name().toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean isEgg() {
        return pokemon.isEgg();
    }

    @Override
    public boolean isFainted() {
        return pokemon.isFainted();
    }

    @Override
    public boolean isInBattle() {
        if (entity != null && entity.battleController != null) {
            return true;
        }
        if (pokemon.getPixelmonWrapper().isPresent()) {
            return true;
        }
        ServerPlayer owner = pokemon.getOwnerPlayer();
        return !(pokemon.getStorage() instanceof PCBox) && owner != null && BattleRegistry.getBattle(owner) != null;
    }

    @Override
    public boolean isBusy() {
        return entity != null && entity.isEvolving();
    }

    @Override
    public boolean hasLabel(String label) {
        return switch (label) {
            case "legendary" -> pokemon.isLegendary(true);
            case "mythical" -> pokemon.isMythical();
            case "ultra_beast", "ultrabeast" -> pokemon.isUltraBeast();
            case "paradox" -> pokemon.isParadox();
            default -> pokemon.getForm().getTags().hasTag(label);
        };
    }

    @Override
    public boolean matchesSpec(String spec) {
        PokemonSpecification parsed = SPECS.computeIfAbsent(spec, s -> {
            ParseAttempt<PokemonSpecification> attempt = PokemonSpecificationProxy.create(s);
            return attempt.wasSuccess() ? attempt.get() : null;
        });
        return parsed != null && parsed.matches(pokemon);
    }

    @Override
    public int friendship() {
        return pokemon.getFriendship();
    }

    @Override
    public int maxFriendship() {
        return 255;
    }

    @Override
    public void setFriendship(int value) {
        pokemon.setFriendship(value);
    }

    @Override
    public boolean modUsesPlainClick(ServerPlayer player) {
        // The same checks Pixelmon makes before letting the owner ride (AbstractInteractionsEntity#mobInteract).
        if (entity == null || player.isPassenger() || !entity.belongsTo(player)) {
            return false;
        }
        if (!PixelmonConfigProxy.getRiding().isAllowRiding() || !entity.getForm().getMovement().isRideable()) {
            return false;
        }
        return PixelmonConfigProxy.getRiding().isLandMount() || entity.canFly() || entity.canSurf();
    }

    @Override
    public boolean modUsesSneakClick(ServerPlayer player) {
        // Sneak + right-click puts the owner's Pokémon on their shoulder, unless its form can't go there.
        return entity != null && entity.isOwnedBy(player) && !entity.getForm().hasTag(Tags.CANNOT_SHOULDER);
    }

    @Override
    public void cry(Entity target) {
        if (target instanceof PixelmonEntity pixelmon && !pixelmon.isSilent() && target.level() instanceof ServerLevel level) {
            SoundEvent sound = pixelmon.getAmbientSound();
            if (sound != null) {
                level.playSound(null, target.getX(), target.getY(), target.getZ(), sound, SoundSource.NEUTRAL, 0.8F, 1.0F);
            }
        }
    }
}
