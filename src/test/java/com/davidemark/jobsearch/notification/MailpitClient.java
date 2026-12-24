package com.davidemark.jobsearch.notification;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Reads, and empties, the mailbox of the Mailpit used by the tests, through its web API. */
public final class MailpitClient {

    /** One received email. */
    public record Mail(String to, String subject, String text, String html, int inlineImages) {
    }

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();
    private final String api = MailpitConfiguration.apiUrl();

    public void deleteAll() {
        call(HttpRequest.newBuilder(URI.create(api + "/api/v1/messages")).DELETE().build());
    }

    public List<Mail> messages() {
        List<Mail> mails = new ArrayList<>();
        JsonNode list = json.readTree(call(HttpRequest.newBuilder(URI.create(api + "/api/v1/messages")).build()));
        for (JsonNode item : list.get("messages")) {
            String id = item.get("ID").asString();
            JsonNode full = json.readTree(call(HttpRequest.newBuilder(URI.create(api + "/api/v1/message/" + id)).build()));
            mails.add(new Mail(full.get("To").get(0).get("Address").asString(), full.get("Subject").asString(),
                    full.get("Text").asString(), full.get("HTML").asString(), full.get("Inline").size()));
        }
        return mails;
    }

    private String call(HttpRequest request) {
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                throw new IllegalStateException("Mailpit answered " + response.statusCode());
            }
            return response.body();
        } catch (IOException e) {
            throw new IllegalStateException("Mailpit not reachable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
