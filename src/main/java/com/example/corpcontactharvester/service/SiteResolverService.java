package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.CompanySeed;
import com.example.corpcontactharvester.model.SearchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Locale;
import java.util.Optional;

@Service
public class SiteResolverService {

    private static final Logger log = LoggerFactory.getLogger(SiteResolverService.class);

    private final WebSearchService webSearchService;

    public SiteResolverService(WebSearchService webSearchService) {
        this.webSearchService = webSearchService;
    }

    public Optional<String> resolveWebsite(CompanySeed seed) {
        if (seed.website() != null && !seed.website().isBlank()) {
            String normalized = normalizeWebsite(seed.website());
            log.debug("Website provided in input for {} -> {}", seed.companyName(), normalized);
            return Optional.of(normalized);
        }

        Optional<String> discovered = discoverWebsite(seed.companyName());
        if (discovered.isPresent()) {
            log.debug("Website discovered from search for {} -> {}", seed.companyName(), discovered.get());
            return discovered;
        }

        String slug = seed.companyName()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{IsAlphabetic}\\p{IsDigit}\\s]", " ")
                .replaceAll("\\b(ооо|пао|ао|оао|зао)\\b", " ")
                .trim()
                .replaceAll("\\s+", "");
        if (slug.isBlank()) {
            log.debug("Could not build fallback website for {}", seed.companyName());
            return Optional.empty();
        }
        String fallback = "https://" + slug + ".ru";
        log.debug("Fallback website for {} -> {}", seed.companyName(), fallback);
        return Optional.of(fallback);
    }

    private String normalizeWebsite(String website) {
        if (website.startsWith("http://") || website.startsWith("https://")) {
            return website;
        }
        return "https://" + website;
    }

    private Optional<String> discoverWebsite(String companyName) {
        return webSearchService.search(companyName + " официальный сайт", 5).stream()
                .map(SearchResult::url)
                .map(this::baseUrl)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .filter(this::isLikelyCompanySite)
                .findFirst();
    }

    private Optional<String> baseUrl(String rawUrl) {
        try {
            URI uri = URI.create(rawUrl);
            if (uri.getScheme() == null || uri.getHost() == null) {
                return Optional.empty();
            }
            return Optional.of(uri.getScheme() + "://" + uri.getHost());
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private boolean isLikelyCompanySite(String url) {
        String value = url.toLowerCase(Locale.ROOT);
        return !(value.contains("wikipedia")
                || value.contains("hh.ru")
                || value.contains("linkedin.com")
                || value.contains("list-org")
                || value.contains("rusprofile")
                || value.contains("spark-interfax")
                || value.contains("sbis.ru")
                || value.contains("checko.ru")
                || value.contains("yandex"));
    }
}
