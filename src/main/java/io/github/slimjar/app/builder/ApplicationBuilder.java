package io.github.slimjar.app.builder;

import io.github.slimjar.resolver.data.Repository;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.util.List;

public final class ApplicationBuilder {

    public static ApplicationBuilder appending(final String applicationName) {
        return new ApplicationBuilder();
    }

    public ApplicationBuilder downloadDirectoryPath(final Path downloadDirectoryPath) {
        return this;
    }

    public ApplicationBuilder internalRepositories(final List<Repository> repositories) {
        return this;
    }

    public void build() throws IOException, ReflectiveOperationException, URISyntaxException, NoSuchAlgorithmException {
    }
}