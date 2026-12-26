package doggytalents.client.debug;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import doggytalents.DoggyEntityTypes;
import doggytalents.common.entity.Dog;
import doggytalents.common.entity.anim.DogWalkAnimationState;
import doggytalents.common.entity.anim.DogWalkAnimationState.WalkState;

import java.lang.reflect.Field;
import java.util.function.DoubleConsumer;
import java.util.function.Function;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;

public class WalkAnimDebugScreen extends Screen {

    private final Dog dummyDog;

    // Camera orbit state (decoupled from dummyDog's yaw)
    private float cameraYRot = 135.0f;
    private float cameraXRot = -10.0f;
    private float zoom = 75.0f;
    private boolean isDraggingDog = false;

    // Mock simulation inputs
    private float mockRawDeltaMove = 0.0f;
    private float turnVelPerTick = 0.0f;
    private float mockDogYaw = 0.0f;

    // Widget refs updated by preset/reset buttons
    private DoubleSlider speedSlider;
    private DoubleSlider turnSlider;
    private DoubleSlider pticksSlider;
    private DoubleSlider timeScaleSlider;
    private Button pauseButton;

    private final DebugSimTimer simTimer = DebugSimTimer.create(
        20.0f, net.minecraft.Util.getMillis(), 10);

    public WalkAnimDebugScreen(ClientLevel clientLevel) {
        super(Component.literal("Walk/Gallop Dynamic Lab"));
        this.dummyDog = DoggyEntityTypes.DOG.get().create(clientLevel);
        if (this.dummyDog != null) {
            this.dummyDog.setNoAi(true);
            this.dummyDog.setOnGround(true);
            this.dummyDog.setYRot(0.0f);
            this.dummyDog.yRotO = 0.0f;
            this.dummyDog.yBodyRot = 0.0f;
            this.dummyDog.yBodyRotO = 0.0f;
            this.dummyDog.yHeadRot = 0.0f;
            this.dummyDog.yHeadRotO = 0.0f;
        }
    }

    public static void open() {
        var mc = Minecraft.getInstance();
        if (mc.level == null)
            return;
        mc.setScreen(new WalkAnimDebugScreen(mc.level));
    }

    @Override
    protected void init() {
        int x = 12;
        int w = 164;
        int half_w = 80;
        int gap = 4;
        int y = 20;

        // Movement & turn inputs
        this.speedSlider = this.addRenderableWidget(new DoubleSlider(
            x, y, w, 20, 0.0, 0.50, this.mockRawDeltaMove,
            val -> this.mockRawDeltaMove = (float) val,
            val -> Component.literal(String.format("Move: %.3f", val))
        ));
        y += 22;

        this.turnSlider = this.addRenderableWidget(new DoubleSlider(
            x, y, w, 20, -40.0, 40.0, this.turnVelPerTick,
            val -> this.turnVelPerTick = (float) val,
            val -> Component.literal(String.format("Turn/t: %.1f deg", val))
        ));
        y += 22;

        // Gait presets (0.20 is the runningValue threshold in DogWalkAnimationState)
        this.addRenderableWidget(Button.builder(Component.literal("Stop (0)"), btn -> setMockSpeed(0.0f))
            .bounds(x, y, half_w, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Trot (0.12)"), btn -> setMockSpeed(0.12f))
            .bounds(x + half_w + gap, y, half_w, 20).build());
        y += 22;

        this.addRenderableWidget(Button.builder(Component.literal("Run (0.30)"), btn -> setMockSpeed(0.30f))
            .bounds(x, y, half_w, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Burst (0.45)"), btn -> setMockSpeed(0.45f))
            .bounds(x + half_w + gap, y, half_w, 20).build());
        y += 26;

        // Timer controls
        this.timeScaleSlider = this.addRenderableWidget(new DoubleSlider(
            x, y, w, 20, 0.05, 3.0, this.simTimer.timeScale(),
            val -> this.simTimer.setTimeScale((float) val),
            val -> Component.literal(String.format("Time Scale: %.2fx", val))
        ));
        y += 22;

        this.addRenderableWidget(Button.builder(Component.literal("0.2x Slow"), btn -> setTimeScale(0.2f))
            .bounds(x, y, half_w, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("1.0x Norm"), btn -> setTimeScale(1.0f))
            .bounds(x + half_w + gap, y, half_w, 20).build());
        y += 22;

        this.pticksSlider = this.addRenderableWidget(new DoubleSlider(
            x, y, w, 20, 0.0, 1.0, this.simTimer.pticks(),
            val -> this.simTimer.setPTicks((float) val),
            val -> Component.literal(String.format("Paused pticks: %.2f", val))
        ));
        this.pticksSlider.active = this.simTimer.isPaused();
        y += 26;

        // Playback controls
        this.pauseButton = this.addRenderableWidget(Button.builder(pauseLabel(), btn -> togglePause())
            .bounds(x, y, half_w, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Step +1t"), btn -> {
            if (!this.simTimer.isPaused())
                togglePause();
            stepSimulation();
        }).bounds(x + half_w + gap, y, half_w, 20).build());
        y += 22;

        // Utility resets
        this.addRenderableWidget(Button.builder(Component.literal("Zero Turn"), btn -> {
            this.turnVelPerTick = 0.0f;
            this.turnSlider.setRealValue(0.0);
        }).bounds(x, y, half_w, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Reset Cam"), btn -> {
            this.cameraYRot = 135.0f;
            this.cameraXRot = -10.0f;
            this.zoom = 75.0f;
        }).bounds(x + half_w + gap, y, half_w, 20).build());
        y += 22;
        this.addRenderableWidget(Button.builder(Component.literal("2D Cam"), btn -> {
            this.cameraYRot = -90.0f;
            this.cameraXRot = 0f;
            this.zoom = 154f;
        }).bounds(x, y, half_w, 20).build());

    }

