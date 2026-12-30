package dev.claudeclient.util;

/**
 * The buttons, axes and hats of one steering wheel, joystick or gamepad, and what counts as pressing them.
 *
 * <p>Axes go from -1 to 1. A stick rests in the middle, but a pedal rests at one end, so for that one the way it moves
 * and where it started are part of its key code.
 */
final class Pad {
    static final int BUTTON = 0, AXIS = 1, HAT = 2;

    private static final int FIRST_CODE = -1000, PART_BITS = 12;
    private static final int AXES = 1024, HATS = 2048;
    /** A pedal counts from a quarter of its way, a stick from half of it. Letting go needs a bit more way back. */
    private static final float PEDAL_ON = -0.5f, STICK_ON = 0.5f, SLACK = 0.1f, NOTICED = 0.5f;

    /** Tells devices apart. Unlike their order, the name stays the same after a restart. */
    final int id;
    /** The kind of every part. */
    private final int[] kinds;
    /** The number of every part among those of its kind. */
    private final int[] numbers;
    private final float[] first, now;
    /** Some devices report 0 for an axis until it moves for the first time. */
    private final boolean[] moved;
    /** The values that {@link #changed} compares with. */
    private final float[] before;
    private final boolean[] beforeKnown;
    private boolean started;

    Pad(String name, int[] kinds) {
        id = idOf(name);
        this.kinds = kinds;
        numbers = new int[kinds.length];
        int[] count = new int[3];
        for (int i = 0; i < kinds.length; i++) numbers[i] = count[kinds[i]]++;
        first = new float[kinds.length];
        now = new float[kinds.length];
        before = new float[kinds.length];
        moved = new boolean[kinds.length];
        beforeKnown = new boolean[kinds.length];
    }

    static int idOf(String name) {
        int hash = name.hashCode();
        return (hash ^ hash >>> 16) & 0xFFFF;
    }

    static boolean isCode(int code) {
        return code <= FIRST_CODE;
    }

    static int idIn(int code) {
        return FIRST_CODE - code >> PART_BITS;
    }

    private static int partIn(int code) {
        return FIRST_CODE - code & (1 << PART_BITS) - 1;
    }

    private int code(int part) {
        return FIRST_CODE - (id << PART_BITS | part);
    }

    static String name(int code) {
        int part = partIn(code);
        if (part >= HATS) return "Hat " + new String[]{"", "up left", "up", "up right", "right", "down right", "down", "down left", "left"}[Math.min(8, part & 15)];
        if (part < AXES) return "Button " + (part + 1);
        int axis = (part - AXES >> 2) + 1;
        return (part & 1) != 0 ? "Pedal " + axis : "Axis " + axis + ((part & 2) != 0 ? " +" : " -");
    }

    void update(float[] values) {
        if (!started) System.arraycopy(values, 0, first, 0, first.length);
        started = true;
        System.arraycopy(values, 0, now, 0, now.length);
        for (int i = 0; i < now.length; i++) moved[i] |= now[i] != first[i];
    }

    /** @param was whether it was down until now */
    boolean isDown(int code, boolean was) {
        int part = partIn(code), kind = part >= HATS ? HAT : part >= AXES ? AXIS : BUTTON;
        int number = kind == HAT ? part - HATS >> 4 : kind == AXIS ? part - AXES >> 2 : part;
        for (int i = 0; i < kinds.length; i++) {
            if (kinds[i] != kind || numbers[i] != number) continue;
            if (kind == BUTTON) return now[i] != 0;
            if (kind == HAT) return direction(now[i]) == (part & 15);
            float way = (part & 2) != 0 ? now[i] : -now[i];
            return moved[i] && way > ((part & 1) != 0 ? PEDAL_ON : STICK_ON) - (was ? SLACK : 0);
        }
        return false;
    }

    /** Starts to look for the next press. */
    void listen() {
        System.arraycopy(now, 0, before, 0, now.length);
        for (int i = 0; i < now.length; i++) beforeKnown[i] = kinds[i] != AXIS || moved[i] || Math.abs(now[i]) > 0.001f;
    }

    /** The code of what was pressed since {@link #listen}, or 0. */
    int changed() {
        for (int i = 0; i < now.length; i++) {
            if (!beforeKnown[i]) {
                if (!moved[i]) continue;
                // The first value it ever reported is where it rests.
                before[i] = now[i];
                beforeKnown[i] = true;
            }
            if (kinds[i] == BUTTON) {
                if (now[i] != 0 && before[i] == 0) return code(numbers[i]);
                before[i] = now[i];
            } else if (kinds[i] == HAT) {
                if (now[i] != 0 && now[i] != before[i]) return code(HATS + (numbers[i] << 4) + direction(now[i]));
                before[i] = now[i];
            } else if (Math.abs(now[i] - before[i]) > NOTICED) {
                boolean up = now[i] > before[i], pedal = (up ? before[i] : -before[i]) < PEDAL_ON;
                return code(AXES + (numbers[i] << 2) + (up ? 2 : 0) + (pedal ? 1 : 0));
            }
        }
        return 0;
    }

    /** 1 to 8, clockwise from the upper left, or 0 in the middle. */
    private static int direction(float hat) {
        return Math.round(hat * 8);
    }
}
