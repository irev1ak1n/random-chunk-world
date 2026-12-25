package dev.randomchunk.mod;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.randomchunk.core.BlockGroups;
import dev.randomchunk.core.Category;
import dev.randomchunk.core.Material;
import dev.randomchunk.core.config.ConfigStore;
import dev.randomchunk.core.config.ModConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** blacklist, whitelist, weight and moddedblocks: edits of the configuration file, with menus in chat. */
final class ListCommands {
    private static final int PAGE_SIZE = 12;
    private static final String DIMENSION = "minecraft:overworld";
    private static final Map<String, Draft> DRAFTS = new ConcurrentHashMap<>();

    private enum Kind {
        BLACKLIST("blacklist", "excluded"), WHITELIST("whitelist", "allowed");

        final String key;
        final String word;

        Kind(String key, String word) {
            this.key = key;
            this.word = word;
        }
    }

    /** The edits a player has made in a menu and not applied yet. */
    private static final class Draft {
        final Set<String> entries = new LinkedHashSet<>();
        String filter = "";
        int page;
    }

    private ListCommands() {
    }

    static void register(LiteralArgumentBuilder<CommandSourceStack> root) {
        for (Kind kind : Kind.values()) {
            LiteralArgumentBuilder<CommandSourceStack> node = literal(kind.key).executes(c -> menu(c, kind, 0));
            node.then(literal("add").then(greedy("what").executes(c -> change(c, kind, true))));
            node.then(literal("remove").then(greedy("what").executes(c -> change(c, kind, false))));
            node.then(literal("list").executes(c -> list(c, kind)));
            node.then(literal("clear").executes(c -> clear(c, kind)));
            node.then(literal("presets").executes(c -> presets(c, kind)));
            node.then(literal("menu").then(argument("page", IntegerArgumentType.integer(1, 100000))
                    .executes(c -> menu(c, kind, IntegerArgumentType.getInteger(c, "page") - 1))));
            node.then(literal("toggle").then(greedy("what").executes(c -> toggle(c, kind))));
            node.then(literal("search").then(argument("text", StringArgumentType.greedyString())
                    .executes(c -> search(c, kind, StringArgumentType.getString(c, "text")))));
            node.then(literal("all").executes(c -> selectAll(c, kind, true)));
            node.then(literal("none").executes(c -> selectAll(c, kind, false)));
            node.then(literal("apply").executes(c -> apply(c, kind)));
            node.then(literal("discard").executes(c -> discard(c, kind)));
            if (kind == Kind.WHITELIST) {
                node.then(literal("enable").executes(c -> setWhitelistEnabled(c, true)));
                node.then(literal("disable").executes(c -> setWhitelistEnabled(c, false)));
            }
            root.then(node);
        }

        LiteralArgumentBuilder<CommandSourceStack> weight = literal("weight");
        weight.then(literal("set").then(greedy("what").executes(ListCommands::weightSet)));
        weight.then(literal("get").then(greedy("what").executes(ListCommands::weightGet)));
        weight.then(literal("list").executes(ListCommands::weightList));
        weight.then(literal("reset").then(literal("all").executes(ListCommands::weightResetAll))
                .then(greedy("what").executes(ListCommands::weightReset)));
        root.then(weight);

        LiteralArgumentBuilder<CommandSourceStack> modded = literal("moddedblocks");
        modded.then(literal("enable").executes(c -> setModded(c, true)));
        modded.then(literal("disable").executes(c -> setModded(c, false)));
        modded.then(literal("status").executes(ListCommands::moddedStatus));
        root.then(modded);
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> greedy(String name) {
        return argument(name, StringArgumentType.greedyString()).suggests(ListCommands::suggestSelectors);
    }

    // ---- helpers -----------------------------------------------------------------------------------------------

    private static ServerRuntime runtime() throws CommandSyntaxException {
        return Commands.runtimeOrThrow();
    }

    private static void say(CommandContext<CommandSourceStack> context, Component line) {
        context.getSource().sendSuccess(() -> line, false);
    }

    private static void say(CommandContext<CommandSourceStack> context, String line) {
        say(context, Component.literal(line));
    }

    private static void fail(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendFailure(Component.literal(message));
    }

    private static String shortId(String id) {
        return id.startsWith("minecraft:") ? id.substring(10) : id;
    }

    private static CompletableFuture<Suggestions> suggestSelectors(CommandContext<CommandSourceStack> context,
                                                                   SuggestionsBuilder builder) {
        ServerRuntime runtime = RandomChunkWorld.runtime();
        if (runtime == null) {
            return builder.buildFuture();
        }
        String text = builder.getRemaining();
        int lastSpace = text.lastIndexOf(' ');
        SuggestionsBuilder word = builder.createOffset(builder.getStart() + lastSpace + 1);
        String typed = word.getRemaining().toLowerCase(Locale.ROOT);
        Stream<String> names = Stream.concat(
                Stream.concat(java.util.Arrays.stream(Category.values()).map(c -> "category:" + c.key()),
                        BlockGroups.NAMES.stream().map(g -> "category:" + g)),
                runtime.generation().catalog().candidates().stream().map(m -> shortId(m.id())));
        names.filter(n -> n.startsWith(typed) || n.substring(n.indexOf(':') + 1).startsWith(typed))
                .sorted().limit(200).forEach(word::suggest);
        return word.buildFuture();
    }

    /** An id, a tag, {@code category:x} or {@code group:x}, checked against the registry; null with a message if bad. */
    private static String selector(CommandContext<CommandSourceStack> context, ServerRuntime.Generation generation,
                                   String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (text.startsWith("category:") || text.startsWith("group:")) {
            String name = text.substring(text.indexOf(':') + 1);
            if (Category.byKey(name).isPresent()) {
                return "category:" + name;
            }
            if (BlockGroups.isGroup(name)) {
                return "group:" + name;
            }
            fail(context, "'" + name + "' is neither a category nor a group. Categories: "
                    + String.join(", ", java.util.Arrays.stream(Category.values()).map(Category::key).toList())
                    + ". Groups: " + String.join(", ", BlockGroups.NAMES) + ".");
            return null;
        }
        if (text.startsWith("#")) {
            return text;
        }
        String id = text.contains(":") ? text : "minecraft:" + text;
        if (generation.catalog().candidates().stream().noneMatch(m -> m.id().equals(id))) {
            fail(context, "'" + text + "' is not a block that can fill a chunk. /randomchunks catalog lists them.");
            return null;
        }
        return id;
    }

    private static List<String> current(ModConfig config, Kind kind) {
        return kind == Kind.BLACKLIST ? config.blacklist() : config.whitelist();
    }

    private static ModConfig withEntries(ModConfig config, Kind kind, Set<String> entries) {
        List<String> list = new ArrayList<>(entries);
        return kind == Kind.BLACKLIST ? config.withLists(config.whitelist(), list) : config.withLists(list, config.blacklist());
    }

    private static List<Material> eligibleUnder(ServerRuntime.Generation generation, ModConfig config) {
        List<Material> pool = new ArrayList<>();
        for (Material material : generation.catalog().candidates()) {
            if (ServerRuntime.eligible(config, generation.catalog(), material, DIMENSION)) {
                pool.add(material);
            }
        }
        return pool;
    }

    private static double weightOf(ModConfig config, Material material) {
        return config.materialWeights().getOrDefault(material.id(), 1.0);
    }

    private static double totalWeight(ModConfig config, List<Material> pool) {
        double total = 0;
        for (Material material : pool) {
            total += weightOf(config, material);
        }
        return total;
    }

    private static int writeList(CommandContext<CommandSourceStack> context, Kind kind, Consumer<List<String>> change,
                                 String done) throws CommandSyntaxException {
        return write(context, json -> {
            List<String> list = new ArrayList<>();
            JsonElement existing = json.get(kind.key);
            if (existing != null && existing.isJsonArray()) {
                existing.getAsJsonArray().forEach(e -> list.add(e.getAsString()));
            }
            change.accept(list);
            JsonArray array = new JsonArray();
            list.forEach(array::add);
            json.add(kind.key, array);
        }, done);
    }

    private static int write(CommandContext<CommandSourceStack> context, Consumer<JsonObject> change, String done)
            throws CommandSyntaxException {
        ServerRuntime runtime = runtime();
        try {
            RandomChunkWorld.store().edit(change);
        } catch (IOException e) {
            fail(context, e.getMessage());
            return 0;
        }
        ConfigStore.Loaded loaded = RandomChunkWorld.reload(runtime);
        if (!loaded.errors().isEmpty()) {
            loaded.errors().forEach(error -> fail(context, "config error: " + error));
            return 0;
        }
        ServerRuntime.Generation generation = runtime.generation();
        List<Material> pool = eligibleUnder(generation, generation.config());
        say(context, done + " The pool now has " + pool.size() + " materials. It applies to chunks generated from now on;"
                + " chunks that already exist are not changed.");
        return 1;
    }

    // ---- add, remove, list, clear -------------------------------------------------------------------------------

    private static int change(CommandContext<CommandSourceStack> context, Kind kind, boolean add)
            throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        String selector = selector(context, generation, StringArgumentType.getString(context, "what"));
        if (selector == null) {
            return 0;
        }
        List<String> existing = current(generation.config(), kind);
        if (add == existing.contains(selector)) {
            say(context, selector + (add ? " is already on the " : " is not on the ") + kind.key + ".");
            return 1;
        }
        if (add && kind == Kind.BLACKLIST) {
            Set<String> next = new LinkedHashSet<>(existing);
            next.add(selector);
            if (eligibleUnder(generation, withEntries(generation.config(), kind, next)).isEmpty()) {
                fail(context, "That would leave no material in the pool.");
                return 0;
            }
        }
        return writeList(context, kind, list -> {
            if (add) {
                list.add(selector);
            } else {
                list.remove(selector);
            }
        }, (add ? "Added " : "Removed ") + selector + (add ? " to the " : " from the ") + kind.key + ".");
    }

