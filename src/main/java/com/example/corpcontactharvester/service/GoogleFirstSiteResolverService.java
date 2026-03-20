package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.CompanySeed;
import com.example.corpcontactharvester.model.SearchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

@Service
public class GoogleFirstSiteResolverService {

    private static final Logger log = LoggerFactory.getLogger(GoogleFirstSiteResolverService.class);

    private final BetterWebSearchService webSearchService;
    private final UrlNormalizerService urlNormalizerService;

    public GoogleFirstSiteResolverService(BetterWebSearchService webSearchService, UrlNormalizerService urlNormalizerService) {
        this.webSearchService = webSearchService;
        this.urlNormalizerService = urlNormalizerService;
    }

    public Optional<String> resolveWebsite(CompanySeed seed) {
        if (seed.website() != null && !seed.website().isBlank()) {
            String normalized = urlNormalizerService.baseUrl(seed.website()).orElse(seed.website());
            log.debug("Website provided in input for {} -> {}", seed.companyName(), normalized);
            return Optional.of(normalized);
        }

        Optional<String> discovered = webSearchService.search(seed.companyName() + " официальный сайт", 5).stream()
                .map(SearchResult::url)
                .map(urlNormalizerService::baseUrl)
                .flatMap(Optional::stream)
                .filter(this::isLikelyCompanySite)
                .findFirst();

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
        if (!slug.matches("[a-z0-9-]+")) {
            log.debug("Skip fallback website for {} because slug is not ASCII: {}", seed.companyName(), slug);
            return Optional.empty();
        }

        String fallback = "https://" + slug + ".ru";
        Optional<String> normalizedFallback = urlNormalizerService.baseUrl(fallback);
        log.debug("Fallback website for {} -> {}", seed.companyName(), normalizedFallback.orElse(fallback));
        return normalizedFallback;
    }

    private boolean isLikelyCompanySite(String url) {
        String value = url.toLowerCase(Locale.ROOT);
        return !(value.contains("ya.ru")
                || value.contains("yandex.")
                || value.contains("duckduckgo.com")
                || value.contains("google.")
                || value.contains("bing.com")
                || value.contains("wikipedia")
                || value.contains("linkedin.com")
                || value.contains("hh.ru")
                || value.contains("list-org")
                || value.contains("rusprofile")
                || value.contains("spark-interfax")
                || value.contains("sbis.ru")
                || value.contains("checko.ru")
                || value.contains("/search"));
    }
}
