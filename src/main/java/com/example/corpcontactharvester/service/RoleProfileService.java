package com.example.corpcontactharvester.service;

import com.example.corpcontactharvester.model.RoleType;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RoleProfileService {

    public String displayName(RoleType roleType) {
        return switch (roleType) {
            case CEO -> "Генеральный директор";
            case HR_DIRECTOR -> "HR-директор";
            case HRBP -> "HR Business Partner";
            case CB_MANAGER -> "Менеджер по компенсациям и льготам";
            case ADMIN_DIRECTOR -> "Административный директор";
            case CFO -> "Финансовый директор";
            case LEGAL_HEAD -> "Руководитель юридического отдела";
        };
    }

    public List<String> synonyms(RoleType roleType) {
        return switch (roleType) {
            case CEO -> List.of(
                    "генеральный директор",
                    "гендиректор",
                    "ceo",
                    "chief executive officer",
                    "председатель правления",
                    "президент",
                    "исполнительный директор"
            );
            case HR_DIRECTOR -> List.of(
                    "hr-директор",
                    "директор по персоналу",
                    "директор по управлению персоналом",
                    "head of hr",
                    "hr director",
                    "chief human resources officer",
                    "начальник департамента по управлению персоналом"
            );
            case HRBP -> List.of(
                    "hr business partner",
                    "hrbp",
                    "бизнес-партнер по персоналу",
                    "партнер по персоналу",
                    "hr бизнес-партнер"
            );
            case CB_MANAGER -> List.of(
                    "менеджер по компенсациям и льготам",
                    "c&b manager",
                    "compensation and benefits manager",
                    "менеджер c&b",
                    "специалист по компенсациям и льготам",
                    "руководитель компенсаций и льгот"
            );
            case ADMIN_DIRECTOR -> List.of(
                    "административный директор",
                    "director of administration",
                    "head of administration",
                    "директор административного департамента",
                    "директор по административным вопросам",
                    "руководитель аппарата"
            );
            case CFO -> List.of(
                    "финансовый директор",
                    "cfo",
                    "chief financial officer",
                    "finance director",
                    "директор по финансам",
                    "курирует вопросы финансово-экономической деятельности",
                    "главный бухгалтер",
                    "заместитель председателя правления главный бухгалтер",
                    "заместитель председателя правления — главный бухгалтер"
            );
            case LEGAL_HEAD -> List.of(
                    "руководитель юридического отдела",
                    "начальник юридического отдела",
                    "директор по правовым вопросам",
                    "legal director",
                    "head of legal",
                    "chief legal officer",
                    "начальник департамента (legal support)",
                    "юридическое сопровождение",
                    "правовое обеспечение",
                    "начальник департамента (правовое обеспечение)"
            );
        };
    }
}