    private void setMockSpeed(float val) {
        this.mockRawDeltaMove = val;
        this.speedSlider.setRealValue(val);
    }

    private void setTimeScale(float scale) {
        this.simTimer.setTimeScale(scale);
        this.timeScaleSlider.setRealValue(this.simTimer.timeScale());
    }

    private void togglePause() {
        final boolean updated_paused = !this.simTimer.isPaused();
        
        this.simTimer.setPaused(updated_paused, net.minecraft.Util.getMillis());
        this.pauseButton.setMessage(pauseLabel());
        this.pticksSlider.active = updated_paused;

        if (updated_paused) {
            this.pticksSlider.setRealValue(this.simTimer.pticks());
        }
    }

    private Component pauseLabel() {
        return Component.literal(this.simTimer.isPaused() ? "Resume" : "Pause");
    }

    private void stepSimulation() {
        if (this.dummyDog == null)
            return;

        this.dummyDog.tickCount++;
        this.mockDogYaw = Mth.wrapDegrees(this.mockDogYaw + this.turnVelPerTick);
        this.dummyDog.yRotO = this.dummyDog.getYRot();
        this.dummyDog.setYRot(this.mockDogYaw);

        // Only update DogWalkAnimationState; skip Dog#tick() completely
        this.dummyDog.dogWalkAnimation.update(this.mockRawDeltaMove);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        final int ticks_to_run = this.simTimer.advance(net.minecraft.Util.getMillis());
        for (int i = 0; i < ticks_to_run; ++i) {
            stepSimulation();
        }
        final float render_pticks = this.simTimer.pticks();

        // Solid translucent dark backdrop so leg silhouettes pop cleanly
        graphics.fill(0, 0, this.width, this.height, 0xCC18181B);

        int center_x = this.width / 2;
        int center_y = this.height / 2 + 28;

        // Horizontal floor reference line at entity feet origin (great for spotting hovering paws)
        graphics.hLine(center_x - 90, center_x + 90, center_y, 0x66FFFFFF);

        renderDummyDog(graphics, center_x, center_y, render_pticks);

        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(
            this.font,
            "Drag to orbit | Scroll to zoom | Space: Pause/Play | Right: Step +1t",
            center_x, 10, 0xFFD4D4D8
        );
        renderTelemetry(graphics, render_pticks);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Handled explicitly in render()
    }

