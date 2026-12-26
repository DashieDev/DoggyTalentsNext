package doggytalents.client.debug;

import net.minecraft.util.Mth;

public final class DebugSimTimer {

    private final double baseMsPerTick;
    private final int maxTicksPerFrame;

    private long lastMs;
    private double accPticks;
    private float timeScale = 1.0f;
    private boolean paused = false;

    private DebugSimTimer(double baseMsPerTick, long lastMs, int maxTicksPerFrame) {
        this.baseMsPerTick = baseMsPerTick;
        this.lastMs = lastMs;
        this.maxTicksPerFrame = maxTicksPerFrame;
    }

    public static DebugSimTimer create(float baseTps, long startMs, int maxTicksPerFrame) {
        if (baseTps <= 0.0f || !Float.isFinite(baseTps)) {
            throw new IllegalArgumentException("baseTps must be a positive finite number");
        }
        final double base_ms_per_tick = 1000.0 / baseTps;
        final long last_ms = startMs;
        final int max_tick_per_frame = Math.max(1, maxTicksPerFrame);

        return new DebugSimTimer(base_ms_per_tick, last_ms, max_tick_per_frame);
    }

    /**
     * Advances the clock using a wall-clock millisecond timestamp (e.g., Util.getMillis())
     * and returns how many simulation ticks should run this frame.
     */
    public int advance(long nowMs) {
        final long elapsed_ms = Math.max(0L, nowMs - this.lastMs);
        this.lastMs = nowMs;

        if (this.paused) {
            return 0;
        }

        final double scaled_ms_per_tick = this.baseMsPerTick / this.timeScale;
        double acc_ticks = this.accPticks + (elapsed_ms / scaled_ms_per_tick);

        // Drop excess backlog on alt-tabs, breakpoints, or window-drag stalls
        if (acc_ticks > this.maxTicksPerFrame) {
            this.accPticks = 0.0;
            return this.maxTicksPerFrame;
        }

        int consume_ticks = (int) acc_ticks;
        this.accPticks = acc_ticks - consume_ticks;
        return consume_ticks;
    }

    public float pticks() {
        return (float) Mth.clamp(this.accPticks, 0.0, 1.0);
    }

    /** Directly sets the fractional tick residual (safe for pause-scrubbing). */
    public void setPTicks(float pticks) {
        this.accPticks = Float.isFinite(pticks) ? Mth.clamp(pticks, 0.0f, 1.0f) : 0.0;
    }

    public void setTimeScale(float scale) {
        this.timeScale = Float.isFinite(scale) ? Math.max(scale, 0.001f) : 1.0f;
    }

    public float timeScale() {
        return this.timeScale;
    }

    /** Resets lastMs on every state change so resuming never triggers a catch-up spike. */
    public void setPaused(boolean paused, long nowMs) {
        this.paused = paused;
        this.lastMs = nowMs;
    }

    public boolean isPaused() {
        return this.paused;
    }

    public void reset(long nowMs) {
        this.lastMs = nowMs;
        this.accPticks = 0.0;
    }
}
