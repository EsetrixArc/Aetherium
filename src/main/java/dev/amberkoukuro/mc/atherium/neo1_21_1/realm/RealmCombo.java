package dev.amberkoukuro.mc.atherium.neo1_21_1.realm;

/** Which move a tap or a hold becomes, given what came before it. */
public final class RealmCombo {
    public enum Press { TAP, HOLD }

    public static final int START = 0, LANCED = 1, RISEN = 2, SLASHED = 3;
    /** Ticks after a move's lockout in which the chain can still go on. */
    public static final int WINDOW = 24;

    public record Step(RealmMove move, int next) {}

    public static Step next(int state, Press press) {
        boolean tap = press == Press.TAP;
        return switch (state) {
            case LANCED -> tap ? new Step(RealmMove.CRESCENT, RISEN) : new Step(RealmMove.RAIN, START);
            case RISEN -> tap ? new Step(RealmMove.CONVERGENCE, START) : new Step(RealmMove.PINCER, START);
            case SLASHED -> tap ? new Step(RealmMove.TIDE, START) : new Step(RealmMove.BURST, START);
            default -> tap ? new Step(RealmMove.LANCE, LANCED) : new Step(RealmMove.SLASH, SLASHED);
        };
    }

    private RealmCombo() {}
}
