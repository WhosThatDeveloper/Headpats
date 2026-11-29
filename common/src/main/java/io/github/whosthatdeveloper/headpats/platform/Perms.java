package io.github.whosthatdeveloper.headpats.platform;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

/**
 * Permission checks. Each loader plugs in its permission system (NeoForge's PermissionAPI, or the Fabric Permissions
 * API that LuckPerms and friends implement); with none, the vanilla operator level decides.
 */
public final class Perms {

    /** Every player may pet. */
    public static final String PET = "headpats.pet";
    /** /headpats allow and /headpats deny. */
    public static final String ALLOW = "headpats.command.allow";
    public static final String STATS = "headpats.command.stats";
    /** /headpats stats &lt;player&gt; for someone else. */
    public static final String STATS_OTHERS = "headpats.command.stats.others";
    public static final String TOP = "headpats.command.top";
    /** /headpats reload and /headpats admin. */
    public static final String ADMIN = "headpats.command.admin";

    /** The operator level each node falls back to: 0 for everyone, 2 for operators. */
    public static int defaultLevel(String node) {
        return node.equals(STATS_OTHERS) || node.equals(ADMIN) ? 2 : 0;
    }

    public interface Checker {
        boolean check(ServerPlayer player, String node, int defaultLevel);
    }

    private static Checker checker = (player, node, level) -> player.hasPermissions(level);

    private Perms() {
    }

    public static void set(Checker newChecker) {
        checker = newChecker;
    }

    public static boolean check(ServerPlayer player, String node) {
        return checker.check(player, node, defaultLevel(node));
    }

    /** For commands: the console and command blocks go by their own operator level. */
    public static boolean check(CommandSourceStack source, String node) {
        ServerPlayer player = source.getPlayer();
        return player != null ? check(player, node) : source.hasPermission(defaultLevel(node));
    }
}
