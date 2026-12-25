package dev.amberkoukuro.mc.atherium.neo1_21_1.sword;

public final class Combo {
    public static final int START = 0, SLASHED = 1, CROSSED = 2, FALLEN = 3;
    public static final int WINDOW = 20;

    private Combo() {
    }

    public static Step next(int state, Press press) {
        boolean tap = press == Press.TAP;
        return switch (state) {
            case SLASHED -> tap ? new Step(SwordStrike.CROSS, CROSSED) : new Step(SwordStrike.FALL, FALLEN);
            case CROSSED -> tap ? new Step(SwordStrike.LANCE, START) : new Step(SwordStrike.SCISSOR, START);
            case FALLEN -> tap ? new Step(SwordStrike.WHIRL, START) : new Step(SwordStrike.FALL, FALLEN);
            default -> tap ? new Step(SwordStrike.SLASH, SLASHED) : new Step(SwordStrike.FALL, FALLEN);
        };
    }

    public enum Press {TAP, HOLD}

    public record Step(SwordStrike move, int next) {
    }
}
