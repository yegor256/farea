/*
 * SPDX-FileCopyrightText: Copyright (c) 2023-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.farea;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;

/**
 * A chunk of bytes read from a log file, split into complete text lines.
 *
 * <p>Bytes are decoded as UTF-8, so non-ASCII characters are not corrupted.
 * A trailing line that has no newline yet is not returned by {@link #lines()}
 * and is not counted by {@link #consumed()}, unless the chunk is marked as
 * complete. This way the caller can keep the unfinished tail for the next
 * read, instead of printing half a line.</p>
 *
 * @since 1.0.0
 */
final class Chunk {

    /**
     * The bytes read from the log.
     */
    private final byte[] bytes;

    /**
     * Is this the last chunk, to be flushed entirely?
     */
    private final boolean last;

    /**
     * Ctor.
     *
     * @param data The bytes read from the log
     * @param complete TRUE if the remaining bytes must be flushed entirely
     */
    Chunk(final byte[] data, final boolean complete) {
        this.bytes = data.clone();
        this.last = complete;
    }

    /**
     * How many bytes may be consumed, so the caller can advance past them.
     *
     * @return Number of bytes
     */
    int consumed() {
        return this.limit();
    }

    /**
     * Complete lines, decoded as UTF-8, without their line terminators.
     *
     * @return Lines
     */
    Collection<String> lines() {
        final Collection<String> lines = new ArrayList<>(0);
        final int limit = this.limit();
        int start = 0;
        for (int idx = 0; idx < limit; ++idx) {
            if (this.bytes[idx] == '\n') {
                lines.add(this.decode(start, idx));
                start = idx + 1;
            }
        }
        if (this.last && start < limit) {
            lines.add(this.decode(start, limit));
        }
        return lines;
    }

    private int limit() {
        int result = this.bytes.length;
        if (!this.last) {
            result = 0;
            for (int idx = this.bytes.length - 1; idx >= 0; --idx) {
                if (this.bytes[idx] == '\n') {
                    result = idx + 1;
                    break;
                }
            }
        }
        return result;
    }

    private String decode(final int from, final int upto) {
        int finish = upto;
        if (finish > from && this.bytes[finish - 1] == '\r') {
            --finish;
        }
        return new String(
            Arrays.copyOfRange(this.bytes, from, finish),
            StandardCharsets.UTF_8
        );
    }
}
