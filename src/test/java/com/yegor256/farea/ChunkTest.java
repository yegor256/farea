/*
 * SPDX-FileCopyrightText: Copyright (c) 2023-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.farea;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;

/**
 * Test case for {@link Chunk}.
 *
 * @since 1.0.0
 */
final class ChunkTest {

    @Test
    void decodesNonAsciiAsUnicode() {
        MatcherAssert.assertThat(
            "UTF-8 text is decoded without corruption",
            new Chunk(
                "héllo 日本".getBytes(StandardCharsets.UTF_8), true
            ).lines(),
            Matchers.contains("héllo 日本")
        );
    }

    @Test
    void hidesHalfWrittenLine() {
        MatcherAssert.assertThat(
            "an unfinished line is not printed yet",
            new Chunk(
                "[INFO] Building my-art".getBytes(StandardCharsets.UTF_8),
                false
            ).lines(),
            Matchers.empty()
        );
    }

    @Test
    void consumesNothingBeforeNewline() {
        MatcherAssert.assertThat(
            "no bytes are consumed before the line is complete",
            new Chunk(
                "[INFO] Building my-art".getBytes(StandardCharsets.UTF_8),
                false
            ).consumed(),
            Matchers.equalTo(0)
        );
    }

    @Test
    void joinsLineOnceItIsComplete() {
        MatcherAssert.assertThat(
            "the two halves are joined into one line",
            new Chunk(
                ChunkTest.withNewline("[INFO] Building my-artifact 1.0"),
                false
            ).lines(),
            Matchers.contains("[INFO] Building my-artifact 1.0")
        );
    }

    @Test
    void flushesRemainderWhenLast() {
        MatcherAssert.assertThat(
            "the last line is flushed even without a newline",
            new Chunk(
                "the final line, no newline".getBytes(StandardCharsets.UTF_8),
                true
            ).lines(),
            Matchers.contains("the final line, no newline")
        );
    }

    @Test
    void consumesAllBytesOnLastRead() {
        final byte[] bytes =
            "the final line, no newline".getBytes(StandardCharsets.UTF_8);
        MatcherAssert.assertThat(
            "all remaining bytes are consumed on the last read",
            new Chunk(bytes, true).consumed(),
            Matchers.equalTo(bytes.length)
        );
    }

    private static byte[] withNewline(final String text) {
        final byte[] body = text.getBytes(StandardCharsets.UTF_8);
        final byte[] result = Arrays.copyOf(body, body.length + 1);
        result[body.length] = '\n';
        return result;
    }
}
