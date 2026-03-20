package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.RoleContact;
import com.example.corpcontactharvester.model.RoleStatus;
import com.example.corpcontactharvester.model.RoleType;
import com.example.corpcontactharvester.model.SearchResult;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class HtmlContactDiscoveryService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?7|8)[\\s\\-\\(]*\\d[\\d\\s\\-\\(\\)]{8,}");
    private static final Pattern NAME_PATTERN = Pattern.compile("[А-ЯЁ][а-яё]+\\s+[А-ЯЁ][а-яё]+(?:\\s+[А-ЯЁ][а-яё]+)?");

    private final PhoneNormalizerService phoneNormalizerService;

    public HtmlContactDiscoveryService(PhoneNormalizerService phoneNormalizerService) {
        this.phoneNormalizerService = phoneNormalizerService;
    }

    public Optional<RoleContact> discover(String website, RoleType roleType) {
        if (website == null || website.isBlank()) {
            return Optional.empty();
        }
        for (String pageUrl : buildCandidatePages(website)) {
            try {
                Document document = Jsoup.connect(pageUrl)
                        .userAgent("Mozilla/5.0")
                        .timeout(7000)
                        .get();
                Optional<RoleContact> contact = parseDocument(document, pageUrl, roleType);
                if (contact.isPresent()) {
                    return contact;
                }
            } catch (IOException ignored) {
                // Переходим к следующему URL.
            }
        }
        return Optional.empty();
    }

    public Optional<RoleContact> discoverFromSearchResults(RoleType roleType, Iterable<SearchResult> results) {
        RoleContact best = null;
        for (SearchResult result : results) {
            Optional<RoleContact> fromSnippet = parseText(result.title() + " " + result.snippet(), result.url(), roleType);
            if (fromSnippet.isPresent()) {
                RoleContact candidate = fromSnippet.get();
                if (candidate.getStatus() == RoleStatus.FOUND) {
                    return Optional.of(candidate);
                }
                if (best == null) {
                    best = candidate;
                }
            }

            Optional<RoleContact> parsed = discoverFromUrl(result.url(), roleType);
            if (parsed.isEmpty()) {
                continue;
            }
            RoleContact candidate = parsed.get();
            if (candidate.getStatus() == RoleStatus.FOUND) {
                return Optional.of(candidate);
            }
            if (best == null) {
                best = candidate;
            }
        }
        return Optional.ofNullable(best);
    }

    public Optional<RoleContact> discoverFromUrl(String pageUrl, RoleType roleType) {
        try {
            Document document = Jsoup.connect(pageUrl)
                    .userAgent("Mozilla/5.0")
                    .timeout(7000)
                    .get();
            return parseDocument(document, pageUrl, roleType);
        } catch (IOException ignored) {
            return Optional.empty();
        }
    }

    private Optional<RoleContact> parseDocument(Document document, String sourceUrl, RoleType roleType) {
        return parseText(document.text(), sourceUrl, roleType);
    }

    private Optional<RoleContact> parseText(String text, String sourceUrl, RoleType roleType) {
        for (String synonym : roleType.getSynonyms()) {
            int position = text.toLowerCase().indexOf(synonym.toLowerCase());
            if (position < 0) {
                continue;
            }

            int start = Math.max(0, position - 180);
            int end = Math.min(text.length(), position + 220);
            String snippet = text.substring(start, end);

            Matcher nameMatcher = NAME_PATTERN.matcher(snippet);
            Matcher phoneMatcher = PHONE_PATTERN.matcher(snippet);
            RoleContact contact = new RoleContact(roleType);

            if (nameMatcher.find()) {
                contact.setFullName(nameMatcher.group().trim());
            }
            contact.setTitle(synonym);
            if (phoneMatcher.find()) {
                phoneNormalizerService.normalizeToRussianMobile(phoneMatcher.group())
                        .ifPresent(contact::setMobilePhone);
            }
            contact.setSourceUrl(sourceUrl);

            if (contact.getFullName() != null && contact.getMobilePhone() != null) {
                contact.setStatus(RoleStatus.FOUND);
                return Optional.of(contact);
            }
            if (contact.getFullName() != null) {
                contact.setStatus(RoleStatus.FOUND_NO_MOBILE);
                return Optional.of(contact);
            }
        }
        return Optional.empty();
    }

    private Set<String> buildCandidatePages(String website) {
        String normalized = website.endsWith("/") ? website.substring(0, website.length() - 1) : website;
        Set<String> pages = new LinkedHashSet<>();
        pages.add(normalized);
        pages.add(normalized + "/about");
        pages.add(normalized + "/about-us");
        pages.add(normalized + "/company");
        pages.add(normalized + "/team");
        pages.add(normalized + "/management");
        pages.add(normalized + "/leadership");
        pages.add(normalized + "/contacts");
        pages.add(normalized + "/ru/about");
        pages.add(normalized + "/ru/team");
        pages.add(normalized + "/ru/management");
        return pages;
    }
}
