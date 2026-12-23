package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.rocket.FlightSite;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class TitanRefineryClientQa {
    private static final BlockPos REFINERY = new BlockPos(200, 63, 83);
    private static int elapsed, frame;
    private static boolean moved;
    private static boolean enteredBackupScreen;
    private static String screenLabel;
    private static volatile boolean crafted;

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("astral.titanRefineryClientQa")) return;
        var mc = Minecraft.getInstance();
        if (++elapsed > 2400) { mc.stop(); return; }
        if (mc.screen != null && mc.player == null) {
            String label = mc.screen.getClass().getSimpleName() + ": " + mc.screen.getTitle().getString();
            if (!label.equals(screenLabel)) {
                screenLabel = label;
                org.slf4j.LoggerFactory.getLogger(TitanRefineryClientQa.class).info("Capture client screen: {}", label);
            }
            if (!enteredBackupScreen && mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen) {
                for (var child : mc.screen.children()) {
                    if (child instanceof net.minecraft.client.gui.components.Button button
                            && button.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents text
                            && text.getKey().equals("selectWorld.backupJoinSkipButton")) {
                        enteredBackupScreen = true;
                        button.onPress(new net.minecraft.client.input.KeyEvent(257, 0, 0));
                        break;
                    }
                }
            }
        }
        if (!mc.isGameLoadFinished() || mc.player == null || mc.getSingleplayerServer() == null) return;
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        if (!moved) {
            moved = true;
            mc.options.hideGui = true;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                var titan = server.getLevel(ResourceKey.create(Registries.DIMENSION, FlightSite.TITAN.dimension()));
                if (player != null && titan != null) {
                    player.setGameMode(GameType.SPECTATOR);
                    player.teleportTo(titan, 200.5, 72, 98, Set.of(), 180, 38, true);
                }
            });
        }
        if (mc.level == null || !mc.level.dimension().identifier().equals(FlightSite.TITAN.dimension())) return;
        frame++;
        if (frame == 110) capture(mc, "01-titan-field-station-and-lake.png");
        if (frame == 150) {
            mc.options.hideGui = false;
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player == null) return;
                stageRefinery(player);
            });
        }
        if (frame == 220 && mc.screen != null) capture(mc, "02-polymer-refinery-output.png");
        if (frame == 255) {
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player != null) stageCrafting(player);
            });
        }
        if (frame == 320 && crafted && mc.screen != null) capture(mc, "03-reinforced-tank-survival-crafting.png");
        if (frame == 350 && crafted) {
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(uuid);
                if (player != null && player.containerMenu instanceof CraftingMenu menu) {
                    menu.clicked(0, 0, ContainerInput.PICKUP, player);
                    if (menu.getCarried().is(FluidNetwork.REINFORCED_TANK.get().asItem())) {
                        org.slf4j.LoggerFactory.getLogger(TitanRefineryClientQa.class)
                                .info("Real Survival crafting result taken: {}", menu.getCarried());
                    }
                    player.closeContainer();
                }
            });
        }
        if (frame == 390) mc.stop();
    }

    private static void stageRefinery(ServerPlayer player) {
        var level = (net.minecraft.server.level.ServerLevel) player.level();
        if (!(level.getBlockEntity(REFINERY) instanceof MachineEntity refinery)) return;
        player.setGameMode(GameType.SURVIVAL);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(AstralContent.PRESSURE_HELMET.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AstralContent.PRESSURIZED_THERMAL_CHESTPLATE.get()));
        player.teleportTo(200.5, 63.05, 84.6);
        MoonSurvival.setOxygen(player, 12_000);
        var methane = FluidResource.of(MethaneFluids.STILL.get());
        try (Transaction tx = Transaction.openRoot()) {
            if (refinery.fluidTanks().insert(methane, 8_000, tx) != 8_000
                    || refinery.energy().insert(800, tx) != 800 || refinery.energy().insert(800, tx) != 800) return;
            tx.commit();
        }
        for (int i = 0; i < 200; i++) refinery.tick();
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, owner) -> new MachineMenu(id, inventory, refinery), MachinesName.title(refinery)),
                buf -> buf.writeEnum(refinery.kind()));
    }

    private static void stageCrafting(ServerPlayer player) {
        var level = (net.minecraft.server.level.ServerLevel) player.level();
        if (!(level.getBlockEntity(REFINERY) instanceof MachineEntity refinery)) return;
        var polymer = refinery.inventory().removeItem(1, 2);
        if (!polymer.is(AstralContent.TITAN_POLYMER.get()) || polymer.getCount() != 2) return;
        player.closeContainer();
        BlockPos table = REFINERY.west();
        var block = level.getBlockState(table);
        if (!block.is(Blocks.CRAFTING_TABLE)) {
            table = REFINERY.east();
            block = level.getBlockState(table);
        }
        if (!block.is(Blocks.CRAFTING_TABLE)) return;
        player.openMenu(block.getMenuProvider(level, table));
        if (!(player.containerMenu instanceof CraftingMenu menu)) return;
        for (int slot : new int[]{1,3,7,9}) menu.getSlot(slot).set(new ItemStack(Items.IRON_INGOT));
        for (int slot : new int[]{4,6}) menu.getSlot(slot).set(new ItemStack(Items.GLASS));
        for (int slot : new int[]{2,8}) menu.getSlot(slot).set(polymer.copyWithCount(1));
        menu.slotsChanged(menu.getSlot(1).container);
        crafted = menu.getSlot(0).getItem().is(FluidNetwork.REINFORCED_TANK.get().asItem());
    }

    private static void capture(Minecraft mc, String filename) {
        Screenshot.grab(mc.gameDirectory, filename, mc.getMainRenderTarget(), 1,
                message -> org.slf4j.LoggerFactory.getLogger(TitanRefineryClientQa.class).info("Titan capture: {}", message.getString()));
    }

    private static final class MachinesName {
        static net.minecraft.network.chat.Component title(MachineEntity refinery) {
            return refinery.getBlockState().getBlock().getName();
        }
    }
}
