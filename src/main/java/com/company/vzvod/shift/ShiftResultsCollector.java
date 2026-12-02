package com.company.vzvod.shift;

import com.company.vzvod.entity.AdministrativeViolation;
import com.company.vzvod.entity.ArticleOfAdministrative;
import com.company.vzvod.entity.CriminalViolation;
import com.company.vzvod.entity.Gender;
import com.company.vzvod.entity.NumberOfShift;
import com.company.vzvod.entity.ServiceInfo;
import com.company.vzvod.entity.Shift;
import com.company.vzvod.entity.User;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Суммы по наряду за смену. Один {@link NumberOfShift} — один результат,
 * даже если в базе несколько строк смены с этим номером.
 * {@link NumberOfShift#ANOTHER} в рапорт не входит.
 * Подпись берётся у сотрудника мужского пола: текст рапорта стоит в мужском роде.
 */
public final class ShiftResultsCollector {

    private ShiftResultsCollector() {
    }

    public record ShiftRouteResult(
            NumberOfShift number,
            int countAdministrativeViolations,
            int count188,
            int count193,
            int count201,
            int count2020,
            int count2021,
            int count2025,
            int countIbdr,
            int countCriminalViolations,
            int countOfStatements,
            ServiceInfo employee
    ) {
    }

    public static List<ShiftRouteResult> collect(List<Shift> shifts) {
        Map<NumberOfShift, Bucket> buckets = new EnumMap<>(NumberOfShift.class);
        if (shifts != null) {
            for (Shift shift : shifts) {
                if (shift == null) {
                    continue;
                }
                NumberOfShift number = shift.getNumber();
                if (number == null || number == NumberOfShift.ANOTHER) {
                    continue;
                }
                buckets.computeIfAbsent(number, ignored -> new Bucket()).add(shift);
            }
        }

        List<ShiftRouteResult> results = new ArrayList<>();
        for (NumberOfShift number : NumberOfShift.values()) {
            Bucket bucket = buckets.get(number);
            if (bucket != null) {
                results.add(bucket.toResult(number));
            }
        }
        return results;
    }

    private static final class Bucket {
        private int admin;
        private int a188;
        private int a193;
        private int a201;
        private int a2020;
        private int a2021;
        private int a2025;
        private int ibdr;
        private int criminal;
        private int statements;
        private final Map<UUID, ServiceInfo> employees = new LinkedHashMap<>();
        private final List<ServiceInfo> employeesWithoutId = new ArrayList<>();

        private void add(Shift shift) {
            ibdr += value(shift.getIbdr());
            statements += value(shift.getCountOfStatements());
            addAdministrative(shift.getAdministrativeViolations());
            addCriminal(shift.getCriminalViolations());
            addEmployees(shift.getUnits());
        }

        private void addAdministrative(java.util.Set<AdministrativeViolation> violations) {
            if (violations == null) {
                return;
            }
            for (AdministrativeViolation violation : violations) {
                if (violation == null) {
                    continue;
                }
                admin++;
                ArticleOfAdministrative article = violation.getArticle();
                if (article == null) {
                    continue;
                }
                switch (article) {
                    case _18_8 -> a188++;
                    case _19_3 -> a193++;
                    case _20_1 -> a201++;
                    case _20_20 -> a2020++;
                    case _20_21 -> a2021++;
                    case _20_25 -> a2025++;
                    default -> {
                    }
                }
            }
        }

        private void addCriminal(java.util.Set<CriminalViolation> violations) {
            if (violations == null) {
                return;
            }
            for (CriminalViolation violation : violations) {
                if (violation != null) {
                    criminal++;
                }
            }
        }

        private void addEmployees(java.util.Set<ServiceInfo> units) {
            if (units == null) {
                return;
            }
            for (ServiceInfo unit : units) {
                if (unit == null || unit.getUser() == null || unit.getUser().getGender() != Gender.MALE) {
                    continue;
                }
                if (unit.getId() == null) {
                    employeesWithoutId.add(unit);
                } else {
                    employees.putIfAbsent(unit.getId(), unit);
                }
            }
        }

        private ShiftRouteResult toResult(NumberOfShift number) {
            return new ShiftRouteResult(
                    number,
                    admin,
                    a188,
                    a193,
                    a201,
                    a2020,
                    a2021,
                    a2025,
                    ibdr,
                    criminal,
                    statements,
                    pickEmployee()
            );
        }

        private ServiceInfo pickEmployee() {
            List<ServiceInfo> people = new ArrayList<>(employees.values());
            people.addAll(employeesWithoutId);
            people.sort(EMPLOYEE_ORDER);
            return people.isEmpty() ? null : people.get(0);
        }
    }

    private static final Comparator<ServiceInfo> EMPLOYEE_ORDER = Comparator
            .comparing(ShiftResultsCollector::lastName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(ShiftResultsCollector::firstName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(ShiftResultsCollector::patronymic, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(ServiceInfo::getId, Comparator.nullsLast(Comparator.naturalOrder()));

    private static String lastName(ServiceInfo info) {
        User user = info.getUser();
        return user == null ? null : user.getLastName();
    }

    private static String firstName(ServiceInfo info) {
        User user = info.getUser();
        return user == null ? null : user.getFirstName();
    }

    private static String patronymic(ServiceInfo info) {
        User user = info.getUser();
        return user == null ? null : user.getPatronymic();
    }

    private static int value(Integer number) {
        return number == null ? 0 : number;
    }
}
