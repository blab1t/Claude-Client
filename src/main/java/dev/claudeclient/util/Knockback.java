package dev.claudeclient.util;

/**
 * Where a hit sends someone. Vanilla pushes 0.4 away from the attacker, plus 0.5 along the attacker's yaw for a
 * sprint and for every level of the Knockback enchantment. Only the second part can be steered.
 */
public final class Knockback {
    /** The blocks around the target, seen as columns. */
    public interface Ground {
        /** Whether nothing would end a fall here. */
        boolean isVoid(int x, int z);

        /** Whether something at the height of the body ends the flight. */
        boolean isWall(int x, int z);
    }

    /** Ticks' worth of the starting speed that someone flies before they are back at the height they started from. */
    private static final double FLIGHT = 4.9;
    /** Blocks. Stronger hits are looked at a bit earlier in their flight, their direction is the same. */
    private static final double FURTHEST = 6;
    /** Covers the way from the landing point back to the ground the target stood on. */
    private static final int RADIUS = 12;
    /** Blocks a turn has to gain over hitting straight ahead. */
    private static final double WORTH_IT = 0.25;

    private final Ground ground;
    private final double x, z, awayX, awayZ, extra, flight;
    private final int left, top;
    private final boolean[][] open = new boolean[RADIUS * 2 + 1][RADIUS * 2 + 1];

    /** @param level 1 for a sprint hit, plus the level of the enchantment */
    public Knockback(Ground ground, double x, double z, double attackerX, double attackerZ, int level) {
        this.ground = ground;
        this.x = x;
        this.z = z;
        double distance = Math.max(0.01, Math.hypot(x - attackerX, z - attackerZ));
        awayX = (x - attackerX) / distance * 0.4;
        awayZ = (z - attackerZ) / distance * 0.4;
        extra = 0.5 * level;
        flight = Math.min(FLIGHT, FURTHEST / (0.4 + extra));
        left = (int) Math.floor(x) - RADIUS;
        top = (int) Math.floor(z) - RADIUS;
        for (int i = 0; i < open.length; i++) {
            for (int j = 0; j < open.length; j++) open[i][j] = ground.isVoid(left + i, top + j);
        }
    }

    /** Whether this looks like a hit. Falls and fire throw nobody up, launch pads and explosions throw higher. */
    public static boolean isHit(double speed, double up) {
        return speed > 0.1 && up > 0 && up < 0.6;
    }

    /**
     * How far a hit throws someone who stands on the ground. Copies vanilla's movement.
     *
     * @param speed  blocks per tick away from the attacker
     * @param up     blocks per tick upwards
     * @param ground what the pressed keys add to that speed in a tick on the ground, negative when they lead back
     * @param air    the same in the air
     * @return blocks away from the start at the furthest point
     */
    public static double thrownBack(double speed, double up, double ground, double air) {
        double way = 0, furthest = 0, height = 0;
        boolean onGround = true;
        for (int tick = 0; tick < 25; tick++) {
            speed += onGround ? ground : air;
            way += speed;
            furthest = Math.max(furthest, way);
            speed *= onGround ? 0.546 : 0.91;
            height = Math.max(0, height + up);
            onGround = height == 0;
            up = onGround ? 0 : (up - 0.08) * 0.98;
        }
        return furthest;
    }

    /** Blocks from the target to the closest fall. */
    public double distanceToVoid() {
        return Math.max(0, -depth(x, z));
    }

    /**
     * The turn that sends the target furthest into the void, or at least closest to it. On a straight bridge that is
     * straight to the side.
     *
     * @param yaw  where the attacker looks without the turn
     * @param most the largest turn allowed
     * @param side 1 or -1, which way to turn when both are equally good
     * @return degrees, 0 when a turn does not help
     */
    public double bestTurn(double yaw, double most, int side) {
        double turn = 0, best = depthAfter(yaw) + WORTH_IT;
        for (double angle = 5; angle <= most; angle += 5) {
            for (int sign = 1; sign >= -1; sign -= 2) {
                double depth = depthAfter(yaw + angle * sign * side);
                if (depth <= best + 0.001) continue;
                best = depth;
                turn = angle * sign * side;
            }
        }
        if (turn == 0) return 0;
        double rough = turn;
        for (double angle = Math.max(-most, rough - 4); angle <= Math.min(most, rough + 4); angle++) {
            double depth = depthAfter(yaw + angle);
            if (depth <= best + 0.00001) continue;
            best = depth;
            turn = angle;
        }
        return turn;
    }

    /** How deep in the void a hit with this yaw ends. Walls stop the flight. */
    private double depthAfter(double yaw) {
        double radians = Math.toRadians(yaw);
        double flyX = (awayX - Math.sin(radians) * extra) * flight, flyZ = (awayZ + Math.cos(radians) * extra) * flight;
        int steps = Math.max(1, (int) Math.ceil(Math.hypot(flyX, flyZ) * 4));
        double landX = x, landZ = z;
        for (int i = 1; i <= steps; i++) {
            double nextX = x + flyX * i / steps, nextZ = z + flyZ * i / steps;
            if (ground.isWall((int) Math.floor(nextX), (int) Math.floor(nextZ))) break;
            landX = nextX;
            landZ = nextZ;
        }
        return depth(landX, landZ);
    }

    /** Over the void: blocks to the closest ground. Over ground: blocks to the closest void, as a negative number. */
    private double depth(double pointX, double pointZ) {
        int column = (int) Math.floor(pointX) - left, row = (int) Math.floor(pointZ) - top;
        boolean over = open[column][row];
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < open.length; i++) {
            double dx = Math.max(0, Math.max(left + i - pointX, pointX - left - i - 1));
            for (int j = 0; j < open.length; j++) {
                if (open[i][j] == over) continue;
                double dz = Math.max(0, Math.max(top + j - pointZ, pointZ - top - j - 1));
                nearest = Math.min(nearest, dx * dx + dz * dz);
            }
        }
        return over ? Math.sqrt(nearest) : -Math.sqrt(nearest);
    }
}
