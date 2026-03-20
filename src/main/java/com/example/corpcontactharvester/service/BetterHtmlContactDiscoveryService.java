package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.RoleContact;
import com.example.corpcontactharvester.model.RoleStatus;
import com.example.corpcontactharvester.model.RoleType;
import com.example.corpcontactharvester.model.SearchResult;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class BetterHtmlContactDiscoveryService {

    private static final Logger log = LoggerFactory.getLogger(BetterHtmlContactDiscoveryService.class);

    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?7|8)[\\s\\-\\(]*\\d[\\d\\s\\-\\(\\)]{8,}");
    private static final Pattern NAME_PATTERN = Pattern.compile(
            "\\b[\\p{Lu}][\\p{Ll}]+(?:-[\\p{Lu}][\\p{Ll}]+)?\\s+" +
                    "[\\p{Lu}][\\p{Ll}]+(?:-[\\p{Lu}][\\p{Ll}]+)?" +
                    "(?:\\s+[\\p{Lu}][\\p{Ll}]+(?:-[\\p{Lu}][\\p{Ll}]+)?)?\\b",
            Pattern.UNICODE_CHARACTER_CLASS
    );

    private final PhoneNormalizerService phoneNormalizerService;
    private final UrlNormalizerService urlNormalizerService;
    private final RoleProfileService roleProfileService;
    private final WebDocumentFetcherService webDocumentFetcherService;

    public BetterHtmlContactDiscoveryService(
            PhoneNormalizerService phoneNormalizerService,
            UrlNormalizerService urlNormalizerService,
            RoleProfileService roleProfileService,
            WebDocumentFetcherService webDocumentFetcherService
    ) {
        this.phoneNormalizerService = phoneNormalizerService;
        this.urlNormalizerService = urlNormalizerService;
        this.roleProfileService = roleProfileService;
        this.webDocumentFetcherService = webDocumentFetcherService;
    }

    public Optional<RoleContact> discover(String website, RoleType roleType) {
        if (website == null || website.isBlank()) {
            log.debug("Skip site discovery for role {} because website is empty", roleType.getCode());
            return Optional.empty();
        }
        for (String pageUrl : buildCandidatePages(website)) {
            Optional<RoleContact> parsed = discoverFromUrl(pageUrl, roleType);
            if (parsed.isPresent()) {
                log.debug("Role {} found on website page {}", roleType.getCode(), pageUrl);
                return parsed;
            }
        }
        log.debug("Role {} not found on candidate website pages for {}", roleType.getCode(), website);
        return Optional.empty();
    }

    public Optional<RoleContact> discoverFromSearchResults(RoleType roleType, Iterable<SearchResult> results) {
        RoleContact best = null;
        for (SearchResult result : results) {
            log.debug("Inspecting search result for role {}: {}", roleType.getCode(), result.url());
            Optional<RoleContact> fromSnippet = parseText(result.title() + " " + result.snippet(), result.url(), roleType);
            if (fromSnippet.isPresent()) {
                RoleContact candidate = fromSnippet.get();
                log.debug("Snippet match for role {} on {} -> status={}, name={}, phone={}",
                        roleType.getCode(), result.url(), candidate.getStatus(), candidate.getFullName(), candidate.getMobilePhone());
                if (candidate.getStatus() == RoleStatus.FOUND) {
                    return Optional.of(candidate);
                }
                if (best == null) {
                    best = candidate;
                }
            }

            Optional<RoleContact> fromPage = discoverFromUrl(result.url(), roleType);
            if (fromPage.isPresent()) {
                RoleContact candidate = fromPage.get();
                log.debug("Page match for role {} on {} -> status={}, name={}, phone={}",
                        roleType.getCode(), result.url(), candidate.getStatus(), candidate.getFullName(), candidate.getMobilePhone());
                if (candidate.getStatus() == RoleStatus.FOUND) {
                    return Optional.of(candidate);
                }
                if (best == null) {
                    best = candidate;
                }
            }
        }
        return Optional.ofNullable(best);
    }

    public Optional<RoleContact> discoverFromUrl(String pageUrl, RoleType roleType) {
        try {
            String normalizedUrl = urlNormalizerService.normalize(pageUrl).orElse(pageUrl);
            Document document = webDocumentFetcherService.fetch(normalizedUrl);
            Optional<RoleContact> fromStructured = parseStructuredDocument(document, normalizedUrl, roleType);
            if (fromStructured.isPresent()) {
                return fromStructured;
            }
            return parseText(document.text(), normalizedUrl, roleType);
        } catch (IOException exception) {
            log.debug("Failed to fetch {} for role {}: {}", pageUrl, roleType.getCode(), exception.toString());
            return Optional.empty();
        }
    }

    private Optional<RoleContact> parseText(String text, String sourceUrl, RoleType roleType) {
        String normalizedText = text.toLowerCase(Locale.ROOT);
        for (String synonym : roleProfileService.synonyms(roleType)) {
            int position = normalizedText.indexOf(synonym.toLowerCase(Locale.ROOT));
            if (position < 0) {
                continue;
            }

            int start = Math.max(0, position - 220);
            int end = Math.min(text.length(), position + 260);
            String snippet = text.substring(start, end);

            RoleContact contact = new RoleContact(roleType);
            extractBestName(NAME_PATTERN.matcher(snippet)).ifPresent(contact::setFullName);
            contact.setTitle(synonym);

            Matcher phoneMatcher = PHONE_PATTERN.matcher(snippet);
            while (phoneMatcher.find()) {
                Optional<String> normalizedPhone = phoneNormalizerService.normalizeToRussianMobile(phoneMatcher.group());
                if (normalizedPhone.isPresent()) {
                    contact.setMobilePhone(normalizedPhone.get());
                    break;
                }
            }

            contact.setSourceUrl(sourceUrl);
            if (contact.getFullName() != null && contact.getMobilePhone() != null) {
                contact.setStatus(RoleStatus.FOUND);
                return Optional.of(contact);
            }
            if (contact.getFullName() != null) {
                contact.setStatus(RoleStatus.FOUND_NO_MOBILE);
                log.debug("Role {} found name but no mobile on {}", roleType.getCode(), sourceUrl);
                return Optional.of(contact);
            }
        }
        return Optional.empty();
    }

    private Optional<RoleContact> parseStructuredDocument(Document document, String sourceUrl, RoleType roleType) {
        Optional<RoleContact> fromBiography = parseBiographyDocument(document, sourceUrl, roleType);
        if (fromBiography.isPresent()) {
            return fromBiography;
        }

        for (Element row : document.select("table tr")) {
            var cells = row.select("th, td");
            if (cells.size() < 2) {
                continue;
            }

            String roleCell = null;
            String nameCell = null;
            for (Element cell : cells) {
                String text = cell.text().trim();
                if (text.isBlank()) {
                    continue;
                }
                if (containsRole(text, roleType)) {
                    roleCell = text;
                    continue;
                }
                if (nameCell == null) {
                    Optional<String> extractedName = extractBestName(NAME_PATTERN.matcher(text));
                    if (extractedName.isPresent()) {
                        nameCell = extractedName.get();
                    }
                }
            }

            if (roleCell != null && nameCell != null) {
                RoleContact contact = new RoleContact(roleType);
                contact.setFullName(nameCell);
                contact.setTitle(roleCell);
                contact.setSourceUrl(sourceUrl);
                contact.setStatus(RoleStatus.FOUND_NO_MOBILE);
                log.debug("Structured match for role {} on {} -> name={}, title={}",
                        roleType.getCode(), sourceUrl, nameCell, roleCell);
                return Optional.of(contact);
            }
        }

        for (Element heading : document.select("dt, th, h1, h2, h3, h4, b, strong")) {
            String headingText = heading.text().trim();
            if (!containsRole(headingText, roleType)) {
                continue;
            }
            Element sibling = heading.nextElementSibling();
            if (sibling == null) {
                continue;
            }
            Optional<String> extractedName = extractBestName(NAME_PATTERN.matcher(sibling.text()));
            if (extractedName.isPresent()) {
                RoleContact contact = new RoleContact(roleType);
                contact.setFullName(extractedName.get());
                contact.setTitle(headingText);
                contact.setSourceUrl(sourceUrl);
                contact.setStatus(RoleStatus.FOUND_NO_MOBILE);
                log.debug("Heading match for role {} on {} -> name={}, title={}",
                        roleType.getCode(), sourceUrl, extractedName.get(), headingText);
                return Optional.of(contact);
            }
        }

        return Optional.empty();
    }

    private Optional<RoleContact> parseBiographyDocument(Document document, String sourceUrl, RoleType roleType) {
        Element h1 = document.selectFirst("h1");
        if (h1 == null) {
            return Optional.empty();
        }

        String headingName = h1.text().trim();
        if (!looksLikePersonName(headingName)) {
            return Optional.empty();
        }

        for (Element element : document.select("h2, h3, h4, p, div, span")) {
            String text = element.text().trim();
            if (text.isBlank() || text.length() > 220) {
                continue;
            }
            if (!containsRole(text, roleType)) {
                continue;
            }

            RoleContact contact = new RoleContact(roleType);
            contact.setFullName(headingName);
            contact.setTitle(text);
            contact.setSourceUrl(sourceUrl);

            Matcher phoneMatcher = PHONE_PATTERN.matcher(document.text());
            while (phoneMatcher.find()) {
                Optional<String> normalizedPhone = phoneNormalizerService.normalizeToRussianMobile(phoneMatcher.group());
                if (normalizedPhone.isPresent()) {
                    contact.setMobilePhone(normalizedPhone.get());
                    contact.setStatus(RoleStatus.FOUND);
                    return Optional.of(contact);
                }
            }

            contact.setStatus(RoleStatus.FOUND_NO_MOBILE);
            log.debug("Biography match for role {} on {} -> name={}, title={}",
                    roleType.getCode(), sourceUrl, headingName, text);
            return Optional.of(contact);
        }

        return Optional.empty();
    }

    private Optional<String> extractBestName(Matcher matcher) {
        while (matcher.find()) {
            String candidate = matcher.group().trim();
            if (looksLikePersonName(candidate)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    private boolean looksLikePersonName(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        return !normalized.contains("director")
                && !normalized.contains("ceo")
                && !normalized.contains("заместитель")
                && !normalized.contains("начальник")
                && !normalized.contains("департамент")
                && !normalized.contains("department")
                && !normalized.contains("управление")
                && !normalized.contains("committee")
                && !normalized.contains("administration")
                && !normalized.contains("председатель")
                && !normalized.contains("chairman")
                && !normalized.contains("правления")
                && !normalized.contains("директор")
                && !normalized.contains("вице-президент")
                && !normalized.contains("вице президент")
                && !normalized.contains("генеральный")
                && !normalized.contains("директор")
                && !normalized.contains("правления")
                && !normalized.contains("руководитель")
                && !normalized.contains("компания")
                && !normalized.contains("контакты")
                && Character.isUpperCase(value.codePointAt(0))
                && value.split("\\s+").length >= 2;
    }

    private boolean containsRole(String text, RoleType roleType) {
        String normalized = text.toLowerCase(Locale.ROOT);
        if (normalized.contains(roleProfileService.displayName(roleType).toLowerCase(Locale.ROOT))) {
            return true;
        }
        for (String synonym : roleProfileService.synonyms(roleType)) {
            if (normalized.contains(synonym.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private Set<String> buildCandidatePages(String website) {
        String normalized = website.endsWith("/") ? website.substring(0, website.length() - 1) : website;
        Set<String> pages = new LinkedHashSet<>();
        pages.add(normalized);
        pages.add(normalized + "/about");
        pages.add(normalized + "/about/management");
        pages.add(normalized + "/about/management/board");
        pages.add(normalized + "/about/management/board/");
        pages.add(normalized + "/about/management/directors");
        pages.add(normalized + "/about/management/directors/");
        pages.add(normalized + "/about-us");
        pages.add(normalized + "/company");
        pages.add(normalized + "/team");
        pages.add(normalized + "/management");
        pages.add(normalized + "/leadership");
        pages.add(normalized + "/contacts");
        pages.add(normalized + "/ru/about");
        pages.add(normalized + "/ru/about/management");
        pages.add(normalized + "/ru/about/management/board");
        pages.add(normalized + "/ru/about/management/board/");
        pages.add(normalized + "/ru/about/management/directors");
        pages.add(normalized + "/ru/about/management/directors/");
        pages.add(normalized + "/ru/team");
        pages.add(normalized + "/ru/management");
        return pages;
    }
}
