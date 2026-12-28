package dev.claudeclient.util;

public final class MiningMath {
    private MiningMath() {}

    /**
     * Progress to set after the first tick of mining, so that the block needs 1/speed of its normal ticks.
     *
     * @param perTick progress one tick adds, above 0
     */
    public static float boostedProgress(float perTick, double speed) {
        int normal = (int) Math.ceil(1f / perTick);
        // The small offset keeps float noise from adding a tick, e.g. 30.000001 counting as 31.
        int wanted = (int) Math.ceil(1.0 / perTick / speed - 1e-4);
        return (normal - wanted + 1) * perTick;
    }

    /** Ticks of pause between two blocks. 250 ms, or 5 ticks, is what the game does itself. */
    public static int delayTicks(double millis) {
        return (int) Math.round(millis / 50);
    }
}
