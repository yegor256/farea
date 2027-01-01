/*
 * SPDX-FileCopyrightText: Copyright (c) 2023-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.yegor256.farea;

import com.jcabi.matchers.XhtmlMatchers;
import com.yegor256.Mktmp;
import com.yegor256.MktmpResolver;
import java.io.IOException;
import java.nio.file.Path;
import org.hamcrest.MatcherAssert;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Test case for {@link DtDependency}.
 *
 * @since 0.1.0
 */
@ExtendWith(MktmpResolver.class)
final class DtDependencyTest {

    @Test
    void setsDependencyScope(@Mktmp final Path dir) throws IOException {
        final Pom pom = new Pom(dir.resolve("pom-1.xml"));
        new DtDependencies(dir, pom).append("g", "a", "1.0-SNAPSHOT").scope("test");
        MatcherAssert.assertThat(
            "Sets dependency scope",
            XhtmlMatchers.xhtml(pom.xml()),
            XhtmlMatchers.hasXPaths(
                "//dependency[groupId='g']",
                "//dependency[artifactId='a']",
                "//dependency[version='1.0-SNAPSHOT']",
                "//dependency[scope='test']"
            )
        );
    }

    @Test
    void setsDependencyClassifier(@Mktmp final Path dir) throws IOException {
        final Pom pom = new Pom(dir.resolve("pom-2.xml"));
        new DtDependencies(dir, pom)
            .append("foo", "bar", "0.0.1")
            .scope("provided")
            .classifier("jar");
        MatcherAssert.assertThat(
            "Sets dependency classifier",
            XhtmlMatchers.xhtml(pom.xml()),
            XhtmlMatchers.hasXPaths(
                "//dependency[groupId='foo']",
                "//dependency[artifactId='bar']",
                "//dependency[version='0.0.1']",
                "//dependency[scope='provided']",
                "//dependency[classifier='jar']"
            )
        );
    }

    @Test
    void updatesOnlyTheAppendedDependency(@Mktmp final Path dir) throws IOException {
        final Pom pom = new Pom(dir.resolve("pom.xml"));
        final Dependencies deps = new DtDependencies(dir, pom);
        final Dependency first = deps.append("junit", "junit", "4.13.2");
        final Dependency second = deps.append("junit", "junit", "4.13.2");
        first.classifier("sources");
        second.scope("test");
        MatcherAssert.assertThat(
            "Each handle updates only its own dependency",
            XhtmlMatchers.xhtml(pom.xml()),
            XhtmlMatchers.hasXPaths(
                "//dependency[1][classifier='sources' and not(scope)]",
                "//dependency[2][scope='test' and not(classifier)]"
            )
        );
    }
}
