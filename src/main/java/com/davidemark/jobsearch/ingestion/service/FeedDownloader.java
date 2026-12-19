package com.davidemark.jobsearch.ingestion.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Downloads one feed (docs/adr/0017). It is careful with sites that belong to other people: a time
 * limit for the whole answer (also while the body is being read), a maximum size, and a plain
 * name in the User-Agent (project name and version, no personal data).
 *
 * <p>It does not check that the address is https: the list of sources does that when it is read.
 */
@Component
public class FeedDownloader {

    private final HttpClient client;
    private final Duration timeout;
    private final long maxBytes;
    private final String userAgent;

    public FeedDownloader(@Value("${jobsearch.fetch.timeout-seconds:30}") long timeoutSeconds,
            @Value("${jobsearch.fetch.max-bytes:5242880}") long maxBytes) {
        this.timeout = Duration.ofSeconds(timeoutSeconds);
        this.maxBytes = maxBytes;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.min(10, timeoutSeconds)))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        String version = FeedDownloader.class.getPackage().getImplementationVersion();
        this.userAgent = "project-jobsearch/" + (version == null ? "dev" : version);
    }

    /** @throws FeedDownloadException if the feed cannot be downloaded */
    public byte[] download(URI uri) {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(timeout)
                .header("User-Agent", userAgent)
                .header("Accept", "application/rss+xml, application/xml;q=0.9, text/xml;q=0.8")
                .GET()
                .build();
        // The limit keeps at most one byte more than allowed, which is enough to know it was too much.
        CompletableFuture<HttpResponse<byte[]>> future =
                client.sendAsync(request, BodyHandlers.limiting(BodyHandlers.ofByteArray(), maxBytes + 1));
        HttpResponse<byte[]> response;
        try {
            response = future.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw new FeedDownloadException("timed out after " + timeout.toSeconds() + " seconds");
        } catch (ExecutionException e) {
            throw new FeedDownloadException(describe(e.getCause()), e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            throw new FeedDownloadException("interrupted");
        }
        if (response.statusCode() != 200) {
            throw new FeedDownloadException("the site answered with status " + response.statusCode());
        }
        if (response.body().length > maxBytes) {
            throw new FeedDownloadException("the answer is larger than " + maxBytes + " bytes");
        }
        return response.body();
    }

    private static String describe(Throwable cause) {
        if (cause instanceof HttpTimeoutException) {
            return "timed out";
        }
        return cause.getClass().getSimpleName() + (cause.getMessage() == null ? "" : ": " + cause.getMessage());
    }
}
