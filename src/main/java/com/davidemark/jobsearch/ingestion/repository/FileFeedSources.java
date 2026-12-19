package com.davidemark.jobsearch.ingestion.repository;

import com.davidemark.jobsearch.ingestion.dto.FeedSource;
import com.davidemark.jobsearch.ingestion.service.FeedSources;
import com.davidemark.jobsearch.ingestion.service.InvalidSourcesException;
import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

/**
 * Reads the companies to read from a YAML file outside version control (docs/adr/0017): the list
 * shows where a person wants to work. A missing file means no sources, not an error.
 */
@Component
public class FileFeedSources implements FeedSources {

    /** The name is stored in every posting and written in logs, so only plain characters are allowed. */
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_.-]{1,64}");

    private final Path file;

    public FileFeedSources(@Value("${jobsearch.fetch.sources-file:sources.yml}") Path file) {
        this.file = file;
    }

    @Override
    public List<FeedSource> all() {
        if (!Files.isRegularFile(file)) {
            return List.of();
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            Object root = new Yaml(new SafeConstructor(new LoaderOptions())).load(reader);
            return toSources(root);
        } catch (IOException | RuntimeException e) {
            if (e instanceof InvalidSourcesException invalid) {
                throw invalid;
            }
            throw new InvalidSourcesException("The sources file cannot be read: " + e.getMessage(), e);
        }
    }

    private List<FeedSource> toSources(Object root) {
        if (!(root instanceof Map<?, ?> map) || !(map.get("sources") instanceof List<?> list)) {
            throw new InvalidSourcesException("The sources file must have a list called 'sources'");
        }
        List<FeedSource> sources = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> entry) || entry.get("name") == null || entry.get("feed-url") == null) {
                throw new InvalidSourcesException("Each source needs a name and a feed-url");
            }
            String name = entry.get("name").toString();
            String url = entry.get("feed-url").toString();
            if (!NAME.matcher(name).matches()) {
                throw new InvalidSourcesException("Source name '" + name
                        + "' is not valid: use 1 to 64 letters, digits, dots, dashes or underscores");
            }
            if (!names.add(name)) {
                throw new InvalidSourcesException("Source name '" + name + "' is used twice");
            }
            checkAddress(name, url);
            sources.add(new FeedSource(name, url));
        }
        return sources;
    }

    /** Only https, with a host and no password in the address. */
    private void checkAddress(String name, String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            throw new InvalidSourcesException("Source '" + name + "': the feed-url is not a valid address");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
            throw new InvalidSourcesException("Source '" + name
                    + "': the feed-url must be an https address with a host and no user or password");
        }
    }
}