    private static int list(CommandContext<CommandSourceStack> context, Kind kind) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        List<String> entries = current(generation.config(), kind);
        if (entries.isEmpty()) {
            say(context, "The " + kind.key + " is empty.");
        } else {
            say(context, "The " + kind.key + " has " + entries.size() + " entries: " + String.join(", ", entries));
        }
        if (kind == Kind.WHITELIST) {
            say(context, "Whitelist-only generation is " + (generation.config().whitelistEnabled() ? "on" : "off")
                    + (entries.isEmpty() ? " (an empty whitelist restricts nothing)." : "."));
        }
        say(context, "Pool: " + eligibleUnder(generation, generation.config()).size() + " materials.");
        return 1;
    }

    private static int clear(CommandContext<CommandSourceStack> context, Kind kind) throws CommandSyntaxException {
        int count = current(runtime().generation().config(), kind).size();
        if (count == 0) {
            say(context, "The " + kind.key + " is already empty.");
            return 1;
        }
        CommandSourceStack source = context.getSource();
        Pending.ask(source, "clear the " + kind.key + " (" + count + " entries)", () -> {
            try {
                writeList(context, kind, List::clear, "The " + kind.key + " was cleared.");
            } catch (CommandSyntaxException e) {
                source.sendFailure(Component.literal(e.getMessage()));
            }
        });
        say(context, "This removes all " + count + " entries of the " + kind.key
                + ". Type /randomchunks confirm within a minute to do it, or /randomchunks cancel.");
        return 1;
    }

    private static int setWhitelistEnabled(CommandContext<CommandSourceStack> context, boolean enabled)
            throws CommandSyntaxException {
        int result = write(context, json -> json.addProperty("whitelistEnabled", enabled),
                "Whitelist-only generation is " + (enabled ? "on." : "off."));
        if (result == 1 && enabled && runtime().generation().config().whitelist().isEmpty()) {
            say(context, "The whitelist is empty, so nothing is restricted until you add entries.");
        }
        return result;
    }

    // ---- menus ---------------------------------------------------------------------------------------------------

    private static Draft draft(CommandContext<CommandSourceStack> context, Kind kind, ServerRuntime.Generation generation) {
        return DRAFTS.computeIfAbsent(Pending.who(context.getSource()) + kind.key, key -> {
            Draft draft = new Draft();
            draft.entries.addAll(current(generation.config(), kind));
            return draft;
        });
    }

    private static List<Material> shown(ServerRuntime.Generation generation, Draft draft) {
        boolean modded = generation.config().moddedBlocks();
        return generation.catalog().candidates().stream()
                .filter(m -> modded || m.id().startsWith("minecraft:"))
                .filter(m -> draft.filter.isEmpty() || m.id().contains(draft.filter))
                .sorted(Comparator.comparing(Material::id)).toList();
    }

    private static boolean marked(ServerRuntime.Generation generation, Kind kind, Draft draft, Material material) {
        for (String selector : draft.entries) {
            if (ServerRuntime.matches(generation.config(), generation.catalog(), material, selector)) {
                return true;
            }
        }
        return false;
    }

    private static MutableComponent button(String label, String command, String hover, ChatFormatting color) {
        return Chat.button(label, command, hover, color);
    }

    private static String cmd(Kind kind, String rest) {
        return "/randomchunks " + kind.key + " " + rest;
    }

    private static int menu(CommandContext<CommandSourceStack> context, Kind kind, int page) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        Draft draft = draft(context, kind, generation);
        draft.page = page;
        return render(context, kind, generation, draft);
    }

    private static int render(CommandContext<CommandSourceStack> context, Kind kind,
                              ServerRuntime.Generation generation, Draft draft) {
        List<Material> all = shown(generation, draft);
        int pages = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        draft.page = Math.max(0, Math.min(draft.page, pages - 1));

        ModConfig preview = withEntries(generation.config(), kind, draft.entries);
        List<Material> pool = eligibleUnder(generation, preview);
        double total = totalWeight(preview, pool);
        boolean changed = !new LinkedHashSet<>(current(generation.config(), kind)).equals(draft.entries);
        say(context, Component.literal("== " + kind.key.toUpperCase(Locale.ROOT) + " menu ==" + (changed ? " (not applied)" : ""))
                .withStyle(ChatFormatting.GOLD));
        say(context, String.format(Locale.ROOT, "Pool with these choices: %d materials, an equal draw gives each %.3f%%."
                        + " %d entries%s.", pool.size(), pool.isEmpty() ? 0 : 100.0 / pool.size(), draft.entries.size(),
                draft.filter.isEmpty() ? "" : ", filter '" + draft.filter + "'"));
        if (kind == Kind.WHITELIST && draft.entries.isEmpty()) {
            say(context, "An empty whitelist restricts nothing: pick blocks to allow only those.");
        }

        for (Material material : all.subList(draft.page * PAGE_SIZE, Math.min(all.size(), (draft.page + 1) * PAGE_SIZE))) {
            boolean on = marked(generation, kind, draft, material);
            double chance = pool.contains(material) && total > 0 ? 100 * weightOf(preview, material) / total : 0;
            String label = (on ? "[x] " : "[ ] ") + shortId(material.id());
            ChatFormatting color = kind == Kind.BLACKLIST ? (on ? ChatFormatting.RED : ChatFormatting.GREEN)
                    : (on ? ChatFormatting.GREEN : ChatFormatting.GRAY);
            say(context, button(label, cmd(kind, "toggle " + material.id()), String.format(Locale.ROOT,
                    "%s, category %s, %s (chance %.3f%%). Click to toggle.", material.id(), material.category().key(),
                    on ? kind.word : "not " + kind.word, chance), color));
        }

        MutableComponent nav = Component.literal("");
        if (draft.page > 0) {
            nav.append(button("[<< prev] ", cmd(kind, "menu " + draft.page), "Previous page", ChatFormatting.AQUA));
        }
        nav.append(Component.literal("page " + (draft.page + 1) + "/" + pages + " (" + all.size() + " blocks) ")
                .withStyle(ChatFormatting.WHITE));
        if (draft.page + 1 < pages) {
            nav.append(button("[next >>]", cmd(kind, "menu " + (draft.page + 2)), "Next page", ChatFormatting.AQUA));
        }
        say(context, nav);

        MutableComponent actions = Component.literal("");
        actions.append(button("[select all shown] ", cmd(kind, "all"), "Select every block that matches the filter",
                ChatFormatting.YELLOW));
        actions.append(button("[clear shown] ", cmd(kind, "none"), "Unselect the blocks that match the filter",
                ChatFormatting.YELLOW));
        actions.append(button("[presets] ", cmd(kind, "presets"), "Categories and the performance preset",
                ChatFormatting.LIGHT_PURPLE));
        say(context, actions);
        say(context, "Search: /randomchunks " + kind.key + " search <text>" + (draft.filter.isEmpty() ? ""
                : "   (/randomchunks " + kind.key + " search with a space shows all again)"));
        MutableComponent end = Component.literal("");
        end.append(button("[APPLY] ", cmd(kind, "apply"), "Save these choices to the configuration", ChatFormatting.GREEN));
        end.append(button("[CANCEL]", cmd(kind, "discard"), "Drop these choices", ChatFormatting.RED));
        say(context, end);
        return 1;
    }

    private static int presets(CommandContext<CommandSourceStack> context, Kind kind) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        Draft draft = draft(context, kind, generation);
        ModConfig preview = withEntries(generation.config(), kind, draft.entries);
        say(context, Component.literal("== " + kind.key.toUpperCase(Locale.ROOT) + " presets ==").withStyle(ChatFormatting.GOLD));
        say(context, "Pool with these choices: " + eligibleUnder(generation, preview).size() + " materials.");
        List<String> names = new ArrayList<>(BlockGroups.NAMES);
        for (Category category : Category.values()) {
            if (category != Category.GRAVITY) {
                names.add(category.key());
            }
        }
        for (String name : names) {
            String selector = BlockGroups.isGroup(name) ? "group:" + name : "category:" + name;
            long count = generation.catalog().candidates().stream().filter(m -> ServerRuntime.matches(generation.config(),
                    generation.catalog(), m, selector)).count();
            boolean on = draft.entries.contains(selector);
            String hint = name.equals("performance") ? "leaves, glass and animated blocks: the ones that cost the most to render"
                    : name;
            say(context, button((on ? "[x] " : "[ ] ") + name + " (" + count + ")", cmd(kind, "toggle " + selector),
                    hint + ". Click to toggle.", on ? (kind == Kind.BLACKLIST ? ChatFormatting.RED : ChatFormatting.GREEN)
                            : ChatFormatting.GRAY));
        }
        MutableComponent end = Component.literal("");
        end.append(button("[blocks] ", cmd(kind, "menu 1"), "Back to the block list", ChatFormatting.AQUA));
        end.append(button("[APPLY] ", cmd(kind, "apply"), "Save these choices", ChatFormatting.GREEN));
        end.append(button("[CANCEL]", cmd(kind, "discard"), "Drop these choices", ChatFormatting.RED));
        say(context, end);
        return 1;
    }

    private static int toggle(CommandContext<CommandSourceStack> context, Kind kind) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        String selector = selector(context, generation, StringArgumentType.getString(context, "what"));
        if (selector == null) {
            return 0;
        }
        Draft draft = draft(context, kind, generation);
        if (!draft.entries.remove(selector)) {
            draft.entries.add(selector);
        }
        return selector.startsWith("category:") || selector.startsWith("group:") ? presets(context, kind)
                : render(context, kind, generation, draft);
    }

    private static int search(CommandContext<CommandSourceStack> context, Kind kind, String text)
            throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        Draft draft = draft(context, kind, generation);
        draft.filter = text.trim().toLowerCase(Locale.ROOT);
        draft.page = 0;
        return render(context, kind, generation, draft);
    }

    private static int selectAll(CommandContext<CommandSourceStack> context, Kind kind, boolean select)
            throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        Draft draft = draft(context, kind, generation);
        if (!select && draft.filter.isEmpty()) {
            draft.entries.clear();
        } else {
            for (Material material : shown(generation, draft)) {
                if (select) {
                    draft.entries.add(material.id());
                } else {
                    draft.entries.remove(material.id());
                }
            }
        }
        return render(context, kind, generation, draft);
    }

    private static int apply(CommandContext<CommandSourceStack> context, Kind kind) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        Draft draft = draft(context, kind, generation);
        if (kind == Kind.BLACKLIST && eligibleUnder(generation, withEntries(generation.config(), kind, draft.entries)).isEmpty()) {
            fail(context, "That would leave no material in the pool. Unselect some blocks first.");
            return 0;
        }
        Set<String> entries = new LinkedHashSet<>(draft.entries);
        int result = writeList(context, kind, list -> {
            list.clear();
            list.addAll(entries);
        }, "The " + kind.key + " was saved (" + entries.size() + " entries).");
        if (result == 1) {
            DRAFTS.remove(Pending.who(context.getSource()) + kind.key);
        }
        return result;
    }

    private static int discard(CommandContext<CommandSourceStack> context, Kind kind) {
        DRAFTS.remove(Pending.who(context.getSource()) + kind.key);
        say(context, "The " + kind.key + " menu choices were dropped; nothing was saved.");
        return 1;
    }

    static void dropDrafts(CommandSourceStack source) {
        String who = Pending.who(source);
        DRAFTS.keySet().removeIf(key -> key.startsWith(who));
    }

    // ---- weights -------------------------------------------------------------------------------------------------

    private static String[] split(CommandContext<CommandSourceStack> context, int wanted) {
        String[] parts = StringArgumentType.getString(context, "what").trim().split("\\s+");
        if (parts.length != wanted) {
            fail(context, "Expected " + wanted + " value(s), for example: /randomchunks weight set oak_planks 4");
            return null;
        }
        return parts;
    }

    private static Material material(CommandContext<CommandSourceStack> context, ServerRuntime.Generation generation,
                                     String raw) {
        String text = raw.toLowerCase(Locale.ROOT);
        String id = text.contains(":") ? text : "minecraft:" + text;
        Material found = generation.catalog().candidates().stream().filter(m -> m.id().equals(id)).findFirst().orElse(null);
        if (found == null) {
            fail(context, "'" + text + "' is not a block that can fill a chunk. /randomchunks catalog lists them.");
        }
        return found;
    }

    private static int weightSet(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        String[] parts = split(context, 2);
        if (parts == null) {
            return 0;
        }
        Material material = material(context, generation, parts[0]);
        if (material == null) {
            return 0;
        }
        double value;
        try {
            value = Double.parseDouble(parts[1]);
        } catch (NumberFormatException e) {
            fail(context, "'" + parts[1] + "' is not a number.");
            return 0;
        }
        if (!(value >= 0 && value <= 1000)) {
            fail(context, "The weight must be between 0 and 1000 (1 is the default, 0 removes the block).");
            return 0;
        }
        ModConfig config = generation.config();
        if (value == 0 && eligibleUnder(generation, config).stream().allMatch(m -> m.id().equals(material.id())
                || weightOf(config, m) <= 0)) {
            fail(context, "That would leave no material in the pool.");
            return 0;
        }
        int result = write(context, json -> {
            JsonObject weights = json.has("materialWeights") && json.get("materialWeights").isJsonObject()
                    ? json.getAsJsonObject("materialWeights") : new JsonObject();
            if (value == 1.0) {
                weights.remove(material.id());
            } else {
                weights.addProperty(material.id(), value);
            }
            json.add("materialWeights", weights);
        }, material.id() + " now has weight " + trim(value) + ".");
        if (result == 1) {
            describe(context, runtime().generation(), material);
        }
        return result;
    }

    private static String trim(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : String.format(Locale.ROOT, "%.3f", value);
    }

    private static void describe(CommandContext<CommandSourceStack> context, ServerRuntime.Generation generation,
                                 Material material) {
        ModConfig config = generation.config();
        List<Material> pool = eligibleUnder(generation, config);
        double total = totalWeight(config, pool);
        double weight = weightOf(config, material);
        if (!pool.contains(material)) {
            say(context, material.id() + " is not in the pool (excluded by a list or a setting), so it never fills a chunk.");
        } else {
            say(context, String.format(Locale.ROOT, "%s: weight %s of %s, chance per draw %.3f%% (equal weights would give %.3f%%).",
                    material.id(), trim(weight), trim(total), total > 0 ? 100 * weight / total : 0,
                    pool.isEmpty() ? 0 : 100.0 / pool.size()));
        }
    }

    private static int weightGet(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        String[] parts = split(context, 1);
        if (parts == null) {
            return 0;
        }
        Material material = material(context, generation, parts[0]);
        if (material == null) {
            return 0;
        }
        describe(context, generation, material);
        return 1;
    }

    private static int weightList(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ModConfig config = runtime().generation().config();
        if (config.materialWeights().isEmpty()) {
            say(context, "No custom weights: every material in the pool is equally likely.");
        } else {
            say(context, config.materialWeights().size() + " custom weights:");
            config.materialWeights().entrySet().stream().sorted(Map.Entry.comparingByKey())
                    .forEach(e -> say(context, "  " + e.getKey() + " = " + trim(e.getValue())));
        }
        return 1;
    }

    private static int weightReset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        String[] parts = split(context, 1);
        if (parts == null) {
            return 0;
        }
        Material material = material(context, generation, parts[0]);
        if (material == null) {
            return 0;
        }
        return write(context, json -> {
            if (json.has("materialWeights") && json.get("materialWeights").isJsonObject()) {
                json.getAsJsonObject("materialWeights").remove(material.id());
            }
        }, material.id() + " is back to the default weight 1.");
    }

    private static int weightResetAll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        int count = runtime().generation().config().materialWeights().size();
        if (count == 0) {
            say(context, "No custom weights are set.");
            return 1;
        }
        CommandSourceStack source = context.getSource();
        Pending.ask(source, "reset " + count + " custom weights", () -> {
            try {
                write(context, json -> json.add("materialWeights", new JsonObject()), "All weights are back to 1.");
            } catch (CommandSyntaxException e) {
                source.sendFailure(Component.literal(e.getMessage()));
            }
        });
        say(context, "This removes " + count + " custom weights. Type /randomchunks confirm within a minute, or /randomchunks cancel.");
        return 1;
    }

    // ---- modded blocks -------------------------------------------------------------------------------------------

    private static int setModded(CommandContext<CommandSourceStack> context, boolean enabled) throws CommandSyntaxException {
        int found = moddedCount(runtime().generation());
        int result = write(context, json -> json.addProperty("moddedBlocks", enabled),
                "Modded blocks are " + (enabled ? "on" : "off") + ".");
        if (result == 1 && enabled) {
            say(context, found + " eligible modded materials were found. The pool changes, so use a new world or new areas"
                    + " for a consistent layout. This is experimental.");
        }
        return result;
    }

    private static int moddedCount(ServerRuntime.Generation generation) {
        return (int) generation.catalog().candidates().stream().filter(m -> !m.id().startsWith("minecraft:")).count();
    }

    private static int moddedStatus(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerRuntime.Generation generation = runtime().generation();
        List<Material> modded = generation.catalog().candidates().stream().filter(m -> !m.id().startsWith("minecraft:")).toList();
        say(context, "Modded blocks are " + (generation.config().moddedBlocks() ? "on" : "off (the default)")
                + ". Experimental: only tested with the small block mod listed in KNOWN_LIMITATIONS.md.");
        Map<String, Long> byNamespace = new java.util.TreeMap<>();
        for (Material material : modded) {
            byNamespace.merge(material.id().substring(0, material.id().indexOf(':')), 1L, Long::sum);
        }
        if (modded.isEmpty()) {
            say(context, "No eligible modded block was found (full solid cubes without block entity, ticking or gravity).");
        } else {
            say(context, modded.size() + " eligible modded materials: " + byNamespace);
        }
        say(context, "Pool right now: " + eligibleUnder(generation, generation.config()).size() + " materials.");
        return 1;
    }
}
