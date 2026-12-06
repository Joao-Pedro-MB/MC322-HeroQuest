package br.unicamp.mc322.heroquest.ui;

/**
 * Immutable snapshot of per-turn HUD metrics passed to {@link ConsoleRenderer}.
 */
public record HudState(
        int turnNumber,
        int stepsRemaining,
        int maxStepsThisTurn,
        boolean movementRolled,
        boolean actionDone,
        String lastDiceBanner) {

    public HudState {
        lastDiceBanner = (lastDiceBanner == null) ? "" : lastDiceBanner;
    }

    public static HudState simple(int turnNumber, boolean movementDone, boolean actionDone) {
        return new HudState(turnNumber, movementDone ? 0 : 1, 1, movementDone, actionDone, "");
    }
}
