package com.thewinterframework.configurate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.yaml.NodeStyle;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

/** Utility to write YAML files while preserving the user's custom comments, custom keys, and formatting. */
final class YamlCommentWriter {

    private static final int INDENT = 2;

    private YamlCommentWriter() {}

    /**
     * Writes the changed values and leaves every other line as it is.
     *
     * @param configPath the file to update
     * @param file the values the file has now
     * @param target the values it must have
     * @param previous the values before the change, or {@code null} if only {@code target} is known. Keys that the file
     *     lacks are written only if they changed, because the user may have removed them on purpose
     */
    static void write(
            final @NotNull Path configPath,
            final @NotNull ConfigurationNode file,
            final @NotNull ConfigurationNode target,
            final @Nullable ConfigurationNode previous)
            throws IOException {
        final var tree = parse(Files.readAllLines(configPath, StandardCharsets.UTF_8));
        final var output = new ArrayList<String>();
        if (tree.children.isEmpty() && !unchanged(file, target, previous)) {
            // Nothing but comments, or an inline map such as {}: no line can be kept next to the new keys.
            tree.valueLines.clear();
            writeChildren(tree, CommentedConfigurationNode.root(), target, previous, output);
        } else {
            output.addAll(tree.valueLines);
            writeChildren(tree, file, target, previous, output);
        }
        output.addAll(tree.trailingComments);

        // Never replace a readable file with one that cannot be loaded again.
        YamlConfigurationLoader.builder().buildAndLoadString(String.join("\n", output));
        Files.write(configPath, output, StandardCharsets.UTF_8);
    }

    private static void writeChildren(
            final @NotNull YamlNode tree,
            final @NotNull ConfigurationNode file,
            final @NotNull ConfigurationNode target,
            final @Nullable ConfigurationNode previous,
            final @NotNull List<String> output)
            throws IOException {
        var indent = 0;
        for (final var child : tree.children) {
            indent = child.indent;
            final var fileChild = child(file, child.key);
            final var targetChild = child(target, child.key);
            final var previousChild = child(previous, child.key);
            if (fileChild == null
                    || targetChild == null && previousChild == null
                    || targetChild != null && unchanged(fileChild, targetChild, previousChild)) {
                writeAsIs(child, output);
            } else if (targetChild != null) {
                output.addAll(child.comments);
                if (fileChild.isMap()
                        && targetChild.isMap()
                        && !targetChild.childrenMap().isEmpty()
                        && !child.children.isEmpty()) {
                    output.add(child.keyLine);
                    output.addAll(child.valueLines);
                    writeChildren(child, fileChild, targetChild, previousChild, output);
                } else {
                    output.addAll(render(fileChild.key(), targetChild, indent, inlineComment(child.keyLine)));
                }
            }
        }

        for (final var added : target.childrenMap().values()) {
            final var key = String.valueOf(added.key());
            final var previousChild = child(previous, key);
            if (child(file, key) == null
                    && (previousChild == null || !Objects.equals(previousChild.raw(), added.raw()))) {
                output.addAll(render(added.key(), added, indent, null));
            }
        }
    }

    private static boolean unchanged(
            final @NotNull ConfigurationNode file,
            final @NotNull ConfigurationNode target,
            final @Nullable ConfigurationNode previous) {
        return Objects.equals(file.raw(), target.raw())
                || previous != null && Objects.equals(previous.raw(), target.raw());
    }

