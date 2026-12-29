package dev.astralindustries.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.astralindustries.AstralIndustries;
import dev.astralindustries.rocket.BoardableRocketEntity;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.minecraft.resources.Identifier;

@EventBusSubscriber(modid = AstralIndustries.MOD_ID, value = Dist.CLIENT)
public final class RocketFlightOverlay {
    private static final int TRANSITION_TICKS = 18;
    private static final int ARRIVAL_GRACE_TICKS = 60;
    private static final KeyMapping SKIP_SCENE = new KeyMapping("key.astral_industries.skip_transit_scene",
            InputConstants.KEY_K, KeyMapping.Category.MISC);
    private static int stage;
    private static int transit;
    private static int descent;
    private static int veil;
    private static RocketTransitScene scene;
    private static boolean sceneSkipped;
    private static boolean cameraSkipped;
    private static int landedTicks;
    private static BoardableRocketEntity lastVehicle;
    private static int pendingTouchdown;
    private static int transferGrace;
    private static int moduleShot;
    private static boolean exteriorApplied;
    private static final java.util.Set<Identifier> EXTERIOR_HIDDEN = java.util.Set.of(
            VanillaGuiLayers.CROSSHAIR, VanillaGuiLayers.HOTBAR, VanillaGuiLayers.PLAYER_HEALTH,
            VanillaGuiLayers.ARMOR_LEVEL, VanillaGuiLayers.FOOD_LEVEL, VanillaGuiLayers.VEHICLE_HEALTH,
            VanillaGuiLayers.AIR_LEVEL, VanillaGuiLayers.CONTEXTUAL_INFO_BAR_BACKGROUND,
            VanillaGuiLayers.EXPERIENCE_LEVEL, VanillaGuiLayers.CONTEXTUAL_INFO_BAR,
            VanillaGuiLayers.SELECTED_ITEM_NAME, VanillaGuiLayers.EFFECTS,
            Identifier.fromNamespaceAndPath(AstralIndustries.MOD_ID, "oxygen_hud"));

    // Set only if the collision-aware camera really found an exterior view this frame.
    public static void exteriorApplied(boolean active) { exteriorApplied=active; }
    private static boolean hideExteriorControls() {
        var client=Minecraft.getInstance();
        return exteriorApplied && client.screen==null && client.level!=null && client.player!=null
                && client.getCameraEntity()==client.player && !cameraSkipped;
    }
    @SubscribeEvent public static void hideExteriorHand(RenderHandEvent event) {
        if(hideExteriorControls())event.setCanceled(true);
    }
    @SubscribeEvent public static void hideExteriorHud(RenderGuiLayerEvent.Pre event) {
        if(hideExteriorControls() && EXTERIOR_HIDDEN.contains(event.getName()))event.setCanceled(true);
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(SKIP_SCENE);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        boolean skip = false;
        while (SKIP_SCENE.consumeClick()) skip = true;
        if (client.getConnection() == null) {
            stage = 0;
            transit = 0;
            descent = 0;
            exteriorApplied=false; veil = 0; cameraSkipped=false; landedTicks=0; pendingTouchdown=0; lastVehicle=null;
            clearScene();
            return;
        }
        if (client.isPaused()) return;
        var rocket = client.player != null && client.player.getVehicle() instanceof BoardableRocketEntity flight ? flight : null;
        int priorDescent=descent;
        stage = rocket == null ? 0 : rocket.flightStage();
        transit = rocket == null ? 0 : rocket.transitSeconds();
        descent = rocket == null ? 0 : rocket.descentPercent();
        if(priorDescent>=90 && descent==0 && lastVehicle!=null && !cameraSkipped)pendingTouchdown=8;
        if(pendingTouchdown>0){pendingTouchdown--;if(rocket==null&&lastVehicle!=null&&!lastVehicle.isRemoved()&&lastVehicle.level()==client.level&&lastVehicle.descentPercent()==0&&client.player!=null&&client.player.distanceTo(lastVehicle)<7F&&!cameraSkipped){landedTicks=30;pendingTouchdown=0;}} else if(landedTicks>0)landedTicks--;
        if(rocket!=null)lastVehicle=rocket;
        if((landedTicks>0||pendingTouchdown>0) && (skip || client.options.keyUp.isDown() || client.options.keyDown.isDown() || client.options.keyLeft.isDown() || client.options.keyRight.isDown() || client.options.keyJump.isDown())){landedTicks=0;pendingTouchdown=0;}
        if(stage==0&&transit==0&&descent==0&&rocket==null&&transferGrace==0&&landedTicks==0&&pendingTouchdown==0){cameraSkipped=false;lastVehicle=null;}
        if(skip&&client.screen==null&&rocket!=null)cameraSkipped=true;
        veil = Math.clamp(veil + (transit > 0 ? 1 : -1), 0, TRANSITION_TICKS);
        if (client.screen instanceof net.minecraft.client.gui.screens.LevelLoadingScreen && isTravelLoading()) {
            transferGrace=ARRIVAL_GRACE_TICKS;
        } else if (transit > 0 && rocket != null) {
            if (scene == null || !scene.follows(rocket)) {
                clearScene();
                scene = RocketTransitScene.start(rocket);
            }
            transferGrace = ARRIVAL_GRACE_TICKS;
            if (scene != null) scene.tick(transit);
        } else if (scene != null && !sceneSkipped && rocket != null && scene.hasArrivedInModule(rocket)) {
            // The dimension loading screen can cover the HUD while the arrival vehicle starts descending.
            if (client.screen == null && ++moduleShot > RocketTransitScene.MODULE_SHOT_TICKS) clearScene();
        } else if (descent > 0 || moduleShot > 0 || transferGrace > 0 && --transferGrace == 0) {
            clearScene();
        }
        if (skip && client.screen == null && scene != null) {
            if (moduleShot > 0) clearScene();
            else sceneSkipped = true;
        }
    }

