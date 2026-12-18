/*
 * SPDX-FileCopyrightText: Copyright (c) 2023-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.farea;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collection;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Test case for {@link Tail}.
 *
 * @since 1.0.0
 */
final class TailTest {

    @Test
    void decodesNonAsciiAcrossBlocks(@TempDir final Path dir) throws IOException {
        final Path log = dir.resolve("log.txt");
        Files.write(log, TailTest.lines("héllo 日本"));
        final Collection<String> lines = new ArrayList<>(0);
        new Tail(lines::add, 2).read(log, 0L);
        MatcherAssert.assertThat(
            "multi-byte characters split between blocks are decoded",
            lines,
            Matchers.contains("héllo 日本")
        );
    }

    @Test
    void readsBacklogInManyBlocks(@TempDir final Path dir) throws IOException {
        final Path log = dir.resolve("log.txt");
        Files.write(
            log,
            TailTest.lines("[INFO] first line", "[INFO] second", "", "[INFO] third")
        );
        final Collection<String> lines = new ArrayList<>(0);
        new Tail(lines::add, 5).read(log, 0L);
        MatcherAssert.assertThat(
            "all complete lines are read, block by block",
            lines,
            Matchers.contains("[INFO] first line", "[INFO] second", "", "[INFO] third")
        );
    }

    @Test
    void movesToEndOfFile(@TempDir final Path dir) throws IOException {
        final Path log = dir.resolve("log.txt");
        Files.write(log, TailTest.lines("[INFO] one", "[INFO] two", "[INFO] three"));
        MatcherAssert.assertThat(
            "the position moves to the end of the file",
            new Tail(line -> { }, 4).read(log, 0L),
            Matchers.equalTo(Files.size(log))
        );
    }

    @Test
    void stripsCarriageReturn(@TempDir final Path dir) throws IOException {
        final Path log = dir.resolve("log.txt");
        final ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.write("[INFO] windows".getBytes(StandardCharsets.UTF_8));
        data.write('\r');
        data.write('\n');
        Files.write(log, data.toByteArray());
        final Collection<String> lines = new ArrayList<>(0);
        new Tail(lines::add, 3).read(log, 0L);
        MatcherAssert.assertThat(
            "the CR of a CRLF terminator is dropped",
            lines,
            Matchers.contains("[INFO] windows")
        );
    }

    @Test
    void hidesHalfWrittenLine(@TempDir final Path dir) throws IOException {
        final Path log = dir.resolve("log.txt");
        Files.write(log, "[INFO] Building my-art".getBytes(StandardCharsets.UTF_8));
        final Collection<String> lines = new ArrayList<>(0);
        new Tail(lines::add, 4).read(log, 0L);
        MatcherAssert.assertThat(
            "an unfinished line is not printed yet",
            lines,
            Matchers.empty()
        );
    }

    @Test
    void joinsLineOnceItIsComplete(@TempDir final Path dir) throws IOException {
        final Path log = dir.resolve("log.txt");
        Files.write(log, "[INFO] Building my-art".getBytes(StandardCharsets.UTF_8));
        final Collection<String> lines = new ArrayList<>(0);
        final Tail tail = new Tail(lines::add, 4);
        final long pos = tail.read(log, 0L);
        Files.write(log, TailTest.lines("ifact 1.0"), StandardOpenOption.APPEND);
        tail.read(log, pos);
        MatcherAssert.assertThat(
            "the two halves are joined into one line",
            lines,
            Matchers.contains("[INFO] Building my-artifact 1.0")
        );
    }

    @Test
    void drainsLastLineWithoutNewline(@TempDir final Path dir)
        throws IOException {
        final Path log = dir.resolve("log.txt");
        final ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.write(TailTest.lines("[INFO] done"));
        data.write("[INFO] BUILD SUCCESS".getBytes(StandardCharsets.UTF_8));
        Files.write(log, data.toByteArray());
        final Collection<String> lines = new ArrayList<>(0);
        final Tail tail = new Tail(lines::add, 3);
        tail.read(log, 0L);
        tail.close();
        MatcherAssert.assertThat(
            "the final line is printed when the tail is closed",
            lines,
            Matchers.contains("[INFO] done", "[INFO] BUILD SUCCESS")
        );
    }

    private static byte[] lines(final String... lines) {
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (final String line : lines) {
            final byte[] bytes = line.getBytes(StandardCharsets.UTF_8);
            out.write(bytes, 0, bytes.length);
            out.write('\n');
        }
        return out.toByteArray();
    }
}