    private void renderDummyDog(GuiGraphics graphics, int centerX, int centerY, float pticks) {
        if (this.dummyDog == null)
            return;

        var pose_stack = graphics.pose();
        pose_stack.pushPose();
        pose_stack.translate(centerX, centerY, 150.0);
        pose_stack.scale(this.zoom, this.zoom, -this.zoom);

        Quaternionf flip_z = new Quaternionf().rotateZ(Mth.PI);
        Quaternionf rot_x = new Quaternionf().rotateX(this.cameraXRot * Mth.DEG_TO_RAD);
        flip_z.mul(rot_x);
        pose_stack.mulPose(flip_z);
        pose_stack.mulPose(new Quaternionf().rotateY(this.cameraYRot * Mth.DEG_TO_RAD));

        Lighting.setupForEntityInInventory();
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        //Nametag
        dispatcher.overrideCameraOrientation(new Quaternionf(rot_x).conjugate());
        dispatcher.setRenderShadow(false);

        // Temporarily zero entity rotations so only camera orbit rotates the preview,
        // then restore immediately so updateBankingValue() keeps tracking mockDogYaw.
        float saved_yrot = this.dummyDog.getYRot();
        float saved_yrot0 = this.dummyDog.yRotO;
        float saved_body = this.dummyDog.yBodyRot;
        float saved_body0 = this.dummyDog.yBodyRotO;
        float saved_head = this.dummyDog.yHeadRot;
        float saved_head0 = this.dummyDog.yHeadRotO;
        float saved_xrot = this.dummyDog.getXRot();
        float saved_xrot0 = this.dummyDog.xRotO;

        this.dummyDog.setYRot(0.0f);
        this.dummyDog.yRotO = 0.0f;
        this.dummyDog.yBodyRot = 0.0f;
        this.dummyDog.yBodyRotO = 0.0f;
        this.dummyDog.yHeadRot = 0.0f;
        this.dummyDog.yHeadRotO = 0.0f;
        this.dummyDog.setXRot(0.0f);
        this.dummyDog.xRotO = 0.0f;

        var buffer_source = graphics.bufferSource();
        RenderSystem.runAsFancy(() -> dispatcher.render(
            this.dummyDog,
            0.0, 0.0, 0.0,
            0.0f,
            pticks,
            pose_stack,
            buffer_source,
            LightTexture.FULL_BRIGHT
        ));
        graphics.flush();

        this.dummyDog.setYRot(saved_yrot);
        this.dummyDog.yRotO = saved_yrot0;
        this.dummyDog.yBodyRot = saved_body;
        this.dummyDog.yBodyRotO = saved_body0;
        this.dummyDog.yHeadRot = saved_head;
        this.dummyDog.yHeadRotO = saved_head0;
        this.dummyDog.setXRot(saved_xrot);
        this.dummyDog.xRotO = saved_xrot0;

        dispatcher.setRenderShadow(true);
        pose_stack.popPose();
        Lighting.setupFor3DItems();
    }

    private void renderTelemetry(GuiGraphics graphics, float pticks) {
        if (this.dummyDog == null)
            return;

        var walk_anim = this.dummyDog.dogWalkAnimation;
        var state = walk_anim.walkState();
        float speed = walk_anim.speed(pticks);
        float pos = walk_anim.position(pticks);
        float run_blend = walk_anim.runBlend(pticks);
        float rit_blend = walk_anim.ritTensionBlend(pticks);
        float bank = walk_anim.bankValue(pticks);
        long last_stop_at_timestamp = 
            DogWalkAnimationState.runAnimTimeMillisFrom(walk_anim.runAnimStopAt)
            % 500;
        boolean passed_tension = last_stop_at_timestamp >= DogWalkAnimationState.RIT_TENSION_MAX_TIMESTAMP
            && last_stop_at_timestamp <= 250;
        int rit_tension_tick = walk_anim.lastRitTensionTick;

        int x = this.width - 170;
        int y = 20;
        int line_h = 11;

        graphics.drawString(this.font, "State: " + state.name(), x, y, stateColor(state));
        y += line_h + 2;
        graphics.drawString(this.font, "speed: " + fmt(speed), x, y, 0xFFE4E4E7);
        y += line_h;
        graphics.drawString(this.font, "position: " + fmt(pos), x, y, 0xFFE4E4E7);
        y += line_h;
        graphics.drawString(this.font, "runBlend: " + fmt(run_blend), x, y, 0xFFE4E4E7);
        y += line_h;
        graphics.drawString(this.font, "ritTension: " + fmt(rit_blend), x, y, 0xFFE4E4E7);
        y += line_h;
        graphics.drawString(this.font, "bankValue: " + fmt(bank), x, y, 0xFFE4E4E7);
        y += line_h;
        graphics.drawString(this.font, "last stop at: " + last_stop_at_timestamp, x, y, 
            passed_tension ? 0xFFF87171 : 0xFFE4E4E7);
        y += line_h;
        graphics.drawString(this.font, "rit tension tick: " + rit_tension_tick, x, y, 
            passed_tension ? 0xFFF87171 : 0xFFE4E4E7);
        y += line_h;
        graphics.drawString(this.font, "tick: " + this.dummyDog.tickCount + " (pt " + fmt(pticks) + ")", x, y, 0xFFA1A1AA);
        y += line_h;
        String timer_label = this.simTimer.isPaused()
            ? String.format("timer: PAUSED (%.2fx)", this.simTimer.timeScale())
            : String.format("timer: %.2fx", this.simTimer.timeScale());
        graphics.drawString(this.font, timer_label, x, y, this.simTimer.isPaused() ? 0xFFFBBF24 : 0xFFA1A1AA);
        y += line_h + 6;

        drawBar(graphics, x, y, 150, speed, 0xFF4ADE80, "speed");
        y += 14;
        float active_blend = state == WalkState.RITEN ? rit_blend : run_blend;
        drawBar(graphics, x, y, 150, active_blend, stateColor(state), "blend");
    }

