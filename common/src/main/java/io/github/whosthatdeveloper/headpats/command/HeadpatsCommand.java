package io.github.whosthatdeveloper.headpats.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.whosthatdeveloper.headpats.config.HeadpatsConfig;
import io.github.whosthatdeveloper.headpats.core.Lang;
import io.github.whosthatdeveloper.headpats.core.PatData;
import io.github.whosthatdeveloper.headpats.core.PetHandler;
import io.github.whosthatdeveloper.headpats.platform.Perms;
import io.github.whosthatdeveloper.headpats.platform.PetMon;
import io.github.whosthatdeveloper.headpats.platform.Platform;
import io.github.whosthatdeveloper.headpats.platform.Platforms;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * {@code /headpats} and its subcommands:
 * <ul>
 *     <li>{@code allow} / {@code deny}: let other players pet your Pokémon, or stop them;</li>
 *     <li>{@code stats [player]}: pat counts and friendship for a party;</li>
 *     <li>{@code top}: the server leaderboard;</li>
 *     <li>{@code reload}, {@code admin setpats}, {@code admin reset}: for operators.</li>
 * </ul>
 */
public final class HeadpatsCommand {

    private static final int TOP_MONS = 10;
    private static final int TOP_PLAYERS = 5;

    private HeadpatsCommand() {
    }

