package dev.randomchunk.mod;

import net.minecraft.commands.CommandSourceStack;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** One operation per operator that waits for /randomchunks confirm, and the menu drafts that /cancel drops. */
final class Pending {
    private static final long LIFETIME_MS = 60_000;
    private static final Map<String, Waiting> WAITING = new ConcurrentHashMap<>();

    record Waiting(String what, Runnable action, long expires) {
    }

    private Pending() {
    }

    static String who(CommandSourceStack source) {
        var entity = source.getEntity();
        return entity == null ? "console" : entity.getStringUUID();
    }

    static void ask(CommandSourceStack source, String what, Runnable action) {
        WAITING.put(who(source), new Waiting(what, action, System.currentTimeMillis() + LIFETIME_MS));
    }

    /** The waiting operation, or null if none or it ran out; it is removed either way. */
    static Waiting take(CommandSourceStack source) {
        Waiting waiting = WAITING.remove(who(source));
        return waiting == null || waiting.expires() < System.currentTimeMillis() ? null : waiting;
    }

    static boolean cancel(CommandSourceStack source) {
        return WAITING.remove(who(source)) != null;
    }
}
