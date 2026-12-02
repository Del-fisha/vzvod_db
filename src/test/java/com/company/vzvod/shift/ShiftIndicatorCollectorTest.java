package com.company.vzvod.shift;

import com.company.vzvod.entity.AdministrativeViolation;
import com.company.vzvod.entity.ArticleOfAdministrative;
import com.company.vzvod.entity.CriminalViolation;
import com.company.vzvod.entity.Impact;
import com.company.vzvod.entity.Shift;
import com.company.vzvod.entity.TypeOfCriminal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@DisplayName("Снимок показателей наряда")
class ShiftIndicatorCollectorTest {

    @Test
    @DisplayName("складывает счётчики наряда, статьи и типы преступлений, нули не пишет")
    void collect_keepsPositiveMetricsOnly() {
        Shift shift = new Shift();
        shift.setIbdr(2);
        shift.setMigrant(0);
        shift.setCountOfStatements(1);
        shift.setCountOfClaims(null);

        AdministrativeViolation admin = new AdministrativeViolation();
        admin.setArticle(ArticleOfAdministrative._18_8);
        admin.setImpact(Impact.WEAPON);

        CriminalViolation criminal = new CriminalViolation();
        criminal.setType(TypeOfCriminal.HOT_PURSUIT);
        criminal.setImpact(Impact.WITHOUT_IMPACT);

        Map<String, Integer> metrics = ShiftIndicatorCollector.collect(shift, List.of(admin), List.of(criminal));

        assertEquals(2, metrics.get(ShiftIndicatorKeys.IBDR));
        assertEquals(1, metrics.get(ShiftIndicatorKeys.STATEMENTS));
        assertEquals(1, metrics.get(ShiftIndicatorKeys.admin(ArticleOfAdministrative._18_8)));
        assertEquals(1, metrics.get(ShiftIndicatorKeys.criminal(TypeOfCriminal.HOT_PURSUIT)));
        assertEquals(1, metrics.get(ShiftIndicatorKeys.impact(Impact.WEAPON)));
        assertFalse(metrics.containsKey(ShiftIndicatorKeys.MIGRANT));
        assertFalse(metrics.containsKey(ShiftIndicatorKeys.CLAIMS));
        assertFalse(metrics.containsKey(ShiftIndicatorKeys.impact(Impact.WITHOUT_IMPACT)));
    }
}
