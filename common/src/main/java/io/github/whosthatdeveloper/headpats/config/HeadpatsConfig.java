package io.github.whosthatdeveloper.headpats.config;

import io.github.whosthatdeveloper.headpats.platform.PetMon;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Locale;

/**
 * The server config, {@code config/headpats-server.toml}. It reloads by itself when the file changes.
 */
public final class HeadpatsConfig {

    public static final ModConfigSpec SPEC;

    // Gesture
    public static final ModConfigSpec.EnumValue<Gesture> GESTURE;
    public static final ModConfigSpec.BooleanValue REQUIRE_EMPTY_OFFHAND;
    public static final ModConfigSpec.IntValue PAT_COOLDOWN_TICKS;

    // Reaction
    public static final ModConfigSpec.EnumValue<MessageStyle> MESSAGE_STYLE;
    public static final ModConfigSpec.IntValue HEARTS;
    public static final ModConfigSpec.BooleanValue HOP;
    public static final ModConfigSpec.BooleanValue LOOK_AT_PLAYER;
    public static final ModConfigSpec.BooleanValue CRY;
    public static final ModConfigSpec.ConfigValue<String> SOUND;
    public static final ModConfigSpec.DoubleValue SOUND_VOLUME;

    // Friendship
    public static final ModConfigSpec.BooleanValue COSMETIC_ONLY;
    public static final ModConfigSpec.IntValue FRIENDSHIP_PER_PAT;
    public static final ModConfigSpec.IntValue FRIENDSHIP_COOLDOWN_SECONDS;
    public static final ModConfigSpec.IntValue DAILY_FRIENDSHIP_CAP;
    public static final ModConfigSpec.BooleanValue FRIENDSHIP_FROM_OTHERS;
    public static final ModConfigSpec.BooleanValue SHOW_FRIENDSHIP_GAIN;

    // Social
    public static final ModConfigSpec.BooleanValue ALLOW_OTHERS_DEFAULT;
    public static final ModConfigSpec.BooleanValue NOTIFY_OWNER;
    public static final ModConfigSpec.IntValue NOTIFY_OWNER_COOLDOWN_SECONDS;

    // Extras
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> MILESTONES;
    public static final ModConfigSpec.IntValue BROADCAST_MILESTONES_FROM;
    public static final ModConfigSpec.BooleanValue LEADERBOARD;

    // Limits
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BLACKLIST;

    public enum Gesture {
        /** Whichever empty-hand right-click the Pokémon mod doesn't use for that Pokémon. */
        AUTO,
        /** Sneak and right-click with an empty main hand. */
        SNEAK_EMPTY_HAND,
        /** Right-click with an empty main hand, sneaking or not. */
        EMPTY_HAND,
        /** Right-click with an empty main hand while not sneaking. */
        STAND_EMPTY_HAND
    }

    public enum MessageStyle {
        ACTION_BAR, CHAT, NONE
    }

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("gesture");
        GESTURE = builder
                .comment("How a player pets a Pokémon. Every gesture needs an empty main hand.",
                        "  AUTO (default): whichever right-click the Pokémon mod doesn't already use for that Pokémon, so",
                        "    nothing is lost. On Cobblemon that is a plain right-click (sneak + right-click still opens the",
                        "    interaction wheel). On Pixelmon it is a plain right-click, or sneak + right-click on a Pokémon",
                        "    you can ride (right-click still rides it).",
                        "  SNEAK_EMPTY_HAND: always sneak + right-click. Replaces Cobblemon's interaction wheel and Pixelmon's",
                        "    shoulder mounting for empty hands.",
                        "  EMPTY_HAND: right-click, sneaking or not. Replaces all of the above for empty hands.",
                        "  STAND_EMPTY_HAND: always a plain right-click. Replaces Pixelmon's riding for empty hands.")
                .defineEnum("gesture", Gesture.AUTO);
        REQUIRE_EMPTY_OFFHAND = builder
                .comment("Whether the off hand must be empty too.")
                .define("require_empty_offhand", false);
        PAT_COOLDOWN_TICKS = builder
                .comment("Ticks between two pats of the same Pokémon by the same player (20 ticks = 1 second). Clicks inside",
                        "this window are ignored, so spam-clicking doesn't flood the screen or the pat counter.")
                .defineInRange("pat_cooldown_ticks", 15, 0, 20 * 60);
        builder.pop();

