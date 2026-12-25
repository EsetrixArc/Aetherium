package dev.amberkoukuro.mc.atherium.neo1_21_1.realm;

public final class RealmCombo {
    public static final int START = 0, LANCED = 1, RISEN = 2, SLASHED = 3;
    public static final int WINDOW = 24;

    private RealmCombo() {
    }

    public static Step next(int state, Press press) {
        boolean tap = press == Press.TAP;
        return switch (state) {
            case LANCED -> tap ? new Step(RealmMove.CRESCENT, RISEN) : new Step(RealmMove.RAIN, START);
            case RISEN -> tap ? new Step(RealmMove.CONVERGENCE, START) : new Step(RealmMove.PINCER, START);
            case SLASHED -> tap ? new Step(RealmMove.TIDE, START) : new Step(RealmMove.BURST, START);
            default -> tap ? new Step(RealmMove.LANCE, LANCED) : new Step(RealmMove.SLASH, SLASHED);
        };
    }

    public enum Press {TAP, HOLD}

    public record Step(RealmMove move, int next) {
    }
}
