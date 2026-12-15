package com.uxplima.crates.adapter.outbound;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.uxplima.crates.domain.Localised;
import com.uxplima.uxmlib.config.HoconConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ContentTextTest {

    private static final Locale TURKISH = Locale.forLanguageTag("tr");

    private static final List<String> SHIPPED = List.of(
            "config.conf",
            "crates/common.conf",
            "crates/elite.conf",
            "keys/common-key.conf",
            "keys/elite-key.conf",
            "rewards/legendary-sword.conf",
            "envoys/supply-drop.conf");

    @TempDir
    Path folder;

    @AfterEach
    void forgetTheLines() {
        ContentLines.use(Map.of(), Locale.ENGLISH);
    }

    private HoconConfig file(String text) throws IOException {
        Path file = Files.createTempFile(folder, "content", ".conf");
        Files.writeString(file, text);
        return HoconConfig.load(file);
    }

    private static void lines() {
        ContentLines.use(
                Map.of(
                        Locale.ENGLISH,
                        Map.of("content.crates.common.name", "Common Crate"),
                        TURKISH,
                        Map.of("content.crates.common.name", "Sıradan Sandık")),
                Locale.ENGLISH);
    }

    @Test
    void aNameThatPointsAtALineReadsThatLineInEachLanguage() throws IOException {
        lines();

        Localised name =
                ContentText.read(file("name = \"@content.crates.common.name\"").nodeAt("name"), "");

        assertThat(name.in(TURKISH)).isEqualTo("Sıradan Sandık");
        assertThat(name.in(Locale.ENGLISH)).isEqualTo("Common Crate");
        assertThat(name.in(Locale.GERMAN)).as("a language no file writes").isEqualTo("Common Crate");
    }

    @Test
    void eachLineOfABlockMayPointAtALine() throws IOException {
        lines();

        List<Localised> lore =
                ContentText.readLines(file("lore = [ \"@content.crates.common.name\", \"<subtext>plain\" ]")
                        .nodeAt("lore"));

        assertThat(lore).extracting(line -> line.in(TURKISH)).containsExactly("Sıradan Sandık", "<subtext>plain");
    }

    @Test
    void aLineNoFileHoldsStaysTheTextItIs() throws IOException {
        lines();

        Localised name = ContentText.read(file("name = \"@missing.line\"").nodeAt("name"), "");

        assertThat(name.in(TURKISH)).isEqualTo("@missing.line");
    }

    @Test
    void theOtherShapesStillRead() throws IOException {
        lines();
        HoconConfig config = file("""
                one = "Common Key"
                each { en = "Common Key", tr = "Sıradan Anahtar" }
                """);

        assertThat(ContentText.read(config.nodeAt("one"), "").in(TURKISH)).isEqualTo("Common Key");
        assertThat(ContentText.read(config.nodeAt("each"), "").in(TURKISH)).isEqualTo("Sıradan Anahtar");
    }

    @Test
    void everyLineTheShippedContentNamesIsInEveryLanguage() throws IOException {
        Pattern named = Pattern.compile("\"@([a-z0-9-]+(?:\\.[a-z0-9_-]+)+)\"");
        Set<String> keys = new TreeSet<>();
        for (String content : SHIPPED) {
            Matcher found = named.matcher(resource(content));
            while (found.find()) {
                keys.add(found.group(1));
            }
        }
        assertThat(keys).contains("content.crates.common.name", "content.keys.elite-key.name");
        for (String language : List.of("en", "tr")) {
            HoconConfig messages = file(resource("messages/messages_" + language + ".conf"));
            assertThat(keys)
                    .as("lines missing from messages_" + language)
                    .allSatisfy(key -> assertThat(
                                    messages.nodeAt((Object[]) key.split("\\.")).virtual())
                            .as(key)
                            .isFalse());
        }
    }

    private String resource(String name) throws IOException {
        try (InputStream in = Objects.requireNonNull(getClass().getResourceAsStream("/" + name), name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
