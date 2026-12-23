package dev.astralindustries.industrial;

import dev.astralindustries.AstralIndustries;
import dev.astralindustries.moon.MoonSurvival;
import dev.astralindustries.registry.AstralContent;
import dev.astralindustries.rocket.FlightSite;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class TitanPocketClientQa {
    private static int clock, frame;
    private static boolean opened, moved;
    private static boolean early, active, clear, reentry;
    private static float initialHealth;
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(TitanPocketClientQa.class);

    @SubscribeEvent
    static void tick(ClientTickEvent.Post ignored) {
        if (!Boolean.getBoolean("astral.qa.titanPocketCapture")) return;
        var mc = Minecraft.getInstance();
        if (++clock > 2400) { mc.stop(); return; }
        if (!opened && mc.screen instanceof BackupConfirmScreen) {
            for (var child : mc.screen.children()) {
                if (child instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents t
                        && t.getKey().equals("selectWorld.backupJoinSkipButton")) {
                    opened = true;
                    button.onPress(new KeyEvent(257, 0, 0));
                    break;
                }
            }
        }
        if (!mc.isGameLoadFinished() || mc.player == null || mc.getSingleplayerServer() == null) return;
        if (!moved) {
            moved = true;
            move(mc, false, false);
        }
        if (mc.level == null || FlightSite.at(mc.level) != FlightSite.TITAN) return;
        frame++;
        if (frame == 80) capture(mc, "01-titan-vent-approach.png");
        if (frame == 100) { initialHealth = mc.player.getHealth(); move(mc, true, true); }
        if (frame == 118) {
            early = !mc.player.hasEffect(MobEffects.SLOWNESS);
            capture(mc, "02-titan-pocket-warning.png");
        }
        if (frame == 185) {
            active = mc.player.hasEffect(MobEffects.SLOWNESS);
            capture(mc, "03-titan-pocket-slowness.png");
            move(mc, false, true);
        }
        if (frame == 215) {
            clear = !mc.player.hasEffect(MobEffects.SLOWNESS);
            move(mc, true, true);
        }
        if (frame == 235) reentry = !mc.player.hasEffect(MobEffects.SLOWNESS);
        if (frame == 245) {
            LOG.info("TITAN_POCKET_CLIENT_RESULT warningWithoutSlow={} slowAfterWarning={} clearedOutside={} reentryGrace={} healthUnchanged={}",
                    early, active, clear, reentry, initialHealth == mc.player.getHealth());
            mc.stop();
        }
    }

    private static void move(Minecraft mc, boolean inside, boolean survival) {
        var server = mc.getSingleplayerServer();
        var id = mc.player.getUUID();
        int x = Integer.getInteger("astral.qa.pocketX", 0);
        int y = Integer.getInteger("astral.qa.pocketY", 0);
        int z = Integer.getInteger("astral.qa.pocketZ", 0);
        server.execute(() -> {
            var player = server.getPlayerList().getPlayer(id);
            var titan = server.getLevel(ResourceKey.create(Registries.DIMENSION, FlightSite.TITAN.dimension()));
            if (player == null || titan == null || !titan.getBlockState(new BlockPos(x, y, z)).is(TitanChemicalPocket.VENT.get())) return;
            player.setGameMode(survival ? GameType.SURVIVAL : GameType.SPECTATOR);
            if (survival) {
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(AstralContent.PRESSURE_HELMET.get()));
                player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(AstralContent.PRESSURIZED_THERMAL_CHESTPLATE.get()));
                player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(AstralContent.PRESSURE_LEGGINGS.get()));
                player.setItemSlot(EquipmentSlot.FEET, new ItemStack(AstralContent.PRESSURE_BOOTS.get()));
                MoonSurvival.setOxygen(player, 12_000);
            }
            int destZ = inside ? z : z + 7;
            int destY = inside ? y + 1 : titan.getHeight(Heightmap.Types.MOTION_BLOCKING, x, destZ);
            player.teleportTo(titan, x+.5, destY + (survival ? .02 : 2.5), destZ+.5, Set.of(), 180, (inside ? 3 : 19), true);
        });
    }

    private static void capture(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1,
                message -> LOG.info("Titan pocket capture: {}", message.getString()));
    }
}
