package com.company.vzvod.shift;

import com.company.vzvod.entity.AdministrativeViolation;
import com.company.vzvod.entity.CriminalViolation;
import com.company.vzvod.entity.Impact;
import com.company.vzvod.entity.Shift;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Снимок показателей одного наряда. Нулевые значения не попадают в карту.
 */
public final class ShiftIndicatorCollector {

    private ShiftIndicatorCollector() {
    }

    public static Map<String, Integer> collect(
            Shift shift,
            Collection<AdministrativeViolation> administrative,
            Collection<CriminalViolation> criminal
    ) {
        Map<String, Integer> totals = new LinkedHashMap<>();
        if (shift == null) {
            return totals;
        }
        add(totals, ShiftIndicatorKeys.IBDR, nullable(shift.getIbdr()));
        add(totals, ShiftIndicatorKeys.MIGRANT, nullable(shift.getMigrant()));
        add(totals, ShiftIndicatorKeys.STATEMENTS, nullable(shift.getCountOfStatements()));
        add(totals, ShiftIndicatorKeys.CLAIMS, nullable(shift.getCountOfClaims()));
        if (administrative != null) {
            for (AdministrativeViolation violation : administrative) {
                if (violation == null) {
                    continue;
                }
                add(totals, ShiftIndicatorKeys.admin(violation.getArticle()), 1);
                addImpact(totals, violation.getImpact());
            }
        }
        if (criminal != null) {
            for (CriminalViolation violation : criminal) {
                if (violation == null) {
                    continue;
                }
                add(totals, ShiftIndicatorKeys.criminal(violation.getType()), 1);
                addImpact(totals, violation.getImpact());
            }
        }
        return totals;
    }

    public static void addAll(Map<String, Integer> target, Map<String, Integer> part) {
        if (target == null || part == null) {
            return;
        }
        part.forEach((key, amount) -> add(target, key, amount == null ? 0 : amount));
    }

    private static void addImpact(Map<String, Integer> totals, Impact impact) {
        if (impact == null || impact == Impact.WITHOUT_IMPACT) {
            return;
        }
        add(totals, ShiftIndicatorKeys.impact(impact), 1);
    }

    private static void add(Map<String, Integer> totals, String key, int amount) {
        if (key == null || amount <= 0) {
            return;
        }
        totals.merge(key, amount, Integer::sum);
    }

    private static int nullable(Integer value) {
        return value == null ? 0 : value;
    }
}
