/*
 * SPDX-FileCopyrightText: Copyright (c) 2023-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.farea;

import java.io.IOException;
import org.xembly.Directives;

/**
 * Dependency inside Dependencies.
 *
 * @since 0.0.1
 */
final class DtDependency implements Dependency {

    /**
     * Location.
     */
    private final Pom pom;

    /**
     * One-based position in the dependency list.
     */
    private final int position;

    /**
     * Ctor.
     *
     * @param file The POM
     * @param index Dependency position
     */
    DtDependency(final Pom file, final int index) {
        this.pom = file;
        this.position = index;
    }

    @Override
    public Dependency scope(final String scp) throws IOException {
        this.pom.modify(
            this.entry().addIf("scope").set(scp)
        );
        return this;
    }

    @Override
    public Dependency classifier(final String classifier) throws IOException {
        this.pom.modify(
            this.entry().addIf("classifier").set(classifier)
        );
        return this;
    }

    private Directives entry() {
        return new Directives().xpath(
            String.format("/project/dependencies/dependency[%d]", this.position)
        ).strict(1);
    }
}