    public static boolean isTravelLoading(){
        var client=Minecraft.getInstance();
        return scene!=null && transferGrace>0 && client.getConnection()!=null && scene.matchesDestination(client.level);
    }
    public static void renderTravelLoading(GuiGraphicsExtractor gui,boolean measured,float progress){
        if(isTravelLoading()) scene.drawLoading(gui,measured,progress);
    }
    private static void clearScene() {
        scene = null;
        sceneSkipped = false;
        transferGrace = 0;
        moduleShot = 0;
    }

    @SubscribeEvent
    public static void render(RenderGuiEvent.Post event) {
        if (stage == 0 && descent == 0 && veil == 0 && landedTicks == 0) return;
        GuiGraphicsExtractor gui = event.getGuiGraphics();
        var client = Minecraft.getInstance();
        int width = gui.guiWidth();
        int height = gui.guiHeight();
        float partialTick = client.isPaused() ? 0.0F : client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        boolean showScene = client.screen == null && scene != null && !sceneSkipped && (transit > 0 || moduleShot > 0);
        if (showScene) {
            scene.draw(gui, partialTick, moduleShot);
            if (scene.eventideOutbound()) {drawEventideHud(gui,client,partialTick,width,height);return;}
            gui.nextStratum();
            gui.centeredText(client.font, scene.routeLabel(), width / 2, height - height / 9 - 12, 0xffe5edf1);
            gui.centeredText(client.font, Component.translatable("hud.astral_industries.rocket_skip_scene",
                    SKIP_SCENE.getTranslatedKeyMessage()), width / 2, height - height / 9 + 2, 0xff9fb9cb);
        } else if (veil > 0) {
            gui.fill(0, 0, width, height, (veil * 255 / TRANSITION_TICKS << 24) | 0x081421);
        }
        if (stage == 0 && descent == 0) {
            if (landedTicks > 0) {
                Component touchdown = Component.translatable("hud.astral_industries.rocket_touchdown");
                int panelWidth = Math.min(width - 12, Math.max(136, client.font.width(touchdown) + 16));
                int x0 = width >= panelWidth * 2 + 16 ? width - panelWidth - 8 : (width - panelWidth) / 2;
                int y = Math.max(8, height / 3);
                gui.fill(x0, y, x0 + panelWidth, y + 25, 0xe90b151d);
                gui.fill(x0, y, x0 + 2, y + 25, 0xff79e0d5);
                gui.centeredText(client.font, touchdown, x0 + panelWidth / 2, y + 8, 0xffe1ebed);
            }
            return;
        }

        int center = width / 2;
        int y = Math.max(8, height / 8);
        Component label = showScene && moduleShot > 0
                ? Component.translatable("hud.astral_industries.rocket_module_separation")
                : descent > 0
                ? Component.translatable(descent >= 72 ? "hud.astral_industries.rocket_braking" : "hud.astral_industries.rocket_descent")
                : stage < 0
                ? Component.translatable("hud.astral_industries.rocket_countdown", (-stage + 19) / 20)
                : transit > 0 ? Component.translatable("hud.astral_industries.rocket_transit", transit)
                : Component.translatable("hud.astral_industries.rocket_ascent");
        var font = client.font;
        boolean countdown=stage<0 && descent==0;
        int accent=descent>=72 || countdown ? 0xffffbf69 : 0xff79e0d5;
        int panelWidth=Math.min(width-12,Math.max(172,font.width(label)+32));
        int x0=center-panelWidth/2,x1=x0+panelWidth;
        int top=Math.max(6,height/15), bottom=top+(countdown?55:40);
        gui.fill(x0+2,top,x1-2,bottom,0xe90b151d);
        gui.fill(x0,top+2,x1,bottom-2,0xe90b151d);
        gui.fill(x0+3,top,x1-3,top+1,0xff506775);
        gui.fill(x0,top+3,x0+2,bottom-3,accent);
        gui.fill(x1-2,top+3,x1,bottom-3,accent);
        gui.text(font,"ASTRAL // FLIGHT",x0+8,top+5,0xffa0b9c4,false);
        if(countdown){
            String time=String.format(java.util.Locale.ROOT,"T-%02d",Math.max(0,(-stage+19)/20));
            gui.pose().pushMatrix();
            gui.pose().translate(center,top+16);
            gui.pose().scale(2,2);
            gui.centeredText(font,time,0,0,accent);
            gui.pose().popMatrix();
            gui.centeredText(font,Component.translatable("hud.astral_industries.rocket_ignition_sequence"),center,top+35,0xffe1ebed);
        }else{
            gui.centeredText(font,label,center,top+17,0xffe1ebed);
        }
        float progress = descent > 0 ? descent / 100.0F : stage < 0 ? 1.0F + (float) stage / BoardableRocketEntity.COUNTDOWN_TICKS
                : transit > 0 && scene != null ? scene.progress(partialTick)
                : (float) stage / BoardableRocketEntity.ASCENT_TICKS;
        int barLeft=x0+9,barWidth=panelWidth-18,barY=bottom-8;
        int filled=Math.round(barWidth*Math.clamp(progress,0F,1F));
        for(int segment=0;segment<12;segment++){
            int start=barLeft+segment*barWidth/12,end=barLeft+(segment+1)*barWidth/12-1;
            gui.fill(start,barY,end,barY+3,0xff354551);
            int completed=Math.min(barLeft+filled,end);
            if(completed>start)gui.fill(start,barY,completed,barY+3,accent);
        }
        if(!showScene && !cameraSkipped && client.screen==null)
            gui.centeredText(font,Component.translatable("hud.astral_industries.rocket_skip_scene",SKIP_SCENE.getTranslatedKeyMessage()),center,bottom+4,0xffa5bac4);

    }

