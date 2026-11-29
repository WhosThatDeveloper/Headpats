package io.github.whosthatdeveloper.headpats.core;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Everything Headpats remembers, saved with the world in {@code data/headpats.dat}: each Pokémon's pat count and
 * today's friendship, and each player's pat total and whether others may pet their Pokémon.
 */
public final class PatData extends SavedData {

    private static final String FILE = "headpats";
    private static final Codec<Component> NAME_CODEC = ComponentSerialization.CODEC;

    /** One Pokémon. Keyed by the Pokémon's own UUID, which stays the same through trades and storage moves. */
    public static final class MonRecord {
        public final UUID uuid;
        @Nullable
        public UUID owner;
        public String ownerName = "";
        public Component name = Component.empty();
        public long pats;
        /** The day (days since 1970, server's local date) that {@link #friendshipToday} counts. */
        public long day;
        public int friendshipToday;
        /** When it last gained friendship from a pat, in milliseconds since 1970. */
        public long lastFriendshipAt;

        MonRecord(UUID uuid) {
            this.uuid = uuid;
        }
    }

    public static final class PlayerRecord {
        public final UUID uuid;
        public String name = "";
        public long patsGiven;
        /** Null until the player has used /headpats allow or deny: then the config's default applies. */
        @Nullable
        public Boolean allowOthers;

        PlayerRecord(UUID uuid) {
            this.uuid = uuid;
        }
    }

    private final Map<UUID, MonRecord> mons = new HashMap<>();
    private final Map<UUID, PlayerRecord> players = new HashMap<>();

    public static PatData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(PatData::new, PatData::load, null), FILE);
    }

    public MonRecord mon(UUID uuid) {
        return mons.computeIfAbsent(uuid, MonRecord::new);
    }

    @Nullable
    public MonRecord findMon(UUID uuid) {
        return mons.get(uuid);
    }

    public PlayerRecord player(UUID uuid) {
        return players.computeIfAbsent(uuid, PlayerRecord::new);
    }

    @Nullable
    public PlayerRecord findPlayer(UUID uuid) {
        return players.get(uuid);
    }

    public List<MonRecord> topMons(int limit) {
        return mons.values().stream().filter(m -> m.pats > 0)
                .sorted(Comparator.comparingLong((MonRecord m) -> m.pats).reversed()).limit(limit).toList();
    }

    public List<PlayerRecord> topPlayers(int limit) {
        return players.values().stream().filter(p -> p.patsGiven > 0)
                .sorted(Comparator.comparingLong((PlayerRecord p) -> p.patsGiven).reversed()).limit(limit).toList();
    }

    /** Forgets a player's pat total and every pat count of the Pokémon they own. Returns how many Pokémon it cleared. */
    public int reset(UUID player) {
        int before = mons.size();
        mons.values().removeIf(m -> player.equals(m.owner));
        PlayerRecord record = players.get(player);
        if (record != null) {
            record.patsGiven = 0;
        }
        setDirty();
        return before - mons.size();
    }

    // Saving

    private static PatData load(CompoundTag tag, HolderLookup.Provider registries) {
        PatData data = new PatData();
        for (Tag t : tag.getList("mons", Tag.TAG_COMPOUND)) {
            CompoundTag m = (CompoundTag) t;
            if (!m.hasUUID("uuid")) {
                continue;
            }
            MonRecord mon = data.mon(m.getUUID("uuid"));
            mon.owner = m.hasUUID("owner") ? m.getUUID("owner") : null;
            mon.ownerName = m.getString("owner_name");
            if (m.contains("name")) {
                mon.name = NAME_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), m.get("name"))
                        .result().orElse(Component.empty());
            }
            mon.pats = m.getLong("pats");
            mon.day = m.getLong("day");
            mon.friendshipToday = m.getInt("friendship_today");
            mon.lastFriendshipAt = m.getLong("last_friendship_at");
        }
        for (Tag t : tag.getList("players", Tag.TAG_COMPOUND)) {
            CompoundTag p = (CompoundTag) t;
            if (!p.hasUUID("uuid")) {
                continue;
            }
            PlayerRecord player = data.player(p.getUUID("uuid"));
            player.name = p.getString("name");
            player.patsGiven = p.getLong("pats_given");
            player.allowOthers = p.contains("allow_others") ? p.getBoolean("allow_others") : null;
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag monList = new ListTag();
        for (MonRecord mon : mons.values()) {
            CompoundTag m = new CompoundTag();
            m.putUUID("uuid", mon.uuid);
            if (mon.owner != null) {
                m.putUUID("owner", mon.owner);
            }
            m.putString("owner_name", mon.ownerName);
            NAME_CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), mon.name).result()
                    .ifPresent(name -> m.put("name", name));
            m.putLong("pats", mon.pats);
            m.putLong("day", mon.day);
            m.putInt("friendship_today", mon.friendshipToday);
            m.putLong("last_friendship_at", mon.lastFriendshipAt);
            monList.add(m);
        }
        tag.put("mons", monList);
        ListTag playerList = new ListTag();
        for (PlayerRecord player : players.values()) {
            CompoundTag p = new CompoundTag();
            p.putUUID("uuid", player.uuid);
            p.putString("name", player.name);
            p.putLong("pats_given", player.patsGiven);
            if (player.allowOthers != null) {
                p.putBoolean("allow_others", player.allowOthers);
            }
            playerList.add(p);
        }
        tag.put("players", playerList);
        return tag;
    }
}
