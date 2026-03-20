package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.CompanyResultRow;
import com.example.corpcontactharvester.model.CompanySeed;
import com.example.corpcontactharvester.model.JobStatus;
import com.example.corpcontactharvester.model.RoleContact;
import com.example.corpcontactharvester.model.RoleStatus;
import com.example.corpcontactharvester.model.RoleType;
import com.example.corpcontactharvester.model.SearchResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class HarvestPipelineService {

    private static final Logger log = LoggerFactory.getLogger(HarvestPipelineService.class);

    private final OfficialSiteResolverService siteResolverService;
    private final BetterHtmlContactDiscoveryService htmlContactDiscoveryService;
    private final SearchQueryService searchQueryService;
    private final BetterWebSearchService webSearchService;

    public HarvestPipelineService(
            OfficialSiteResolverService siteResolverService,
            BetterHtmlContactDiscoveryService htmlContactDiscoveryService,
            SearchQueryService searchQueryService,
            BetterWebSearchService webSearchService
    ) {
        this.siteResolverService = siteResolverService;
        this.htmlContactDiscoveryService = htmlContactDiscoveryService;
        this.searchQueryService = searchQueryService;
        this.webSearchService = webSearchService;
    }

    public CompanyResultRow processCompany(CompanySeed seed) {
        CompanyResultRow row = new CompanyResultRow(seed.companyName());
        row.setProcessingStatus(JobStatus.RUNNING);
        siteResolverService.resolveWebsite(seed).ifPresent(row::setWebsite);
        log.debug("Resolved website for {} -> {}", seed.companyName(), row.getWebsite());

        for (RoleType roleType : RoleType.values()) {
            RoleContact existing = row.getContactsByRole().get(roleType);
            if (existing.getStatus() == RoleStatus.FOUND || existing.getStatus() == RoleStatus.FOUND_NO_MOBILE) {
                continue;
            }

            String website = row.getWebsite();
            Optional<RoleContact> discovered = discoverRole(seed.companyName(), website, roleType);
            if (discovered.isPresent()) {
                row.getContactsByRole().put(roleType, discovered.get());
                log.debug("Role {} for {} -> status={}, name={}, phone={}, source={}",
                        roleType.getCode(), seed.companyName(), discovered.get().getStatus(),
                        discovered.get().getFullName(), discovered.get().getMobilePhone(), discovered.get().getSourceUrl());
            } else {
                log.debug("Role {} for {} not found", roleType.getCode(), seed.companyName());
            }
        }

        row.setCheckedAt(Instant.now());
        row.setProcessingStatus(hasGaps(row) ? JobStatus.COMPLETED_WITH_GAPS : JobStatus.COMPLETED);
        return row;
    }

    private void seedInitialCeo(CompanyResultRow row, CompanySeed seed) {
        if (seed.ceoName() == null || seed.ceoName().isBlank()) {
            return;
        }
        RoleContact ceo = row.getContactsByRole().get(RoleType.CEO);
        ceo.setFullName(seed.ceoName());
        ceo.setTitle(seed.ceoTitle() == null ? "Генеральный директор" : seed.ceoTitle());
        ceo.setStatus(RoleStatus.FOUND_NO_MOBILE);
        ceo.setSourceUrl("input:" + seed.companyName());
    }

    private boolean hasGaps(CompanyResultRow row) {
        List<RoleStatus> statuses = row.getContactsByRole().values().stream().map(RoleContact::getStatus).toList();
        return statuses.stream().anyMatch(status -> status == RoleStatus.NOT_FOUND || status == RoleStatus.AMBIGUOUS);
    }

    private Optional<RoleContact> discoverRole(String companyName, String website, RoleType roleType) {
        List<SearchResult> searchResults = new ArrayList<>();
        for (String query : searchQueryService.buildQueries(companyName, roleType, website)) {
            log.debug("Searching for company={}, role={}, query={}", companyName, roleType.getCode(), query);
            searchResults.addAll(webSearchService.search(query, 3));
            if (searchResults.size() >= 6) {
                break;
            }
        }
        log.debug("Collected {} search results for company={}, role={}", searchResults.size(), companyName, roleType.getCode());

        Optional<RoleContact> fromSearch = htmlContactDiscoveryService.discoverFromSearchResults(roleType, searchResults);
        if (fromSearch.isPresent() && fromSearch.get().getStatus() == RoleStatus.FOUND) {
            return fromSearch;
        }

        Optional<RoleContact> fromSitePages = htmlContactDiscoveryService.discover(website, roleType);
        if (fromSitePages.isPresent() && fromSitePages.get().getStatus() == RoleStatus.FOUND) {
            return fromSitePages;
        }

        return fromSearch.isPresent() ? fromSearch : fromSitePages;
    }
}
