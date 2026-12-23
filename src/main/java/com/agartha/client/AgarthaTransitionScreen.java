package com.agartha.client;

import com.agartha.registry.AgarthaSounds;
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
        float time = (float)elapsed();
        float fade = arrived == 0 ? 1 : strength();
        float frost = smooth(time / 0.35F) * fade;
        float show = smooth((time - 0.30F) / 0.62F) * fade;
        int cx = width / 2;
        int horizon = height * 2 / 3;
        boolean home = origin.equals(AgarthaTeleport.AGARTHA_LEVEL);
        int edge = home ? 0xFFEAC8 : 0xB1E2ED;
        graphics.fillGradient(0, 0, width, height / 4, color(edge, frost * 0.44F), edge);
        graphics.fillGradient(0, height * 3 / 4, width, height, edge, color(edge, frost * 0.44F));
        graphics.fillGradient(0, 0, width, height, color(0x102436, show * 0.86F), color(0x416578, show * 0.8F));
        if (!reduced) {
            // Fixed crystalline edges grow once. No noise changes between frames.
            for (int i = 0; i < 36; i++) {
                int x = i * width / 36, right = (i + 1) * width / 36;
                int depth = (int)(height * frost * (4 + (i * 13 % 11)) / 100);
                graphics.fillGradient(x, 0, right, depth, color(edge, frost * .34F), edge);
                graphics.fillGradient(width-right, height-depth, width-x, height, edge, color(edge, frost * .34F));
            }
        }
        int radius = Math.max(6, height / 7);
        int cy = horizon - radius - height / 14;
        int sun = cx + (home ? radius : 0);
        int drift = reduced ? 0 : (int)((1 - smooth(time / 1.1F)) * height / 12);
        for (int k = 6; k > 0; k--) {
            int r = radius + k * radius / 8;
            for (int y = -r; y < r; y += 3) {
                int w = (int)Math.sqrt(r*r - y*y);
                graphics.fill(sun-w, cy+y+drift, sun+w, cy+y+drift+3, color(0xE2F8FF, show * .055F));
            }
        }
        for (int y = -radius; y <= radius; y++) {
            int w = (int)Math.sqrt(radius * radius - y * y);
            graphics.fill(sun - w, cy + y + drift, sun + w + 1, cy + y + drift + 1, color(0xFCFFFF, show));
        }
        int unit = Math.max(2, height / 50);
        for (int side = -1; side <= 1; side += 2) {
            int x = cx + side * (home ? 5 : 10) * unit;
            for (int i = 0; i < 4; i++) {
                int w = (4 - i) * unit / 2 + 1;
                graphics.fill(x - w, horizon - (i + 1) * 5 * unit, x + w, horizon, color(0x091725, show));
            }
            graphics.fill(x - 1, horizon - 24 * unit, x + 1, horizon, color(0x091725, show));
            graphics.fill(x - 1, horizon - 15 * unit, x + 1, horizon - 14 * unit, color(0xFFDA91, show));
        }
        for (int i = 0; i < 5; i++) {
            int w = (9 - i) * unit;
            graphics.fill(cx - w, horizon - (i + 1) * unit, cx + w, horizon, color(0x142C3C, show));
        }
        graphics.fillGradient(0, horizon, width, height, color(0x091725, show), color(0x091725, show * 0.7F));
        centered(graphics, home ? "transition.agartha.home" : "transition.agartha.title",
            horizon + 10, width - 18, color(0xFFF5DC, show));
        if (time > 1.8F) centered(graphics, "transition.agartha.wait",
            horizon + 26, width - 18, color(0xDEEFF3, show * smooth((time - 1.8F) / .4F)));
    }
    private void centered(GuiGraphicsExtractor graphics, String key, int y, int availableWidth, int color) {
        Component text = Component.translatable(key);
        float scale = Math.min(1.0F, availableWidth / (float)Math.max(1, font.width(text)));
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




