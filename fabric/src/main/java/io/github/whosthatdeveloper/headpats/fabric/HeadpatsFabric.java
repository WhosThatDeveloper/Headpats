package io.github.whosthatdeveloper.headpats.fabric;

import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry;
import io.github.whosthatdeveloper.headpats.Headpats;
import io.github.whosthatdeveloper.headpats.cobblemon.CobblemonPlatform;
import io.github.whosthatdeveloper.headpats.command.HeadpatsCommand;
import io.github.whosthatdeveloper.headpats.config.HeadpatsConfig;
import io.github.whosthatdeveloper.headpats.core.Lang;
import io.github.whosthatdeveloper.headpats.core.PetHandler;
import io.github.whosthatdeveloper.headpats.core.Scheduler;
import io.github.whosthatdeveloper.headpats.platform.Perms;
import io.github.whosthatdeveloper.headpats.platform.Platforms;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.InteractionResult;
import net.neoforged.fml.config.ModConfig;

/** The Fabric side: Cobblemon only, as Pixelmon is a NeoForge mod. */
public class HeadpatsFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        // The same config file, format and live reload as on NeoForge, through Forge Config API Port (bundled).
        NeoForgeConfigRegistry.INSTANCE.register(Headpats.MOD_ID, ModConfig.Type.SERVER, HeadpatsConfig.SPEC);
        Lang.load(FabricLoader.getInstance().getConfigDir());

        // Fabric calls this twice per click, once with the exact spot hit (hitResult) and once without, as vanilla
        // sends two packets. Only the second is where the entity's own right-click runs, so only that one counts.
        UseEntityCallback.EVENT.register((player, level, hand, entity, hitResult) ->
                hitResult != null ? InteractionResult.PASS : PetHandler.onInteract(player, entity, hand));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Scheduler.tick();
            PetHandler.cleanUp(server.getTickCount());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PetHandler.reset());
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) ->
                HeadpatsCommand.register(dispatcher, () -> FabricLoader.getInstance().getConfigDir()));
        // LuckPerms and other permission mods answer through the Fabric Permissions API (bundled); without one, the
        // operator level decides.
        Perms.set((player, node, level) -> Permissions.check(player, node, level));
        HeadpatsCommand.fakePlayers = FakePlayer::get;

        // fabric.mod.json requires Cobblemon, but check anyway so a missing one is a log line rather than a crash.
        Platforms.set(FabricLoader.getInstance().isModLoaded("cobblemon") ? new CobblemonPlatform() : null);
    }
}
