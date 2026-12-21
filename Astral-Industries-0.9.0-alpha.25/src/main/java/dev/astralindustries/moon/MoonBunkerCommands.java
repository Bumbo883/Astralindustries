package dev.astralindustries.moon;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Admin locator for the monumental research bunker: the custom anchor placement
 * is not visible to the vanilla structure locator, so this reports (and can
 * teleport to) the seed's three anchor chunks computed by the same math.
 */
public final class MoonBunkerCommands {
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("astral_bunker")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("anchors").executes(MoonBunkerCommands::anchors))
                .then(Commands.literal("tp")
                        .then(Commands.argument("index", IntegerArgumentType.integer(1, 3))
                                .executes(ctx -> tp(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "index"))))));
    }

    private static java.util.List<ChunkPos> anchorChunks(CommandSourceStack source) {
        return MoonAnchorPlacement.anchorsForSeed(source.getLevel().getSeed(), 1500, 3);
    }

    private static int anchors(CommandContext<CommandSourceStack> ctx) {
        var source = ctx.getSource();
        var pos = source.getPosition();
        var list = anchorChunks(source);
        for (int i = 0; i < list.size(); i++) {
            ChunkPos chunk = list.get(i);
            int bx = chunk.x() * 16;
            int bz = chunk.z() * 16;
            double dist = Math.sqrt(Math.pow(bx + 8 - pos.x, 2) + Math.pow(bz + 8 - pos.z, 2));
            int index = i + 1;
            source.sendSuccess(() -> Component.literal(
                    "Anchor " + index + ": chunk " + chunk.x() + "," + chunk.z()
                            + " block " + bx + "," + bz + " distance " + (long) dist), false);
        }
        return list.size();
    }

    private static int tp(CommandSourceStack source, int index) {
        try {
            ServerPlayer player = source.getPlayerOrException();
            var level = source.getLevel();
            if (!MoonSurvival.isMoon(level)) {
                source.sendFailure(Component.literal("astral_bunker tp only works on the Moon"));
                return 0;
            }
            ChunkPos chunk = anchorChunks(source).get(index - 1);
            BlockPos column = new BlockPos(chunk.x() * 16 + 8, 0, chunk.z() * 16 + 8);
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            player.teleportTo(level, surface.getX() + 0.5, surface.getY(), surface.getZ() + 0.5,
                    java.util.Set.of(), player.getYRot(), player.getXRot(), true);
            source.sendSuccess(() -> Component.literal("Teleported to bunker anchor " + index), false);
            return 1;
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            source.sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
    }

    private MoonBunkerCommands() {}
}
