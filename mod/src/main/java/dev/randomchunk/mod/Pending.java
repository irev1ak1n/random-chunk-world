package dev.randomchunk.mod;

import net.minecraft.commands.CommandSourceStack;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** One operation per operator that waits for /randomchunks confirm, and the menu drafts that /cancel drops. */
final class Pending {
    private static final long LIFETIME_MS = 60_000;
    private static final Map<String, Waiting> WAITING = new ConcurrentHashMap<>();

    record Waiting(String what, Runnable action, Runnable onCancel, long expires) {
    }

    private Pending() {
    }

    static String who(CommandSourceStack source) {
        var entity = source.getEntity();
        return entity == null ? "console" : entity.getStringUUID();
    }

    static void ask(CommandSourceStack source, String what, Runnable action) {
        ask(source, what, action, () -> {
        });
    }

    /** {@code onCancel} runs if the operation is cancelled, replaced or runs out. */
    static void ask(CommandSourceStack source, String what, Runnable action, Runnable onCancel) {
        Waiting old = WAITING.put(who(source), new Waiting(what, action, onCancel, System.currentTimeMillis() + LIFETIME_MS));
        if (old != null) {
            old.onCancel().run();
        }
    }

    /** The waiting operation, or null if none or it ran out; it is removed either way. */
    static Waiting take(CommandSourceStack source) {
        Waiting waiting = WAITING.remove(who(source));
        if (waiting != null && waiting.expires() < System.currentTimeMillis()) {
            waiting.onCancel().run();
            return null;
        }
        return waiting;
    }

    static boolean cancel(CommandSourceStack source) {
        Waiting waiting = WAITING.remove(who(source));
        if (waiting != null) {
            waiting.onCancel().run();
        }
        return waiting != null;
    }
}
