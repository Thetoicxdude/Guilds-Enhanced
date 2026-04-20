package io.github.slimjar.resolver.data;

import java.net.URL;

public final class Repository {

    private final URL url;

    public Repository(final URL url) {
        this.url = url;
    }

    public URL getUrl() {
        return this.url;
    }
}