    private void drawBar(GuiGraphics graphics, int x, int y, int width, float val, int color, String label) {
        graphics.fill(x, y, x + width, y + 6, 0xFF27272A);
        if (Float.isNaN(val)) {
            graphics.fill(x, y, x + width, y + 6, 0xFFDC2626);
            graphics.drawString(this.font, label + ": NaN!", x + 2, y - 1, 0xFFFFFFFF, false);
            return;
        }
        int fill_w = (int) (width * Mth.clamp(val, 0.0f, 1.0f));
        graphics.fill(x, y, x + fill_w, y + 6, color);
    }

    private static String fmt(float v) {
        return Float.isNaN(v) ? "NaN!" : String.format("%.3f", v);
    }

    private static int stateColor(WalkState state) {
        return switch (state) {
            case WALK -> 0xFF4ADE80;
            case ACCEL -> 0xFFFBBF24;
            case RUN -> 0xFF38BDF8;
            case RITEN -> 0xFFF87171;
            case SMORZ -> 0xFFC084FC;
        };
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button))
            return true;
        if (button == 0) {
            this.isDraggingDog = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0)
            this.isDraggingDog = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (super.mouseDragged(mouseX, mouseY, button, dragX, dragY))
            return true;
        if (!this.isDraggingDog)
            return false;

        this.cameraYRot = Mth.wrapDegrees(this.cameraYRot + (float) dragX * 0.8f);
        this.cameraXRot = Mth.clamp(this.cameraXRot - (float) dragY * 0.8f, -80.0f, 80.0f);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        this.zoom = Mth.clamp(this.zoom + (float) scrollY * 6.0f, 25.0f, 160.0f);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_SPACE) {
            togglePause();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT) {
            if (!this.simTimer.isPaused())
                togglePause();
            stepSimulation();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    private static class DoubleSlider extends AbstractSliderButton {

        private final double min;
        private final double max;
        private final DoubleConsumer onChange;
        private final Function<Double, Component> labelFactory;

        public DoubleSlider(
            int x, int y, int width, int height,
            double min, double max, double initialVal,
            DoubleConsumer onChange,
            Function<Double, Component> labelFactory
        ) {
            super(x, y, width, height, Component.empty(), norm(initialVal, min, max));
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            this.labelFactory = labelFactory;
            updateMessage();
        }

        public void setRealValue(double val) {
            this.value = norm(val, this.min, this.max);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            double real = Mth.lerp(this.value, this.min, this.max);
            this.setMessage(this.labelFactory.apply(real));
        }

        @Override
        protected void applyValue() {
            double real = Mth.lerp(this.value, this.min, this.max);
            this.onChange.accept(real);
        }

        private static double norm(double val, double min, double max) {
            return Mth.clamp((val - min) / (max - min), 0.0, 1.0);
        }
    }
}