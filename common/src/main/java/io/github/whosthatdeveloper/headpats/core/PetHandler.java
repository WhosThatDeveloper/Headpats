package io.github.whosthatdeveloper.headpats.core;

import io.github.whosthatdeveloper.headpats.Headpats;
import io.github.whosthatdeveloper.headpats.config.HeadpatsConfig;
import io.github.whosthatdeveloper.headpats.config.HeadpatsConfig.Gesture;
import io.github.whosthatdeveloper.headpats.platform.Perms;
import io.github.whosthatdeveloper.headpats.platform.PetMon;
import io.github.whosthatdeveloper.headpats.platform.Platform;
import io.github.whosthatdeveloper.headpats.platform.Platforms;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * The heart of the mod: decides whether a right-click on an entity is a pat, and if it is, makes the Pokémon react.
 * Both loaders call {@link #onInteract} from their entity-interaction event, before the entity's own interaction runs.
 */
public final class PetHandler {

    public static final TextColor PINK = TextColor.fromRgb(0xFF8FC8);
    private static final int HINT_COOLDOWN_TICKS = 40;
    private static final int CRY_COOLDOWN_TICKS = 60;

    /** Last pat tick, per petter and Pokémon. */
    private static final Map<String, Integer> LAST_PAT = new HashMap<>();
    /** The entity each player last petted, and the tick, to swallow the off-hand click that follows in the same tick. */
    private static final Map<UUID, long[]> LAST_PAT_ENTITY = new HashMap<>();
    private static final Map<UUID, Integer> LAST_HINT = new HashMap<>();
    private static final Map<UUID, Integer> LAST_CRY = new HashMap<>();
    /** Last "someone petted your Pokémon" message, per owner and petter. */
    private static final Map<String, Long> LAST_NOTIFY = new HashMap<>();

    private enum Friendship { NONE, GAINED, COOLDOWN, CAPPED, MAXED }

    /** Logs why each right-click on a Pokémon was or wasn't a pat. Start the server with -Dheadpats.debug=true. */
    private static final boolean DEBUG = Boolean.getBoolean("headpats.debug");

    private static InteractionResult debug(InteractionResult result, String why, Object... args) {
        if (DEBUG) {
            Headpats.LOGGER.info("[debug] " + result + ": " + why, args);
        }
        return result;
    }

    private PetHandler() {
    }

    /**
     * Called for every right-click on an entity, on both sides. Returns {@link InteractionResult#SUCCESS} to say the
     * click was a pat and nothing else should handle it, or {@link InteractionResult#PASS} to leave it alone.
     */
    public static InteractionResult onInteract(Player player, Entity target, InteractionHand hand) {
        if (DEBUG && !player.level().isClientSide()) {
            Headpats.LOGGER.info("[debug] right-click on {} with {}", target, hand);
        }
        if (player.level().isClientSide() || !(player instanceof ServerPlayer petter) || petter.isSpectator()) {
            return InteractionResult.PASS;
        }
        Platform platform = Platforms.get();
        if (platform == null) {
            return InteractionResult.PASS;
        }
        MinecraftServer server = petter.server;
        int tick = server.getTickCount();
        if (hand == InteractionHand.OFF_HAND) {
            // The client tries the off hand when its own guess for the main hand was "nothing happened". If this click
            // was a pat, swallow it, so an item in the off hand isn't used on the Pokémon as well.
            long[] last = LAST_PAT_ENTITY.get(petter.getUUID());
            return last != null && last[0] == target.getId() && last[1] == tick ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!petter.getMainHandItem().isEmpty() || (HeadpatsConfig.REQUIRE_EMPTY_OFFHAND.get() && !petter.getOffhandItem().isEmpty())) {
            return debug(InteractionResult.PASS, "hand not empty");
        }
        PetMon mon = platform.of(target);
        if (mon == null) {
            return InteractionResult.PASS;
        }
        boolean sneaking = petter.isShiftKeyDown();
        if (!gestureMatches(mon, petter, sneaking)) {
            return debug(InteractionResult.PASS, "not the gesture (sneaking={}, mod uses plain={}, sneak={})", sneaking,
                    mon.modUsesPlainClick(petter), mon.modUsesSneakClick(petter));
        }
        if (!Perms.check(petter, Perms.PET)) {
            return debug(InteractionResult.PASS, "{} lacks {}", petter.getGameProfile().getName(), Perms.PET);
        }
        if (mon.isEgg() || mon.isFainted() || mon.isBusy()) {
            return debug(InteractionResult.PASS, "egg={} fainted={} busy={}", mon.isEgg(), mon.isFainted(), mon.isBusy());
        }
        UUID owner = mon.owner();
        if (owner == null) {
            hint(petter, tick, Lang.tr("headpats.refuse.wild", mon.name()));
            return debug(InteractionResult.PASS, "wild");
        }
        PatData data = PatData.get(server);
        boolean own = owner.equals(petter.getUUID());
        if (!own && !allowsOthers(data, owner)) {
            hint(petter, tick, Lang.tr("headpats.refuse.not_allowed", mon.name()));
            return debug(InteractionResult.PASS, "owner {} doesn't allow others", owner);
        }
        if (mon.isInBattle() || platform.inBattle(petter)) {
            hint(petter, tick, Lang.tr("headpats.refuse.battle", mon.name()));
            return debug(InteractionResult.PASS, "in battle");
        }
        if (HeadpatsConfig.blacklisted(mon)) {
            hint(petter, tick, Lang.tr("headpats.refuse.blacklisted", mon.name()));
            return debug(InteractionResult.PASS, "blacklisted");
        }

        LAST_PAT_ENTITY.put(petter.getUUID(), new long[]{target.getId(), tick});
        String key = petter.getUUID() + "/" + mon.uuid();
        Integer last = LAST_PAT.get(key);
        if (last != null && tick - last < HeadpatsConfig.PAT_COOLDOWN_TICKS.get()) {
            return debug(InteractionResult.SUCCESS, "on pat cooldown");
        }
        LAST_PAT.put(key, tick);
        pet(petter, target, mon, owner, own, data);
        return debug(InteractionResult.SUCCESS, "petted {} ({})", mon.species(), mon.nature());
    }

    private static boolean gestureMatches(PetMon mon, ServerPlayer player, boolean sneaking) {
        Gesture gesture = HeadpatsConfig.GESTURE.get();
        return switch (gesture) {
            // A plain click when the mod doesn't use it; otherwise sneak + click, unless the mod uses only that one.
            case AUTO -> sneaking
                    ? !mon.modUsesSneakClick(player) || mon.modUsesPlainClick(player)
                    : !mon.modUsesPlainClick(player);
            case SNEAK_EMPTY_HAND -> sneaking;
            case EMPTY_HAND -> true;
            case STAND_EMPTY_HAND -> !sneaking;
        };
    }

    public static boolean allowsOthers(PatData data, UUID owner) {
        PatData.PlayerRecord record = data.findPlayer(owner);
        return record != null && record.allowOthers != null ? record.allowOthers : HeadpatsConfig.ALLOW_OTHERS_DEFAULT.get();
    }

    private static void hint(ServerPlayer player, int tick, Component message) {
        Integer last = LAST_HINT.get(player.getUUID());
        if (last == null || tick - last >= HINT_COOLDOWN_TICKS) {
            LAST_HINT.put(player.getUUID(), tick);
            player.displayClientMessage(message.copy().withStyle(ChatFormatting.GRAY), true);
        }
    }

    // The pat

    private static void pet(ServerPlayer petter, Entity entity, PetMon mon, UUID owner, boolean own, PatData data) {
        MinecraftServer server = petter.server;
        ServerLevel level = petter.serverLevel();
        RandomSource random = level.getRandom();
        int tick = server.getTickCount();

        // Count it.
        PatData.MonRecord record = data.mon(mon.uuid());
        record.owner = owner;
        record.name = mon.name().copy();
        ServerPlayer ownerPlayer = server.getPlayerList().getPlayer(owner);
        if (ownerPlayer != null) {
            record.ownerName = ownerPlayer.getGameProfile().getName();
        }
        record.pats++;
        PatData.PlayerRecord petterRecord = data.player(petter.getUUID());
        petterRecord.name = petter.getGameProfile().getName();
        petterRecord.patsGiven++;
        data.setDirty();

        // Friendship.
        Friendship result = Friendship.NONE;
        int gained = 0;
        if (!HeadpatsConfig.COSMETIC_ONLY.get() && (own || HeadpatsConfig.FRIENDSHIP_FROM_OTHERS.get()) && HeadpatsConfig.FRIENDSHIP_PER_PAT.get() > 0) {
            long today = LocalDate.now().toEpochDay();
            if (record.day != today) {
                record.day = today;
                record.friendshipToday = 0;
            }
            int cap = HeadpatsConfig.DAILY_FRIENDSHIP_CAP.get();
            long now = System.currentTimeMillis();
            int current = mon.friendship();
            int max = mon.maxFriendship();
            if (current >= max) {
                result = Friendship.MAXED;
            } else if (cap > 0 && record.friendshipToday >= cap) {
                result = Friendship.CAPPED;
            } else if (now - record.lastFriendshipAt < HeadpatsConfig.FRIENDSHIP_COOLDOWN_SECONDS.get() * 1000L) {
                result = Friendship.COOLDOWN;
            } else {
                int amount = Math.min(HeadpatsConfig.FRIENDSHIP_PER_PAT.get(), max - current);
                if (cap > 0) {
                    amount = Math.min(amount, cap - record.friendshipToday);
                }
                mon.setFriendship(current + amount);
                gained = Math.max(0, mon.friendship() - current);
                record.friendshipToday += gained;
                record.lastFriendshipAt = now;
                result = gained > 0 ? Friendship.GAINED : Friendship.MAXED;
            }
        }

        // Hearts, sound, a hop and a look.
        petter.swing(InteractionHand.MAIN_HAND, true);
        double top = entity.getY() + entity.getBbHeight() + 0.4;
        double spread = Math.max(0.4, entity.getBbWidth() * 0.5);
        int hearts = HeadpatsConfig.HEARTS.get();
        if (hearts > 0) {
            level.sendParticles(ParticleTypes.HEART, entity.getX(), top, entity.getZ(), hearts, spread, 0.15, spread, 0.02);
        }
        SoundEvent sound = sound(HeadpatsConfig.SOUND.get());
        if (sound != null) {
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, SoundSource.NEUTRAL,
                    HeadpatsConfig.SOUND_VOLUME.get().floatValue(), 1.0F + random.nextFloat() * 0.35F);
        }
        if (HeadpatsConfig.CRY.get()) {
            Integer lastCry = LAST_CRY.get(mon.uuid());
            if (lastCry == null || tick - lastCry >= CRY_COOLDOWN_TICKS) {
                LAST_CRY.put(mon.uuid(), tick);
                mon.cry(entity);
            }
        }
        if (HeadpatsConfig.LOOK_AT_PLAYER.get()) {
            lookAt(entity, petter);
        }
        if (HeadpatsConfig.HOP.get() && entity.onGround() && !entity.isVehicle() && !entity.isPassenger()
                && !entity.isNoGravity() && !entity.isInWater()) {
            entity.setDeltaMovement(entity.getDeltaMovement().add(0, 0.32, 0));
            entity.hurtMarked = true;
        }

        // The line.
        HeadpatsConfig.MessageStyle style = HeadpatsConfig.MESSAGE_STYLE.get();
        if (style != HeadpatsConfig.MessageStyle.NONE) {
            MutableComponent line = reaction(mon, petter, random).withStyle(s -> s.withColor(PINK));
            if (HeadpatsConfig.SHOW_FRIENDSHIP_GAIN.get()) {
                switch (result) {
                    case GAINED -> line.append(Component.literal("  ")).append(Lang.tr("headpats.friendship.gained", gained).withStyle(ChatFormatting.RED));
                    case CAPPED -> line.append(Component.literal("  ")).append(Lang.tr("headpats.friendship.capped").withStyle(ChatFormatting.GRAY));
                    case MAXED -> line.append(Component.literal("  ")).append(Lang.tr("headpats.friendship.max").withStyle(ChatFormatting.GOLD));
                    default -> {
                    }
                }
            }
            if (style == HeadpatsConfig.MessageStyle.ACTION_BAR) {
                petter.displayClientMessage(line, true);
            } else {
                petter.sendSystemMessage(line);
            }
        }

        // Tell the owner.
        if (!own && ownerPlayer != null && HeadpatsConfig.NOTIFY_OWNER.get()) {
            String notifyKey = owner + "/" + petter.getUUID();
            long now = System.currentTimeMillis();
            Long lastNotify = LAST_NOTIFY.get(notifyKey);
            if (lastNotify == null || now - lastNotify >= HeadpatsConfig.NOTIFY_OWNER_COOLDOWN_SECONDS.get() * 1000L) {
                LAST_NOTIFY.put(notifyKey, now);
                ownerPlayer.sendSystemMessage(Lang.tr("headpats.owner.petted", petter.getDisplayName(), mon.name())
                        .withStyle(s -> s.withColor(PINK)));
            }
        }

        // Milestones.
        if (HeadpatsConfig.MILESTONES.get().stream().anyMatch(m -> m != null && m.longValue() == record.pats)) {
            celebrate(level, entity, petter, ownerPlayer, mon, record, top, spread);
        }
    }

    private static MutableComponent reaction(PetMon mon, ServerPlayer petter, RandomSource random) {
        String prefix = "headpats.react." + mon.nature();
        int variants = Lang.variants(prefix);
        if (variants == 0) {
            prefix = "headpats.react.default";
            variants = Math.max(1, Lang.variants(prefix));
        }
        return Lang.tr(prefix + "." + (1 + random.nextInt(variants)), mon.name(), petter.getDisplayName());
    }

    private static void celebrate(ServerLevel level, Entity entity, ServerPlayer petter, @Nullable ServerPlayer owner, PetMon mon,
                                  PatData.MonRecord record, double top, double spread) {
        level.sendParticles(ParticleTypes.HEART, entity.getX(), top + 0.3, entity.getZ(), 30, spread * 2, 0.5, spread * 2, 0.1);
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, entity.getX(), top, entity.getZ(), 40, spread, 0.3, spread, 0.4);
        level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.9F, 1.2F);
        String count = format(record.pats);
        Component message = Lang.tr("headpats.milestone", mon.name(), count).withStyle(ChatFormatting.GOLD);
        petter.sendSystemMessage(message);
        if (owner != null && owner != petter) {
            owner.sendSystemMessage(message);
        }
        int broadcastFrom = HeadpatsConfig.BROADCAST_MILESTONES_FROM.get();
        if (broadcastFrom > 0 && record.pats >= broadcastFrom) {
            Component broadcast = Lang.tr("headpats.milestone.broadcast", record.ownerName, mon.name(), count).withStyle(ChatFormatting.GOLD);
            for (ServerPlayer player : petter.server.getPlayerList().getPlayers()) {
                if (player != petter && player != owner) {
                    player.sendSystemMessage(broadcast);
                }
            }
        }
    }

    private static void lookAt(Entity entity, ServerPlayer player) {
        Vec3 to = player.getEyePosition().subtract(entity.getEyePosition());
        float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
        entity.setYHeadRot(yaw);
        if (entity instanceof Mob mob) {
            // Cobblemon's AI steers the eyes through the brain's look target; Pixelmon's through the look control.
            mob.getBrain().setMemoryWithExpiry(MemoryModuleType.LOOK_TARGET, new EntityTracker(player, true), 40L);
            Scheduler.repeat(30, () -> {
                if (mob.isAlive() && player.isAlive() && mob.level() == player.level()) {
                    mob.getLookControl().setLookAt(player, 30.0F, 30.0F);
                }
            });
        }
    }

    @Nullable
    private static SoundEvent sound(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        ResourceLocation key = ResourceLocation.tryParse(id.trim());
        if (key == null) {
            return null;
        }
        SoundEvent known = BuiltInRegistries.SOUND_EVENT.get(key);
        // An id the server doesn't know may still be a sound the players have, from a resource pack.
        return Objects.requireNonNullElseGet(known, () -> SoundEvent.createVariableRangeEvent(key));
    }

    public static String format(long number) {
        return String.format("%,d", number);
    }

    /** Forgets cooldowns that no longer matter, every few minutes. */
    public static void cleanUp(int tick) {
        if (tick % 6000 != 0) {
            return;
        }
        int keep = Math.max(HeadpatsConfig.PAT_COOLDOWN_TICKS.get(), CRY_COOLDOWN_TICKS) + 20;
        LAST_PAT.values().removeIf(t -> tick - t > keep);
        LAST_CRY.values().removeIf(t -> tick - t > keep);
        LAST_HINT.values().removeIf(t -> tick - t > HINT_COOLDOWN_TICKS);
        LAST_PAT_ENTITY.values().removeIf(t -> tick - t[1] > 1);
        long now = System.currentTimeMillis();
        LAST_NOTIFY.values().removeIf(t -> now - t > 3_600_000L);
    }

    public static void reset() {
        LAST_PAT.clear();
        LAST_PAT_ENTITY.clear();
        LAST_HINT.clear();
        LAST_CRY.clear();
        LAST_NOTIFY.clear();
        Scheduler.clear();
    }
}