    /** Compact Eventide-specific labels leave the horizon and vehicle open.
     * The seconds and progress are the same authoritative transit state. */
    private static void drawEventideHud(GuiGraphicsExtractor gui,Minecraft client,float partialTick,int w,int h){
        var font=client.font;int top=Math.max(5,h/18+4);
        gui.nextStratum();
        var label=scene.eventidePhase(partialTick,moduleShot);
        int textWidth=font.width(label)+14;
        gui.fill(6,top,6+textWidth,top+14,0xb5070d16);
        gui.text(font,label,12,top+3,0xffffd69b,false);
        if(transit>0){
            Component time=Component.translatable("hud.astral_industries.rocket_transit",transit);
            int tw=font.width(time)+12;
            gui.fill(w-tw-6,top,w-6,top+14,0xb5070d16);
            gui.text(font,time,w-tw,top+3,0xffdfe9ef,false);
            int bar=Math.min(95,Math.max(35,textWidth));
            gui.fill(6,top+16,6+bar,top+18,0xff354551);
            gui.fill(6,top+16,6+Math.round(bar*scene.progress(partialTick)),top+18,0xffffc575);
        }
        int y=h-Math.max(11,h/18-3);
        gui.text(font,scene.routeLabel(),8,y,0xffdce7ef,false);
        Component skip=Component.translatable("hud.astral_industries.rocket_skip_scene",SKIP_SCENE.getTranslatedKeyMessage());
        gui.text(font,skip,Math.max(w/2,w-font.width(skip)-8),y,0xffa0b8c9,false);
    }
    public static BoardableRocketEntity touchdownCameraVehicle(){
        var client=Minecraft.getInstance();
        return landedTicks>0 && lastVehicle!=null && !lastVehicle.isRemoved() && lastVehicle.level()==client.level && client.player!=null && client.player.distanceTo(lastVehicle)<7F ? lastVehicle:null;
    }
    public static boolean exteriorCameraEnabled(BoardableRocketEntity rocket){
        return !cameraSkipped && rocket.transitSeconds()==0 && (rocket.flightStage()!=0 || rocket.descentPercent()>0);
    }
    private RocketFlightOverlay() {}
}





