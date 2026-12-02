package com.cris.land_management.service;

import com.cris.land_management.dto.LspsReportType;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/**
 * Calls the LSPS Trial APIs from the server only. The X-API-Key comes from configuration and is
 * never logged, returned to the browser, or put in a URL. Nothing returned is stored.
 */
@Component
public class LspsApiClient {

    private static final Logger log = LoggerFactory.getLogger(LspsApiClient.class);

    private final String baseUrl;
    private final String apiKey;
    private final Duration readTimeout;
    private final HttpClient http;

    public LspsApiClient(
            @Value("${app.lsps.base-url:https://trial.ircep.gov.in/LSPS/}") String baseUrl,
            @Value("${app.lsps.api-key:}") String apiKey,
            @Value("${app.lsps.connect-timeout-ms:10000}") long connectTimeoutMs,
            @Value("${app.lsps.read-timeout-ms:30000}") long readTimeoutMs) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.readTimeout = Duration.ofMillis(readTimeoutMs);
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    /** Fresh GET on every call. Returns the response body text of a successful (2xx) call. */
    public String get(LspsReportType report, Map<String, String> params) {
        String name = report.getTitle();
        if (apiKey.isEmpty()) {
            log.error("LSPS report '{}' failed: app.lsps.api-key is not configured", name);
            throw new LspsReportException(502, "Unable to retrieve the report data at present. Please try again later.");
        }

        StringBuilder url = new StringBuilder(baseUrl).append(report.getPath());
        char sep = '?';
        for (Map.Entry<String, String> e : params.entrySet()) {
            url.append(sep)
               .append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8))
               .append('=')
               .append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
            sep = '&';
        }

        HttpRequest request = HttpRequest.newBuilder(URI.create(url.toString()))
                .timeout(readTimeout)
                .header("X-API-Key", apiKey)
                .header("Accept", "application/json")
                .GET()
                .build();

        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int code = response.statusCode();
            if (code >= 200 && code < 300) {
                return response.body();
            }
            // Never log the key or the URL's query values; report, path and status are enough.
            log.error("LSPS report '{}' failed: path={} httpStatus={}", name, report.getPath(), code);
            if (code == 404) {
                return null; // treated as "no data" by the caller
            }
            throw new LspsReportException(502, "Unable to retrieve the report data at present. Please try again later.");
        } catch (HttpTimeoutException e) {
            log.error("LSPS report '{}' timed out: path={}", name, report.getPath());
            throw new LspsReportException(504, "Unable to retrieve the report data at present. Please try again later.", e);
        } catch (IOException e) {
            log.error("LSPS report '{}' I/O failure: path={} type={}", name, report.getPath(), e.getClass().getSimpleName());
            throw new LspsReportException(502, "Unable to retrieve the report data at present. Please try again later.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LspsReportException(502, "Unable to retrieve the report data at present. Please try again later.", e);
        }
    }
}
