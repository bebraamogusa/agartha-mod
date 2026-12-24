package com.agartha.client;

import com.agartha.registry.AgarthaSounds;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import com.agartha.teleport.AgarthaTeleport;
import com.agartha.transition.TransitionPayload.Phase;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;

public final class AgarthaTransitionScreen extends LevelLoadingScreen {
    static final RenderPipeline TRANSITION=RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
        .withLocation(Identifier.fromNamespaceAndPath("agartha","pipeline/transition"))
        .withFragmentShader(Identifier.fromNamespaceAndPath("agartha","core/transition")).build();
    private static final Identifier ENTER_ART=Identifier.fromNamespaceAndPath("agartha","textures/gui/transition_enter.png");
    private static final Identifier RETURN_ART=Identifier.fromNamespaceAndPath("agartha","textures/gui/transition_return.png");
    private static final int ART_WIDTH=1600,ART_HEIGHT=900;

    private final long id;
    private final ResourceKey<Level> origin;
    private final long started = Util.getMillis();
    private Phase phase = Phase.BUILDUP;
    private LevelLoadTracker tracker;
    private Reason reason = Reason.OTHER;
    private boolean receivingLevel;
    private boolean success;
    final boolean reduced;
    private Identifier expected;
    private long arrived;
    private SimpleSoundInstance sound;

    AgarthaTransitionScreen(long id, ResourceKey<Level> origin, Identifier expected, boolean reduced) {
        super(new LevelLoadTracker(), Reason.OTHER);
        this.id = id; this.expected = expected; this.reduced = reduced;
        this.origin = origin;
    }

    long id() {
        return id;
    }

    double elapsed() {
        return (Util.getMillis() - started) / 1000.0;
    }

