package com.example.corpcontactharvester.model;

import java.util.List;

public enum RoleType {
    CEO("ceo", "Генеральный директор", List.of(
            "генеральный директор", "гендиректор", "ceo", "chief executive officer",
            "президент", "управляющий директор", "исполнительный директор", "managing director")),
    HR_DIRECTOR("hr_director", "HR-директор", List.of(
            "hr-директор", "директор по персоналу", "директор по управлению персоналом",
            "head of hr", "hr director", "chief human resources officer", "chro")),
    HRBP("hrbp", "HR Business Partner", List.of(
            "hr business partner", "hrbp", "business partner по персоналу",
            "партнер по персоналу", "hr бизнес-партнер")),
    CB_MANAGER("cb_manager", "Менеджер по компенсациям и льготам", List.of(
            "менеджер по компенсациям и льготам", "c&b manager",
            "compensation and benefits manager", "менеджер c&b",
            "специалист по компенсациям и льготам", "руководитель компенсаций и льгот")),
    ADMIN_DIRECTOR("admin_director", "Административный директор", List.of(
            "административный директор", "director of administration", "head of administration",
            "директор административного департамента", "директор по административным вопросам")),
    CFO("cfo", "Финансовый директор", List.of(
            "финансовый директор", "cfo", "chief financial officer",
            "finance director", "директор по финансам")),
    LEGAL_HEAD("legal_head", "Руководитель юридического отдела", List.of(
            "руководитель юридического отдела", "начальник юридического отдела",
            "директор по правовым вопросам", "legal director", "head of legal",
            "chief legal officer", "clo", "руководитель правового департамента"));

    private final String code;
    private final String displayName;
    private final List<String> synonyms;

    RoleType(String code, String displayName, List<String> synonyms) {
        this.code = code;
        this.displayName = displayName;
        this.synonyms = synonyms;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<String> getSynonyms() {
        return synonyms;
    }
}
