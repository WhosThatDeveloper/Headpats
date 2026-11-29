package io.github.whosthatdeveloper.headpats.neoforge;

import io.github.whosthatdeveloper.headpats.Headpats;
import io.github.whosthatdeveloper.headpats.command.HeadpatsCommand;
import io.github.whosthatdeveloper.headpats.config.HeadpatsConfig;
import io.github.whosthatdeveloper.headpats.core.Lang;
import io.github.whosthatdeveloper.headpats.core.PetHandler;
import io.github.whosthatdeveloper.headpats.core.Scheduler;
import io.github.whosthatdeveloper.headpats.platform.Perms;
import io.github.whosthatdeveloper.headpats.platform.Platform;
import io.github.whosthatdeveloper.headpats.platform.Platforms;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The NeoForge side: works with Pixelmon or Cobblemon, and prefers Pixelmon if both are installed. */
@Mod(Headpats.MOD_ID)
public class HeadpatsNeoForge {

    private static final Map<String, PermissionNode<Boolean>> NODES = new HashMap<>();

    static {
        for (String node : List.of(Perms.PET, Perms.ALLOW, Perms.STATS, Perms.STATS_OTHERS, Perms.TOP, Perms.ADMIN)) {
            int level = Perms.defaultLevel(node);
            NODES.put(node, new PermissionNode<>(Headpats.MOD_ID, node.substring(Headpats.MOD_ID.length() + 1), PermissionTypes.BOOLEAN,
                    (player, uuid, context) -> player != null && player.hasPermissions(level)));
        }
    }

    public HeadpatsNeoForge(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, HeadpatsConfig.SPEC);
        Lang.load(FMLPaths.CONFIGDIR.get());
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(HeadpatsNeoForge::detect));

        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, PlayerInteractEvent.EntityInteract.class, event -> {
            if (PetHandler.onInteract(event.getEntity(), event.getTarget(), event.getHand()) == InteractionResult.SUCCESS) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> {
            Scheduler.tick();
            PetHandler.cleanUp(event.getServer().getTickCount());
        });
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> PetHandler.reset());
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class,
                event -> HeadpatsCommand.register(event.getDispatcher(), () -> FMLPaths.CONFIGDIR.get()));
        NeoForge.EVENT_BUS.addListener(PermissionGatherEvent.Nodes.class, event -> event.addNodes(NODES.values().toArray(new PermissionNode<?>[0])));
        HeadpatsCommand.fakePlayers = FakePlayerFactory::get;
        Perms.set((player, node, level) -> {
            PermissionNode<Boolean> permission = NODES.get(node);
            return permission != null ? PermissionAPI.getPermission(player, permission) : player.hasPermissions(level);
        });
    }

    /** The platform classes are loaded by name, only once their mod is known to be there. */
    private static void detect() {
        Platform platform = null;
        try {
            if (ModList.get().isLoaded("pixelmon")) {
                platform = create("io.github.whosthatdeveloper.headpats.pixelmon.PixelmonPlatform");
            } else if (ModList.get().isLoaded("cobblemon")) {
                platform = create("io.github.whosthatdeveloper.headpats.cobblemon.CobblemonPlatform");
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            Headpats.LOGGER.error("Could not start the Pokémon platform; petting will do nothing", e);
        }
        Platforms.set(platform);
    }

    private static Platform create(String className) throws ReflectiveOperationException {
        return (Platform) Class.forName(className).getDeclaredConstructor().newInstance();
    }
}