    /** Finds a child by the text of its key, since YAML also has numeric and boolean keys. */
    private static @Nullable ConfigurationNode child(
            final @Nullable ConfigurationNode parent, final @NotNull String key) {
        if (parent == null) {
            return null;
        }
        for (final var entry : parent.childrenMap().entrySet()) {
            if (String.valueOf(entry.getKey()).equals(key)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static void writeAsIs(final @NotNull YamlNode tree, final @NotNull List<String> output) {
        output.addAll(tree.comments);
        output.add(tree.keyLine);
        output.addAll(tree.valueLines);
        tree.children.forEach(child -> writeAsIs(child, output));
    }

    private static @NotNull List<String> render(
            final @Nullable Object key,
            final @NotNull ConfigurationNode value,
            final int indent,
            final @Nullable String inlineComment)
            throws IOException {
        final var root = CommentedConfigurationNode.root();
        root.node(key).from(value);
        final var yaml = YamlConfigurationLoader.builder()
                .nodeStyle(NodeStyle.BLOCK)
                .indent(INDENT)
                .buildAndSaveString(root);

        final var lines = new ArrayList<String>();
        yaml.stripTrailing().lines().forEach(line -> lines.add(line.isEmpty() ? line : " ".repeat(indent) + line));
        if (inlineComment != null && (lines.size() == 1 || value.isMap() || value.isList())) {
            lines.set(0, lines.getFirst() + " " + inlineComment);
        }
        return lines;
    }

    private static @Nullable String inlineComment(final @NotNull String keyLine) {
        final var trimmed = keyLine.trim();
        return extractInlineComment(trimmed.substring(findYamlKeyColon(trimmed) + 1));
    }

    private static final class YamlNode {
        @Nullable
        String key;

        @NotNull
        List<String> trailingComments = new ArrayList<>();

        int indent = -1;

        @NotNull
        List<String> comments = new ArrayList<>();

        @Nullable
        String keyLine;

        @NotNull
        List<String> valueLines = new ArrayList<>();
        /** A list, because lines of a text block can look like the same key twice. */
        @NotNull
        List<YamlNode> children = new ArrayList<>();
    }

    private static @NotNull YamlNode parse(final @NotNull List<String> lines) {
        final var root = new YamlNode();
        var current = root;
        final var stack = new ArrayList<YamlNode>();
        stack.add(root);

        final var pendingComments = new ArrayList<String>();

        var insideOpenQuote = false;
        var openQuoteChar = ' ';

        for (final var line : lines) {
            final var trimmed = line.trim();

            if (insideOpenQuote) {
                current.valueLines.addAll(pendingComments);
                pendingComments.clear();
                current.valueLines.add(line);
                if (lineClosesQuote(trimmed, openQuoteChar)) {
                    insideOpenQuote = false;
                }
                continue;
            }

            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                pendingComments.add(line);
                continue;
            }

            final var indent = countLeadingSpaces(line);
            final var colonIndex = findYamlKeyColon(trimmed);
            final var isKey =
                    colonIndex >= 0 && !trimmed.startsWith("-") && !isContinuationLine(indent, current, stack);

            if (isKey) {
                while (stack.size() > 1 && stack.get(stack.size() - 1).indent >= indent) {
                    stack.remove(stack.size() - 1);
                }
                final var parent = stack.get(stack.size() - 1);

                final var node = new YamlNode();
                node.key = unquote(trimmed.substring(0, colonIndex).trim());
                node.indent = indent;
                node.comments.addAll(pendingComments);
                pendingComments.clear();
                node.keyLine = line;

                parent.children.add(node);
                stack.add(node);
                current = node;

                final var afterColon = trimmed.substring(colonIndex + 1).trim();
                if (!afterColon.isEmpty()) {
                    final var firstChar = afterColon.charAt(0);
                    if (firstChar == '"' || firstChar == '\'') {
                        if (!isQuoteClosed(afterColon, firstChar)) {
                            insideOpenQuote = true;
                            openQuoteChar = firstChar;
                        }
                    }
                }
            } else {
                current.valueLines.addAll(pendingComments);
                pendingComments.clear();
                current.valueLines.add(line);
            }
        }
        root.trailingComments.addAll(pendingComments);
        return root;
    }

    private static int countLeadingSpaces(final @NotNull String line) {
        int count = 0;
        for (final char c : line.toCharArray()) {
            if (c == ' ') {
                count++;
            } else {
                break;
            }
        }
        return count;
    }

    /**
     * Finds a colon that is a valid YAML key separator: not inside quotes, and followed by a space or at the end of the
     * string. This prevents matching colons inside values like MiniMessage tags or URLs.
     */
    private static int findYamlKeyColon(final @NotNull String str) {
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        for (int i = 0; i < str.length(); i++) {
            final char c = str.charAt(i);
            if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
            } else if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
            } else if (c == ':' && !inSingleQuote && !inDoubleQuote) {
                if (i + 1 == str.length() || str.charAt(i + 1) == ' ') {
                    return i;
                }
            }
        }
        return -1;
    }

    /**
     * Returns true if the given line is a continuation line of a multi-line scalar. A continuation line has greater
     * indentation than the current node AND the current node already has value lines (meaning its scalar started on a
     * previous line) OR the current node is a list-item context.
     */
    private static boolean isContinuationLine(
            final int indent, final @NotNull YamlNode current, final java.util.@NotNull List<YamlNode> stack) {
        if (stack.size() <= 1) {
            return false;
        }
        if (!current.valueLines.isEmpty() && indent > current.indent) {
            return true;
        }
        final var parent = stack.get(stack.size() - 1);
        return !parent.children.isEmpty() && indent > current.indent + 1;
    }

    /** Returns true if the given string value has a closed quote of the given type. */
    private static boolean isQuoteClosed(final @NotNull String value, final char quoteChar) {
        boolean open = false;
        for (int i = 0; i < value.length(); i++) {
            final char c = value.charAt(i);
            if (c == quoteChar) {
                if (quoteChar == '\'' && i + 1 < value.length() && value.charAt(i + 1) == '\'') {
                    i++;
                } else {
                    open = !open;
                }
            } else if (c == '\\' && quoteChar == '"' && i + 1 < value.length()) {
                i++;
            }
        }
        return !open;
    }

    /** Returns true if this continuation line closes an open quote. */
    private static boolean lineClosesQuote(final @NotNull String trimmed, final char quoteChar) {
        boolean inEscape = false;
        int lastQuoteIndex = -1;
        for (int i = 0; i < trimmed.length(); i++) {
            final char c = trimmed.charAt(i);
            if (inEscape) {
                inEscape = false;
            } else if (c == '\\' && quoteChar == '"') {
                inEscape = true;
            } else if (c == quoteChar) {
                if (quoteChar == '\'' && i + 1 < trimmed.length() && trimmed.charAt(i + 1) == '\'') {
                    i++;
                } else {
                    lastQuoteIndex = i;
                }
            }
        }
        return lastQuoteIndex >= 0;
    }

    private static @NotNull String unquote(final @NotNull String str) {
        if (str.length() >= 2) {
            if ((str.startsWith("'") && str.endsWith("'")) || (str.startsWith("\"") && str.endsWith("\""))) {
                return str.substring(1, str.length() - 1);
            }
        }
        return str;
    }

    private static @Nullable String extractInlineComment(final @NotNull String value) {
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        for (int i = 0; i < value.length(); i++) {
            final char c = value.charAt(i);
            if (c == '\'' && !inDoubleQuote) {
                inSingleQuote = !inSingleQuote;
            } else if (c == '"' && !inSingleQuote) {
                inDoubleQuote = !inDoubleQuote;
            } else if (c == '#' && !inSingleQuote && !inDoubleQuote && i > 0 && value.charAt(i - 1) == ' ') {
                return value.substring(i);
            }
        }
        return null;
    }
}
