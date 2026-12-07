/*
 * SPDX-FileCopyrightText: Copyright (c) 2023-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.farea;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.function.Consumer;

/**
 * Tail of a growing log file, split into complete UTF-8 lines.
 *
 * <p>The file is read in fixed-size blocks, so a large backlog never
 * has to fit into memory at once. Every complete line is passed to the
 * target as soon as its newline is read. A line that has no newline yet
 * is kept until the next read, or until {@link #close()} is called.</p>
 *
 * <p>The class is NOT thread-safe.</p>
 *
 * @since 1.0.0
 */
final class Tail {

    /**
     * Where to send complete lines.
     */
    private final Consumer<String> target;

    /**
     * Size of a block to read, in bytes.
     */
    private final int block;

    /**
     * Bytes of the line that is not finished yet.
     */
    private final ByteArrayOutputStream pending;

    /**
     * Ctor.
     *
     * @param tgt Where to send complete lines
     */
    Tail(final Consumer<String> tgt) {
        this(tgt, 8192);
    }

    /**
     * Ctor.
     *
     * @param tgt Where to send complete lines
     * @param size Size of a block to read, in bytes
     */
    Tail(final Consumer<String> tgt, final int size) {
        this.target = tgt;
        this.block = size;
        this.pending = new ByteArrayOutputStream();
    }

    /**
     * Read the file from the given position up to its current end.
     *
     * @param log The file
     * @param pos Position to start reading from
     * @return New position
     * @throws IOException If fails
     */
    long read(final Path log, final long pos) throws IOException {
        long result = pos;
        try (RandomAccessFile reader = new RandomAccessFile(log.toFile(), "r")) {
            final long length = reader.length();
            if (length < pos) {
                result = length;
            } else {
                reader.seek(pos);
                final byte[] buf = new byte[this.block];
                while (result < length) {
                    final int got = reader.read(
                        buf, 0, (int) Math.min(buf.length, length - result)
                    );
                    if (got < 0) {
                        break;
                    }
                    this.push(buf, got);
                    result += got;
                }
            }
        }
        return result;
    }

    /**
     * Send the unfinished line, if any, to the target.
     */
    void close() {
        if (this.pending.size() > 0) {
            this.emit();
        }
    }

    private void push(final byte[] buf, final int len) {
        for (int idx = 0; idx < len; ++idx) {
            if (buf[idx] == '\n') {
                this.emit();
            } else {
                this.pending.write(buf[idx]);
            }
        }
    }

    private void emit() {
        final byte[] bytes = this.pending.toByteArray();
        int finish = bytes.length;
        if (finish > 0 && bytes[finish - 1] == '\r') {
            --finish;
        }
        this.target.accept(new String(bytes, 0, finish, StandardCharsets.UTF_8));
        this.pending.reset();
    }
}