    void startSound() {
        sound = SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.COPPER_BULB_TURN_ON, 1.4F, 0.18F);
        minecraft.getSoundManager().play(sound);
    }
    void stopSound() {
        if (sound != null) {
            minecraft.getSoundManager().stop(sound);
            sound = null;
        }
    }

    void receive(Phase phase, Identifier destination) { expected = destination;
        if (phase == Phase.ARRIVAL) {
            success = true;
        } else if (!success) {
            this.phase = phase;
        }
    }

    @Override
    public void update(LevelLoadTracker tracker, Reason reason) {
        super.update(tracker, reason);
        this.tracker = tracker;
        this.reason = reason;
        receivingLevel = true;
    }

    void advance() {
        if (minecraft.getConnection() == null || !minecraft.getConnection().isAcceptingMessages()
            || minecraft.player == null || minecraft.level == null) {
            AgarthaClient.end(false);
            return;
        }
        if (!minecraft.player.isAlive() || minecraft.screen != this) {
            AgarthaClient.end(true);
            return;
        }
        var dimension = minecraft.level.dimension();
        if (!dimension.equals(origin) && !(dimension.identifier().equals(expected) && phase != Phase.BUILDUP)) {
            AgarthaClient.end(true);
            return;
        }
        if (elapsed() > 24.0) {
            minecraft.gui.getChat().addClientSystemMessage(Component.translatable("transition.agartha.timeout"));
            AgarthaClient.end(true);
            return;
        }
        if (success && arrived == 0 && receivingLevel && tracker.isLevelReady()
            && dimension.identifier().equals(expected)) {
            arrived = Util.getMillis();
            phase = Phase.ARRIVAL;
            var player = minecraft.player;
            for (int i = 0; i < (reduced ? 0 : 12); i++) {
                double a = i * Math.PI / 6;
                double r = 1.4 + (i % 4) * 0.45;
                minecraft.level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD,
                    player.getX() + r * Math.cos(a), player.getY() + 0.3 + i % 7 * 0.23,
                    player.getZ() + r * Math.sin(a), 0.004 * Math.cos(a), 0.025, 0.004 * Math.sin(a));
            }
            stopSound();
            sound = SimpleSoundInstance.forLocalAmbience(AgarthaSounds.ARRIVAL.get(), 1.0F, 0.28F);
            minecraft.getSoundManager().play(sound);
        }
        if (arrived != 0 && Util.getMillis() - arrived >= 650) {
            AgarthaClient.end(true);
        }
    }

    Screen fallbackScreen() {
        if (receivingLevel && tracker != null && !tracker.isLevelReady()
            && minecraft.level != null && minecraft.player != null && minecraft.player.isAlive()
            && minecraft.getConnection() != null && minecraft.getConnection().isAcceptingMessages()) {
            return new LevelLoadingScreen(tracker, reason);
        }
        return null;
    }

    float strength() {
        if (arrived != 0) {
            return 1.0F - smooth((Util.getMillis() - arrived) / 650.0F);
        }
        return smooth((float)elapsed() / 1.1F);
    }

    @Override
    public void tick() {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean isInGameUi() {
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            AgarthaClient.end(true);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        AgarthaClient.end(true);
    }

    @Override
    public void removed() {
        AgarthaClient.end(false);
    }

    @Override
    public Component getNarrationMessage() {
        return Component.translatable("transition.agartha.title").append(". ")
            .append(Component.translatable("transition.agartha.calling"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {

        minecraft.gui.extractDeferredSubtitles();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        float time=(float)elapsed();
        // Keep the real transfer/arrival timeline. Fade live terrain to opaque ink before showing
        // artwork, then fade artwork to ink before revealing the actual destination.
        float entryTime=arrived==0?time:(arrived-started)/1000F;
        float release=arrived==0?0F:Math.clamp((Util.getMillis()-arrived)/650F,0F,1F);
        float matte=smooth(entryTime/.30F)*(1F-smooth((release-.56F)/.44F));
        float show=smooth((entryTime-.30F)/.62F)*(1F-smooth(release/.55F));
        float frost=smooth(entryTime/.35F)*(1F-show*.7F)*(1F-smooth((release-.56F)/.44F));
        float titleAlpha=Math.max(show,matte*.9F);
        boolean home = origin.equals(AgarthaTeleport.AGARTHA_LEVEL);
        int edge = home ? 0xFFEAC8 : 0xB1E2ED;
        if(width<=0 || height<=0)return;
        // Opaque matte at every nonzero artwork frame. No forest/can ghosting through the scene.
        graphics.fill(0,0,width,height,color(0x091725,matte));
        graphics.fillGradient(0,0,width,height/4,color(edge,frost*.16F),color(edge,0));
        graphics.fillGradient(0,height*3/4,width,height,color(edge,0),color(edge,frost*.13F));

        // Aspect-cover crop: no distorted architecture, black bars, or UVs outside the source.
        // Centre framing preserves the inner sun/sanctuary and return gate on atypical displays.
        int srcWidth=ART_WIDTH,srcHeight=ART_HEIGHT;
        if((long)width*ART_HEIGHT>(long)height*ART_WIDTH)
            srcHeight=Math.clamp((int)Math.round(ART_WIDTH*height/(double)width),1,ART_HEIGHT);
        else srcWidth=Math.clamp((int)Math.round(ART_HEIGHT*width/(double)height),1,ART_WIDTH);
        int sx=(ART_WIDTH-srcWidth)/2,sy=home?(ART_HEIGHT-srcHeight)/2:Math.min(20,(ART_HEIGHT-srcHeight)/2);
        int opacity=(int)(Math.clamp(show,0F,1F)*255F);
        if(opacity>0){
            int rgba;
            if(reduced)rgba=color(0xffffff,show);
            else{
                // Phase is circular, no discontinuous flash at wrap; shader alone decodes RGB.
                int phaseByte=(int)(Math.floorMod(Util.getMillis()-started,4200L)*255L/4200L);
                int amount=(int)(show*255F);
                rgba=color((phaseByte<<16)|(amount<<8)|(home?255:0),show);
            }
            graphics.blit(reduced?RenderPipelines.GUI_TEXTURED:TRANSITION,home?RETURN_ART:ENTER_ART,
                0,0,sx,sy,width,height,srcWidth,srcHeight,ART_WIDTH,ART_HEIGHT,rgba);
        }
        // Localized status never baked into the artwork. No fictional percentage or timer.
        int titleY=Math.max(2,height-Math.max(34,Math.min(58,height/6)));
        graphics.fillGradient(0,Math.max(0,titleY-22),width,height,color(0x07121F,0),color(0x07121F,titleAlpha*.90F));
        int available=Math.max(1,width-18);
        centered(graphics,home?"transition.agartha.home":"transition.agartha.title",
            titleY,available,color(0xFFF5DC,titleAlpha),1.4F);
        if(time>1.8F && titleY+24<height)centered(graphics,"transition.agartha.wait",
            titleY+18,available,color(0xDEEFF3,titleAlpha*smooth((time-1.8F)/.4F)),1F);
    }
    private void centered(GuiGraphicsExtractor graphics, String key, int y, int availableWidth, int color,float desiredScale) {
        Component text = Component.translatable(key);
        float scale = Math.min(desiredScale, availableWidth / (float)Math.max(1, font.width(text)));
        graphics.pose().pushMatrix();
        graphics.pose().translate(width / 2.0F, y);
        graphics.pose().scale(scale, scale);
        graphics.centeredText(font, text, 0, 0, color);
        graphics.pose().popMatrix();
    }

    private static float smooth(float value) {
        float x = Math.clamp(value, 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    private static int color(int rgb, float opacity) {
        return ((int)(Math.clamp(opacity, 0.0F, 1.0F) * 255.0F) << 24) | rgb;
    }
}




