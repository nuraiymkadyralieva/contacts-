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
import java.util.List;
import java.util.Optional;

@Service
public class ConsoleHarvestPipelineService {

    private static final Logger log = LoggerFactory.getLogger(ConsoleHarvestPipelineService.class);

    private final ConsoleOfficialSiteResolverService siteResolverService;
    private final BetterHtmlContactDiscoveryService htmlContactDiscoveryService;
    private final SearchQueryService searchQueryService;
    private final BetterWebSearchService webSearchService;

    public ConsoleHarvestPipelineService(
            ConsoleOfficialSiteResolverService siteResolverService,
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
            Optional<RoleContact> discovered = discoverRole(seed.companyName(), row.getWebsite(), roleType);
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

    private boolean hasGaps(CompanyResultRow row) {
        List<RoleStatus> statuses = row.getContactsByRole().values().stream().map(RoleContact::getStatus).toList();
        return statuses.stream().anyMatch(status -> status == RoleStatus.NOT_FOUND || status == RoleStatus.AMBIGUOUS);
    }

    private Optional<RoleContact> discoverRole(String companyName, String website, RoleType roleType) {
        for (String query : searchQueryService.buildQueries(companyName, roleType, website)) {
            log.debug("Searching for company={}, role={}, query={}", companyName, roleType.getCode(), query);
            List<SearchResult> searchResults = webSearchService.search(query, 3);
            if (searchResults.isEmpty()) {
                continue;
            }
            log.debug("Collected {} search results for company={}, role={}, query={}",
                    searchResults.size(), companyName, roleType.getCode(), query);

            Optional<RoleContact> fromSearch = htmlContactDiscoveryService.discoverFromSearchResults(roleType, searchResults);
            if (fromSearch.isPresent()) {
                return fromSearch;
            }
        }

        return htmlContactDiscoveryService.discover(website, roleType);
    }
}
