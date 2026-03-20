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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class WebSearchService {

    private static final Logger log = LoggerFactory.getLogger(WebSearchService.class);

    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    public List<SearchResult> search(String query, int maxResults) {
        LinkedHashSet<SearchResult> combined = new LinkedHashSet<>();
        combined.addAll(searchYandex(query, maxResults));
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

    private List<SearchResult> searchYandex(String query, int maxResults) {
        String url = "https://yandex.ru/search/?text=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
        try {
            Document document = request(url);
            List<SearchResult> results = new ArrayList<>();
            for (Element link : document.select("a[href]")) {
                String href = link.absUrl("href");
                if (!isCandidateUrl(href)) {
                    continue;
                }
                String title = link.text().trim();
                String snippet = link.parent() == null ? "" : link.parent().text().trim();
                results.add(new SearchResult(href, title, snippet));
                if (results.size() >= maxResults) {
                    break;
                }
            }
            return deduplicate(results, maxResults);
        } catch (IOException exception) {
            log.debug("Yandex search failed for query [{}]: {}", query, exception.getMessage());
            return List.of();
        }
    }

    private List<SearchResult> searchDuckDuckGo(String query, int maxResults) {
        String url = "https://html.duckduckgo.com/html/?q=" + URLEncoder.encode(query, StandardCharsets.UTF_8);
        try {
            Document document = request(url);
            List<SearchResult> results = new ArrayList<>();
            for (Element resultLink : document.select("a.result__a")) {
                String href = resultLink.absUrl("href");
                if (!isCandidateUrl(href)) {
                    continue;
                }
                Element snippetNode = resultLink.parent() == null ? null : resultLink.parent().parent().selectFirst(".result__snippet");
                String snippet = snippetNode == null ? "" : snippetNode.text().trim();
                results.add(new SearchResult(href, resultLink.text().trim(), snippet));
                if (results.size() >= maxResults) {
                    break;
                }
            }
            return deduplicate(results, maxResults);
        } catch (IOException exception) {
            log.debug("DuckDuckGo search failed for query [{}]: {}", query, exception.getMessage());
            return List.of();
        }
    }

    private Document request(String url) throws IOException {
        Connection connection = Jsoup.connect(url)
                .userAgent(USER_AGENT)
                .timeout((int) TIMEOUT.toMillis())
                .header("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.8")
                .followRedirects(true)
                .ignoreHttpErrors(true);
        return connection.get();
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

    private boolean isCandidateUrl(String href) {
        if (href == null || href.isBlank()) {
            return false;
        }
        String value = href.toLowerCase(Locale.ROOT);
        if (!value.startsWith("http")) {
            return false;
        }
        return !(value.contains("yandex.")
                || value.contains("duckduckgo.com")
                || value.contains("javascript:")
                || value.contains("/search/")
                || value.contains("maps.")
                || value.contains("translate.")
                || value.contains("webcache"));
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
