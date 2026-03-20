package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.SearchResult;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class BetterWebSearchService {

    private static final Logger log = LoggerFactory.getLogger(BetterWebSearchService.class);
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final UrlNormalizerService urlNormalizerService;

    public BetterWebSearchService(UrlNormalizerService urlNormalizerService) {
        this.urlNormalizerService = urlNormalizerService;
    }

    public List<SearchResult> search(String query, int maxResults) {
        LinkedHashSet<SearchResult> combined = new LinkedHashSet<>();
        combined.addAll(searchGoogleBasic(query, maxResults));
        if (combined.size() < maxResults) {
            combined.addAll(searchGoogle(query, maxResults));
        }
        if (combined.size() < maxResults) {
            combined.addAll(searchBing(query, maxResults));
        }
        if (combined.size() < maxResults) {
            combined.addAll(searchYandex(query, maxResults));
        }
        if (combined.size() < maxResults) {
            combined.addAll(searchDuckDuckGo(query, maxResults));
        }
        List<SearchResult> finalResults = combined.stream().limit(maxResults).toList();
        log.debug("Search query [{}] produced {} results", query, finalResults.size());
        for (SearchResult result : finalResults) {
            log.debug("Search result: {}", result.url());
        }
        return finalResults;
    }

    private List<SearchResult> searchGoogleBasic(String query, int maxResults) {
        String url = "https://www.google.com/search?gbv=1&q=" + URLEncoder.encode(query, StandardCharsets.UTF_8)
                + "&hl=ru&num=" + Math.max(maxResults, 5);
        try {
            Document document = request(url);
            List<SearchResult> results = new ArrayList<>();
            for (Element element : document.select("a[href^=\"/url?q=\"], a[href^=\"http\"]")) {
                Optional<String> external = extractExternalUrl(element.absUrl("href"));
                if (external.isEmpty()) {
                    continue;
                }
                String title = element.text().trim();
                if (title.isBlank()) {
                    continue;
                }
                String snippet = element.parent() == null ? "" : element.parent().text().trim();
                results.add(new SearchResult(external.get(), title, snippet));
                if (results.size() >= maxResults) {
                    break;
                }
            }
            return deduplicate(results, maxResults);
        } catch (IOException exception) {
            log.debug("Google basic search failed for query [{}]: {}", query, exception.toString());
            return List.of();
        }
    }

    private List<SearchResult> searchGoogle(String query, int maxResults) {
        String url = "https://www.google.com/search?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8)
                + "&hl=ru&num=" + Math.max(maxResults, 5);
        try {
            Document document = request(url);
            List<SearchResult> results = new ArrayList<>();
            for (Element element : document.select("a[href^=\"/url?q=\"], div.yuRUbf > a")) {
                String href = element.absUrl("href");
                Optional<String> external = extractExternalUrl(href);
                if (external.isEmpty()) {
                    continue;
                }
                Element container = element.parent();
                String title = element.text().trim();
                String snippet = "";
                if (container != null) {
                    Element snippetNode = container.parent() == null ? null : container.parent().selectFirst("div.VwiC3b, div.s3v9rd, div[data-sncf='1']");
                    snippet = snippetNode == null ? "" : snippetNode.text().trim();
                }
                results.add(new SearchResult(external.get(), title, snippet));
                if (results.size() >= maxResults) {
                    break;
                }
            }
            return deduplicate(results, maxResults);
        } catch (IOException exception) {
            log.debug("Google search failed for query [{}]: {}", query, exception.toString());
            return List.of();
        }
    }

    private List<SearchResult> searchBing(String query, int maxResults) {
        String url = "https://www.bing.com/search?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8)
                + "&setlang=ru-RU&count=" + Math.max(maxResults, 5);
        try {
            Document document = request(url);
            List<SearchResult> results = new ArrayList<>();
            for (Element element : document.select("li.b_algo h2 a")) {
                Optional<String> external = extractExternalUrl(element.absUrl("href"));
                if (external.isEmpty()) {
                    continue;
                }
                Element snippetNode = element.closest("li.b_algo") == null ? null : element.closest("li.b_algo").selectFirst(".b_caption p");
                String snippet = snippetNode == null ? "" : snippetNode.text().trim();
                results.add(new SearchResult(external.get(), element.text().trim(), snippet));
                if (results.size() >= maxResults) {
                    break;
                }
            }
            return deduplicate(results, maxResults);
        } catch (IOException exception) {
            log.debug("Bing search failed for query [{}]: {}", query, exception.toString());
            return List.of();
        }
    }

    private List<SearchResult> searchYandex(String query, int maxResults) {
        String url = "https://yandex.ru/search/?text=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
        try {
            Document document = request(url);
            List<SearchResult> results = new ArrayList<>();
            for (Element element : document.select("a[href], .OrganicTitle-Link")) {
                String href = element.absUrl("href");
                Optional<String> external = extractExternalUrl(href);
                if (external.isEmpty()) {
                    continue;
                }
                String title = element.text().trim();
                String snippet = element.parent() == null ? "" : element.parent().text().trim();
                results.add(new SearchResult(external.get(), title, snippet));
                if (results.size() >= maxResults) {
                    break;
                }
            }
            return deduplicate(results, maxResults);
        } catch (IOException exception) {
            log.debug("Yandex search failed for query [{}]: {}", query, exception.toString());
            return List.of();
        }
    }

    private List<SearchResult> searchDuckDuckGo(String query, int maxResults) {
        String url = "https://html.duckduckgo.com/html/?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
        try {
            Document document = request(url);
            List<SearchResult> results = new ArrayList<>();
            for (Element element : document.select("a.result__a")) {
                Optional<String> external = extractExternalUrl(element.absUrl("href"));
                if (external.isEmpty()) {
                    continue;
                }
                Element snippetNode = element.parent() == null ? null : element.parent().parent().selectFirst(".result__snippet");
                String snippet = snippetNode == null ? "" : snippetNode.text().trim();
                results.add(new SearchResult(external.get(), element.text().trim(), snippet));
                if (results.size() >= maxResults) {
                    break;
                }
            }
            return deduplicate(results, maxResults);
        } catch (IOException exception) {
            log.debug("DuckDuckGo search failed for query [{}]: {}", query, exception.toString());
            return List.of();
        }
    }

    private Document request(String url) throws IOException {
        return Jsoup.connect(url)
                .userAgent(USER_AGENT)
                .timeout((int) TIMEOUT.toMillis())
                .header("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.8")
                .followRedirects(true)
                .ignoreHttpErrors(true)
                .get();
    }

    private Optional<String> extractExternalUrl(String rawHref) {
        if (rawHref == null || rawHref.isBlank()) {
            return Optional.empty();
        }
        try {
            URI uri = URI.create(rawHref);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            if (host.contains("duckduckgo.com")) {
                String external = queryParam(uri.getRawQuery(), "uddg");
                return normalizeExternal(external);
            }
            if (host.contains("google.")) {
                String external = queryParam(uri.getRawQuery(), "q");
                return normalizeExternal(external);
            }
            if (host.contains("yandex.") || host.equals("ya.ru")) {
                String external = queryParam(uri.getRawQuery(), "url");
                return normalizeExternal(external);
            }
            return normalizeExternal(rawHref);
        } catch (Exception exception) {
            return Optional.empty();
        }
    }

    private Optional<String> normalizeExternal(String url) {
        Optional<String> normalized = urlNormalizerService.normalize(url);
        if (normalized.isEmpty()) {
            return Optional.empty();
        }
        String value = normalized.get().toLowerCase(Locale.ROOT);
        if (value.contains("ya.ru")
                || value.contains("yandex.")
                || value.contains("duckduckgo.com")
                || value.contains("google.")
                || value.contains("bing.com")) {
            return Optional.empty();
        }
        return normalized;
    }

    private String queryParam(String rawQuery, String name) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return null;
        }
        for (String pair : rawQuery.split("&")) {
            int separator = pair.indexOf('=');
            if (separator < 0) {
                continue;
            }
            String key = pair.substring(0, separator);
            if (!key.equals(name)) {
                continue;
            }
            return URLDecoder.decode(pair.substring(separator + 1), StandardCharsets.UTF_8);
        }
        return null;
    }

    private List<SearchResult> deduplicate(List<SearchResult> results, int maxResults) {
        Set<String> seen = new LinkedHashSet<>();
        List<SearchResult> deduplicated = new ArrayList<>();
        for (SearchResult result : results) {
            String normalized = normalizeUrl(result.url());
            if (!seen.add(normalized)) {
                continue;
            }
            deduplicated.add(result);
            if (deduplicated.size() >= maxResults) {
                break;
            }
        }
        return deduplicated;
    }

    private String normalizeUrl(String url) {
        try {
            URI uri = URI.create(url);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            String path = uri.getPath() == null ? "" : uri.getPath();
            return host + path;
        } catch (IllegalArgumentException exception) {
            return url;
        }
    }
}
