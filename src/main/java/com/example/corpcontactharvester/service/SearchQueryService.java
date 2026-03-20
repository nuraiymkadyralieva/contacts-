package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.RoleType;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class SearchQueryService {

    private final RoleProfileService roleProfileService;

    public SearchQueryService(RoleProfileService roleProfileService) {
        this.roleProfileService = roleProfileService;
    }

    public List<String> buildQueries(String companyName, RoleType roleType, String website) {
        Set<String> queries = new LinkedHashSet<>();
        queries.add(companyName + " " + roleProfileService.displayName(roleType));
        int addedSynonyms = 0;
        for (String synonym : roleProfileService.synonyms(roleType)) {
            queries.add(companyName + " " + synonym);
            addedSynonyms++;
            if (website != null && !website.isBlank() && addedSynonyms <= 2) {
                queries.add("site:" + website.replaceFirst("^https?://", "") + " \"" + synonym + "\"");
            }
            if (queries.size() >= 5) {
                break;
            }
        }
        return new ArrayList<>(queries);
    }
}
