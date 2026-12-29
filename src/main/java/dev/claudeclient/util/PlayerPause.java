package dev.claudeclient.util;

/** Lets a module leave out the movement packet of a tick. See {@link dev.claudeclient.core.PlayerPauseTransformer}. */
public final class PlayerPause {
    /** While true the game tells the server nothing about the player's movement. Only the game thread uses it. */
    public static boolean paused;

    private PlayerPause() {}
}