    /**
     * Makes a fake player for {@code /headpats debug pet_as}, a development aid that only exists when the server runs
     * with {@code -Dheadpats.debug=true}: it pets the nearest Pokémon as another player, to try the social rules alone.
     */
    public static BiFunction<ServerLevel, GameProfile, ServerPlayer> fakePlayers = (level, profile) -> null;

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, Supplier<Path> configDir) {
        if (Boolean.getBoolean("headpats.debug")) {
            dispatcher.register(Commands.literal("headpats").then(Commands.literal("debug")
                    .requires(source -> Perms.check(source, Perms.ADMIN))
                    .then(Commands.literal("pet_as").then(Commands.argument("name", StringArgumentType.word())
                            .executes(HeadpatsCommand::petAs)))));
        }
        dispatcher.register(Commands.literal("headpats")
                .executes(HeadpatsCommand::help)
                .then(Commands.literal("allow")
                        .requires(source -> source.isPlayer() && Perms.check(source, Perms.ALLOW))
                        .executes(context -> setAllow(context, true)))
                .then(Commands.literal("deny")
                        .requires(source -> source.isPlayer() && Perms.check(source, Perms.ALLOW))
                        .executes(context -> setAllow(context, false)))
                .then(Commands.literal("stats")
                        .requires(source -> Perms.check(source, Perms.STATS))
                        .executes(context -> stats(context, context.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(source -> Perms.check(source, Perms.STATS_OTHERS))
                                .executes(context -> stats(context, EntityArgument.getPlayer(context, "player")))))
                .then(Commands.literal("top")
                        .requires(source -> Perms.check(source, Perms.TOP))
                        .executes(HeadpatsCommand::top))
                .then(Commands.literal("reload")
                        .requires(source -> Perms.check(source, Perms.ADMIN))
                        .executes(context -> {
                            Lang.load(configDir.get());
                            context.getSource().sendSuccess(() -> Lang.tr("headpats.command.reloaded"), true);
                            return 1;
                        }))
                .then(Commands.literal("admin")
                        .requires(source -> Perms.check(source, Perms.ADMIN))
                        .then(Commands.literal("setpats")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("slot", IntegerArgumentType.integer(1, 6))
                                                .then(Commands.argument("pats", LongArgumentType.longArg(0))
                                                        .executes(HeadpatsCommand::setPats)))))
                        .then(Commands.literal("reset")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(HeadpatsCommand::reset)))));
    }

    private static int help(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String how = switch (HeadpatsConfig.GESTURE.get()) {
            case AUTO -> Platforms.get() != null && Platforms.get().name().equals("Pixelmon")
                    ? "headpats.help.gesture.auto_pixelmon" : "headpats.help.gesture.auto";
            case SNEAK_EMPTY_HAND -> "headpats.help.gesture.sneak";
            case EMPTY_HAND, STAND_EMPTY_HAND -> "headpats.help.gesture.click";
        };
        source.sendSuccess(() -> Lang.tr("headpats.help.title").withStyle(s -> s.withColor(PetHandler.PINK).withBold(true)), false);
        source.sendSuccess(() -> Lang.tr(how), false);
        source.sendSuccess(() -> Lang.tr("headpats.help.commands"), false);
        return 1;
    }

    private static int setAllow(CommandContext<CommandSourceStack> context, boolean allow) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        PatData data = PatData.get(player.server);
        PatData.PlayerRecord record = data.player(player.getUUID());
        record.name = player.getGameProfile().getName();
        record.allowOthers = allow;
        data.setDirty();
        context.getSource().sendSuccess(() -> Lang.tr(allow ? "headpats.command.allow" : "headpats.command.deny")
                .withStyle(s -> s.withColor(PetHandler.PINK)), false);
        return 1;
    }

    private static int stats(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        CommandSourceStack source = context.getSource();
        Platform platform = Platforms.get();
        if (platform == null) {
            source.sendFailure(Lang.tr("headpats.command.no_platform"));
            return 0;
        }
        PatData data = PatData.get(player.server);
        List<PetMon> party = platform.party(player);
        source.sendSuccess(() -> Lang.tr("headpats.command.stats.header", player.getDisplayName())
                .withStyle(s -> s.withColor(PetHandler.PINK).withBold(true)), false);
        if (party.isEmpty()) {
            source.sendSuccess(() -> Lang.tr("headpats.command.stats.empty").withStyle(ChatFormatting.GRAY), false);
        }
        for (PetMon mon : party) {
            PatData.MonRecord record = data.findMon(mon.uuid());
            long pats = record == null ? 0 : record.pats;
            MutableComponent line = Lang.tr("headpats.command.stats.line", mon.name(),
                    pats(pats),
                    mon.friendship(), mon.maxFriendship());
            source.sendSuccess(() -> line.withStyle(ChatFormatting.GRAY), false);
        }
        PatData.PlayerRecord record = data.findPlayer(player.getUUID());
        long given = record == null ? 0 : record.patsGiven;
        boolean allows = PetHandler.allowsOthers(data, player.getUUID());
        MutableComponent toggle = Lang.tr(allows ? "headpats.command.stats.allowed" : "headpats.command.stats.denied")
                .withStyle(allows ? ChatFormatting.GREEN : ChatFormatting.RED);
        if (source.getPlayer() == player) {
            String command = allows ? "/headpats deny" : "/headpats allow";
            toggle.withStyle(s -> s.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(command))));
        }
        source.sendSuccess(() -> Lang.tr("headpats.command.stats.total", PetHandler.format(given), toggle).withStyle(ChatFormatting.GRAY), false);
        return party.size();
    }

    private static int top(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!HeadpatsConfig.LEADERBOARD.get()) {
            source.sendFailure(Lang.tr("headpats.command.top.disabled"));
            return 0;
        }
        PatData data = PatData.get(source.getServer());
        List<PatData.MonRecord> mons = data.topMons(TOP_MONS);
        List<PatData.PlayerRecord> players = data.topPlayers(TOP_PLAYERS);
        if (mons.isEmpty()) {
            source.sendSuccess(() -> Lang.tr("headpats.command.top.empty").withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        source.sendSuccess(() -> Lang.tr("headpats.command.top.mons").withStyle(s -> s.withColor(PetHandler.PINK).withBold(true)), false);
        for (int i = 0; i < mons.size(); i++) {
            PatData.MonRecord mon = mons.get(i);
            int rank = i + 1;
            source.sendSuccess(() -> Lang.tr("headpats.command.top.mon_line", rank, mon.name, mon.ownerName,
                    pats(mon.pats)).withStyle(rankColour(rank)), false);
        }
        source.sendSuccess(() -> Lang.tr("headpats.command.top.players").withStyle(s -> s.withColor(PetHandler.PINK).withBold(true)), false);
        for (int i = 0; i < players.size(); i++) {
            PatData.PlayerRecord player = players.get(i);
            int rank = i + 1;
            source.sendSuccess(() -> Lang.tr("headpats.command.top.player_line", rank, player.name,
                    pats(player.patsGiven)).withStyle(rankColour(rank)), false);
        }
        return mons.size();
    }

    /** "1 pat" or "12 pats", with the number in white. */
    private static MutableComponent pats(long count) {
        return Lang.tr(count == 1 ? "headpats.command.pats.one" : "headpats.command.pats.many",
                Component.literal(PetHandler.format(count)).withStyle(ChatFormatting.WHITE));
    }

    private static ChatFormatting rankColour(int rank) {
        return switch (rank) {
            case 1 -> ChatFormatting.GOLD;
            case 2 -> ChatFormatting.YELLOW;
            case 3 -> ChatFormatting.AQUA;
            default -> ChatFormatting.GRAY;
        };
    }

    private static int setPats(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        int slot = IntegerArgumentType.getInteger(context, "slot");
        long pats = LongArgumentType.getLong(context, "pats");
        Platform platform = Platforms.get();
        if (platform == null) {
            context.getSource().sendFailure(Lang.tr("headpats.command.no_platform"));
            return 0;
        }
        List<PetMon> party = platform.party(player);
        if (slot > party.size()) {
            context.getSource().sendFailure(Lang.tr("headpats.command.no_slot", slot));
            return 0;
        }
        PetMon mon = party.get(slot - 1);
        PatData data = PatData.get(player.server);
        PatData.MonRecord record = data.mon(mon.uuid());
        record.owner = player.getUUID();
        record.ownerName = player.getGameProfile().getName();
        record.name = mon.name().copy();
        record.pats = pats;
        data.setDirty();
        context.getSource().sendSuccess(() -> Lang.tr("headpats.command.setpats", mon.name(), PetHandler.format(pats)), true);
        return 1;
    }

    private static int petAs(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer real = context.getSource().getPlayerOrException();
        String name = StringArgumentType.getString(context, "name");
        ServerPlayer fake = fakePlayers.apply(real.serverLevel(),
                new GameProfile(UUID.nameUUIDFromBytes(("headpats-debug:" + name).getBytes(StandardCharsets.UTF_8)), name));
        Platform platform = Platforms.get();
        if (fake == null || platform == null) {
            context.getSource().sendFailure(Component.literal("No fake players or no platform here"));
            return 0;
        }
        Entity target = real.serverLevel().getEntities(real, real.getBoundingBox().inflate(8), e -> platform.of(e) != null)
                .stream().min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(real))).orElse(null);
        if (target == null) {
            context.getSource().sendFailure(Component.literal("No Pokémon within 8 blocks"));
            return 0;
        }
        fake.moveTo(real.getX(), real.getY(), real.getZ(), real.getYRot(), real.getXRot());
        fake.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        InteractionResult result = PetHandler.onInteract(fake, target, InteractionHand.MAIN_HAND);
        context.getSource().sendSuccess(() -> Component.literal(name + " right-clicked " + target.getName().getString() + ": " + result), false);
        return result == InteractionResult.SUCCESS ? 1 : 0;
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(context, "player");
        int cleared = PatData.get(player.server).reset(player.getUUID());
        context.getSource().sendSuccess(() -> Lang.tr("headpats.command.reset", player.getDisplayName(), cleared), true);
        return cleared;
    }
}
