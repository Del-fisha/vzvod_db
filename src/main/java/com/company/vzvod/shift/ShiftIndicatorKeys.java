package com.company.vzvod.shift;

import com.company.vzvod.entity.ArticleOfAdministrative;
import com.company.vzvod.entity.Impact;
import com.company.vzvod.entity.TypeOfCriminal;

/**
 * Ключи показателей. Набор не зашит колонками: новая статья или тип преступления
 * получают свой ключ в момент записи, без миграции схемы.
 */
public final class ShiftIndicatorKeys {

    public static final String IBDR = "ibdr";
    public static final String MIGRANT = "migrant";
    public static final String STATEMENTS = "statements";
    public static final String CLAIMS = "claims";
    public static final String ADMIN_PREFIX = "admin:";
    public static final String CRIMINAL_PREFIX = "criminal:";
    public static final String IMPACT_PREFIX = "impact:";

    private ShiftIndicatorKeys() {
    }

    public static String admin(ArticleOfAdministrative article) {
        return article == null ? null : ADMIN_PREFIX + article.getId();
    }

    public static String criminal(TypeOfCriminal type) {
        return type == null ? null : CRIMINAL_PREFIX + type.getId();
    }

    public static String impact(Impact impact) {
        return impact == null ? null : IMPACT_PREFIX + impact.getId();
    }
}
