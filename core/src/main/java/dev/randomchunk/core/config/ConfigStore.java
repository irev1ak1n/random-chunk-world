package dev.randomchunk.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Writes the administrator's file only when it is missing or a command edits a valid one. */
public final class ConfigStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path file;
    private final Path lastGood;
    private final Path backup;

    public ConfigStore(Path directory) {
        this.file = directory.resolve("randomchunkworld.json");
        this.lastGood = directory.resolve("randomchunkworld.last-good.json");
        this.backup = directory.resolve("randomchunkworld.json.bak");
    }

    public enum Source {
        FILE, LAST_GOOD, DISABLED
    }

    public record Loaded(ModConfig config, Source source, List<String> errors, List<String> warnings) {
        public boolean active() {
            return source != Source.DISABLED && config.enabled();
        }
    }

    public Path file() {
        return file;
    }

    public synchronized Loaded load() {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        try {
            if (Files.notExists(file)) {
                write(file, DefaultConfig.TEXT);
                warnings.add("created a default configuration at " + file);
            }
            String text = read(file);
            ConfigParser.Result result = ConfigParser.parse(text);
            warnings.addAll(result.warnings());
            if (result.ok()) {
                try {
                    write(lastGood, text);
                } catch (IOException e) {
                    warnings.add("could not save the last-good copy: " + e);
                }
                return new Loaded(result.config(), Source.FILE, List.of(), warnings);
            }
            errors.addAll(result.errors());
        } catch (IOException e) {
            errors.add("could not read " + file + ": " + e);
        }

        try {
            if (Files.exists(lastGood)) {
                ConfigParser.Result previous = ConfigParser.parse(read(lastGood));
                if (previous.ok()) {
                    return new Loaded(previous.config(), Source.LAST_GOOD, errors, warnings);
                }
            }
        } catch (IOException e) {
            errors.add("could not read " + lastGood + ": " + e);
        }
        return new Loaded(ConfigParser.parse(DefaultConfig.TEXT).config(), Source.DISABLED, errors, warnings);
    }

    /** Edits one valid file; the previous text is kept as a backup and the result is validated first. */
    public synchronized void edit(Consumer<JsonObject> change) throws IOException {
        String text = read(file);
        ConfigParser.Result current = ConfigParser.parse(text);
        if (!current.ok()) {
            throw new IOException("the configuration file is invalid; fix it first: " + current.errors().get(0));
        }
        JsonObject document = JsonParser.parseString(text).getAsJsonObject();
        change.accept(document);
        String updated = GSON.toJson(document) + "\n";
        ConfigParser.Result result = ConfigParser.parse(updated);
        if (!result.ok()) {
            throw new IOException(result.errors().get(0));
        }
        write(backup, text);
        write(file, updated);
    }

    private static String read(Path path) throws IOException {
        String text = Files.readString(path, StandardCharsets.UTF_8);
        // Windows editors often prepend a byte order mark.
        return text.startsWith("﻿") ? text.substring(1) : text;
    }

    private static void write(Path path, String text) throws IOException {
        Files.createDirectories(path.toAbsolutePath().getParent());
        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(temporary, text, StandardCharsets.UTF_8);
        try {
            Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