        builder.push("reaction");
        MESSAGE_STYLE = builder
                .comment("Where the Pokémon's reaction line (it depends on its nature) goes: ACTION_BAR, CHAT or NONE.")
                .defineEnum("message_style", MessageStyle.ACTION_BAR);
        HEARTS = builder
                .comment("How many heart particles pop out per pat. 0 for none.")
                .defineInRange("hearts", 7, 0, 64);
        HOP = builder
                .comment("Whether the Pokémon does a little happy hop (only on the ground, never while ridden).")
                .define("hop", true);
        LOOK_AT_PLAYER = builder
                .comment("Whether the Pokémon turns to look at whoever petted it.")
                .define("look_at_player", true);
        CRY = builder
                .comment("Whether the Pokémon plays its own cry.")
                .define("cry", true);
        SOUND = builder
                .comment("An extra sound played on every pat, by id. Empty for none. Any sound the server knows works,",
                        "e.g. \"minecraft:entity.cat.purr\" or \"minecraft:block.amethyst_block.chime\".")
                .define("sound", "minecraft:block.amethyst_block.chime");
        SOUND_VOLUME = builder
                .comment("Volume of the extra sound.")
                .defineInRange("sound_volume", 0.7, 0.0, 4.0);
        builder.pop();

        builder.push("friendship");
        COSMETIC_ONLY = builder
                .comment("If true, pats never change friendship: hearts, lines and the pat counter only.")
                .define("cosmetic_only", false);
        FRIENDSHIP_PER_PAT = builder
                .comment("Friendship one pat gives, when it isn't on cooldown or capped.")
                .defineInRange("friendship_per_pat", 1, 0, 255);
        FRIENDSHIP_COOLDOWN_SECONDS = builder
                .comment("Seconds before the same Pokémon can gain friendship from a pat again. Pats in between still",
                        "show hearts and count; they just give no friendship.")
                .defineInRange("friendship_cooldown_seconds", 30, 0, 86400);
        DAILY_FRIENDSHIP_CAP = builder
                .comment("The most friendship one Pokémon can gain from pats per day (the server's local date). 0 for no cap.")
                .defineInRange("daily_friendship_cap", 10, 0, 1000);
        FRIENDSHIP_FROM_OTHERS = builder
                .comment("Whether pats from other players (when the owner allows them) give friendship too.")
                .define("friendship_from_others", true);
        SHOW_FRIENDSHIP_GAIN = builder
                .comment("Whether the reaction line ends with the friendship gained.")
                .define("show_friendship_gain", true);
        builder.pop();

        builder.push("social");
        ALLOW_OTHERS_DEFAULT = builder
                .comment("Whether other players may pet a player's Pokémon before that player has used /headpats allow or",
                        "/headpats deny. Off by default: each player opts in.")
                .define("allow_others_default", false);
        NOTIFY_OWNER = builder
                .comment("Whether the owner is told when someone else pets their Pokémon.")
                .define("notify_owner", true);
        NOTIFY_OWNER_COOLDOWN_SECONDS = builder
                .comment("Seconds between two such messages about the same petter, so a pat spree doesn't flood chat.")
                .defineInRange("notify_owner_cooldown_seconds", 10, 0, 3600);
        builder.pop();

        builder.push("extras");
        MILESTONES = builder
                .comment("Pat counts that get a celebration: a burst of hearts and a message.")
                .defineListAllowEmpty("milestones", List.of(10, 100, 500, 1000, 5000, 10000), () -> 100,
                        value -> value instanceof Integer i && i > 0);
        BROADCAST_MILESTONES_FROM = builder
                .comment("Milestones at or above this are announced to the whole server. 0 to never announce.")
                .defineInRange("broadcast_milestones_from", 1000, 0, Integer.MAX_VALUE);
        LEADERBOARD = builder
                .comment("Whether /headpats top (the most-petted Pokémon and the most generous petters) is available.")
                .define("leaderboard", true);
        builder.pop();

        builder.push("limits");
        BLACKLIST = builder
                .comment("Pokémon that can't be petted. Each entry is one of:",
                        "  a species name, like \"mewtwo\";",
                        "  a label, with #, like \"#legendary\", \"#mythical\", \"#ultra_beast\";",
                        "  \"spec:\" and a Pixelmon spec or Cobblemon properties string, like \"spec:shiny\".")
                .defineListAllowEmpty("blacklist", List.of(), () -> "", value -> value instanceof String);
        builder.pop();

        SPEC = builder.build();
    }

    private HeadpatsConfig() {
    }

    public static boolean blacklisted(PetMon mon) {
        for (String raw : BLACKLIST.get()) {
            String entry = raw.trim();
            if (entry.isEmpty()) {
                continue;
            }
            String lower = entry.toLowerCase(Locale.ROOT);
            if (lower.startsWith("spec:")) {
                if (mon.matchesSpec(entry.substring(5).trim())) {
                    return true;
                }
            } else if (lower.startsWith("#")) {
                if (mon.hasLabel(lower.substring(1))) {
                    return true;
                }
            } else if (lower.replace(" ", "").equals(mon.species().replace(" ", ""))) {
                return true;
            }
        }
        return false;
    }
}
