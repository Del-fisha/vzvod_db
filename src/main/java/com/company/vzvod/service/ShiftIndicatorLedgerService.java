package com.company.vzvod.service;

import com.company.vzvod.entity.AdministrativeViolation;
import com.company.vzvod.entity.AllTodayShifts;
import com.company.vzvod.entity.CriminalViolation;
import com.company.vzvod.entity.DayShiftIndicator;
import com.company.vzvod.entity.Dep;
import com.company.vzvod.entity.EmployeeShiftIndicator;
import com.company.vzvod.entity.ServiceInfo;
import com.company.vzvod.entity.Shift;
import com.company.vzvod.shift.ShiftIndicatorCollector;
import io.jmix.core.SaveContext;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.entity.KeyValueEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Запись показателей общей смены и личных строк закрытого наряда.
 * Общая смена обновляется на каждое сохранение наряда, в том числе пока он ещё открыт.
 * Личные строки пишутся только при проставленном времени окончания и переписываются,
 * если закрытый наряд меняют.
 */
@Service
public class ShiftIndicatorLedgerService {

    private final UnconstrainedDataManager dataManager;
    private final AllTodayShiftsSyncService dayShiftSyncService;

    public ShiftIndicatorLedgerService(
            UnconstrainedDataManager dataManager,
            AllTodayShiftsSyncService dayShiftSyncService
    ) {
        this.dataManager = dataManager;
        this.dayShiftSyncService = dayShiftSyncService;
    }

    @Transactional
    public void syncShift(UUID shiftId) {
        if (shiftId == null) {
            return;
        }
        Shift shift = loadShift(shiftId);
        if (shift == null || shift.getDate() == null || shift.getDepartmentToday() == null) {
            return;
        }
        Map<String, Integer> metrics = ShiftIndicatorCollector.collect(
                shift,
                shift.getAdministrativeViolations(),
                shift.getCriminalViolations()
        );
        replaceEmployee(shift, metrics);
        recomputeDay(shift.getDate(), shift.getDepartmentToday());
    }

    @Transactional
    public void recomputeDay(LocalDate date, Dep department) {
        if (date == null || department == null) {
            return;
        }
        List<Shift> shifts = dataManager.load(Shift.class)
                .query("select s from Shift s where s.date = :date and s.departmentToday = :dep")
                .parameter("date", date)
                .parameter("dep", department.getId())
                .fetchPlan(f -> f
                        .add("date")
                        .add("departmentToday")
                        .add("ibdr")
                        .add("migrant")
                        .add("countOfStatements")
                        .add("countOfClaims")
                        .add("administrativeViolations", av -> av.add("article").add("impact"))
                        .add("criminalViolations", cv -> cv.add("type").add("impact")))
                .list();
        Map<String, Integer> totals = new LinkedHashMap<>();
        for (Shift shift : shifts) {
            ShiftIndicatorCollector.addAll(totals, ShiftIndicatorCollector.collect(
                    shift,
                    shift.getAdministrativeViolations(),
                    shift.getCriminalViolations()
            ));
        }
        replaceDay(date, department, totals);
    }

    /**
     * Строка операционных суток только для отделения, которое по графику работает в этот день.
     * Показатели остаются пустыми, пока нет нарядов.
     */
    @Transactional
    public void ensureOperationalDay(LocalDateTime wallClock) {
        LocalDate operationalDate = ShiftOperationalDay.resolveOperationalDate(
                wallClock,
                java.time.ZoneId.of("Europe/Moscow")
        );
        dayShiftSyncService.ensureExists(operationalDate, DepartmentConverter.departmentFromDate(operationalDate));
        removeUnscheduledEmptyDays();
    }

    /**
     * Убирает пустые сутки чужого отделения. Такое отделение не работает в этот день,
     * и нарядов в строке нет.
     */
    @Transactional
    public int removeUnscheduledEmptyDays() {
        List<AllTodayShifts> days = dataManager.load(AllTodayShifts.class).all().list();
        int removed = 0;
        for (AllTodayShifts day : days) {
            if (day.getDate() == null || day.getDepartment() == null) {
                continue;
            }
            Dep scheduled = DepartmentConverter.departmentFromDate(day.getDate());
            if (scheduled != null && scheduled.equals(day.getDepartment())) {
                continue;
            }
            Long shiftCount = dataManager.loadValue("""
                            select count(s) from Shift s
                            where s.date = :date and s.departmentToday = :dep
                            """, Long.class)
                    .parameter("date", day.getDate())
                    .parameter("dep", day.getDepartment().getId())
                    .one();
            if (shiftCount != null && shiftCount > 0) {
                continue;
            }
            List<DayShiftIndicator> indicators = dataManager.load(DayShiftIndicator.class)
                    .query("select e from DayShiftIndicator e where e.dayShift.id = :id")
                    .parameter("id", day.getId())
                    .list();
            removeAll(indicators);
            dataManager.remove(day);
            removed++;
        }
        return removed;
    }

    /**
     * Пересобирает записанные показатели из нарядов. Нужен после появления таблиц и как ремонт истории.
     */
    @Transactional
    public int rebuildAll() {
        List<Shift> shifts = dataManager.load(Shift.class)
                .query("select s from Shift s where s.date is not null and s.departmentToday is not null")
                .fetchPlan(f -> f
                        .add("date")
                        .add("departmentToday")
                        .add("endTime")
                        .add("ibdr")
                        .add("migrant")
                        .add("countOfStatements")
                        .add("countOfClaims")
                        .add("units")
                        .add("administrativeViolations", av -> av.add("article").add("impact"))
                        .add("criminalViolations", cv -> cv.add("type").add("impact")))
                .list();

        Map<String, Dep> days = new LinkedHashMap<>();
        int employees = 0;
        for (Shift shift : shifts) {
            days.putIfAbsent(dayKey(shift.getDate(), shift.getDepartmentToday()), shift.getDepartmentToday());
            replaceEmployee(shift, ShiftIndicatorCollector.collect(
                    shift,
                    shift.getAdministrativeViolations(),
                    shift.getCriminalViolations()
            ));
            employees++;
        }
        for (Map.Entry<String, Dep> day : days.entrySet()) {
            LocalDate date = LocalDate.parse(day.getKey().substring(0, 10));
            recomputeDay(date, day.getValue());
        }
        ensureOperationalDay(LocalDateTime.now(java.time.ZoneId.of("Europe/Moscow")));
        return employees;
    }

    public int sumDay(Dep department, LocalDate from, LocalDate to, Collection<String> keys) {
        if (department == null || from == null || to == null || keys == null || keys.isEmpty()) {
            return 0;
        }
        Long value = dataManager.loadValue("""
                        select coalesce(sum(e.amount), 0)
                        from DayShiftIndicator e
                        join e.dayShift d
                        where d.department = :dep
                          and d.date >= :from and d.date <= :to
                          and e.metricKey in :keys
                        """, Long.class)
                .parameter("dep", department.getId())
                .parameter("from", from)
                .parameter("to", to)
                .parameter("keys", List.copyOf(keys))
                .one();
        return value == null ? 0 : value.intValue();
    }

    public long sumEmployeeKey(UUID serviceInfoId, LocalDate from, LocalDate to, String key) {
        if (key == null) {
            return 0L;
        }
        return sumEmployee(serviceInfoId, from, to, List.of(key), null);
    }

    public long sumEmployeeKeys(UUID serviceInfoId, LocalDate from, LocalDate to, Collection<String> keys) {
        return sumEmployee(serviceInfoId, from, to, keys, null);
    }

    public long sumEmployeePrefix(UUID serviceInfoId, LocalDate from, LocalDate to, String prefix) {
        return sumEmployee(serviceInfoId, from, to, null, prefix);
    }

    public long sumDepartmentKey(UUID departmentId, LocalDate from, LocalDate to, String key) {
        if (key == null) {
            return 0L;
        }
        return sumDepartmentDistinct(departmentId, from, to, List.of(key), null);
    }

    public long sumDepartmentKeys(UUID departmentId, LocalDate from, LocalDate to, Collection<String> keys) {
        return sumDepartmentDistinct(departmentId, from, to, keys, null);
    }

    public long sumDepartmentPrefix(UUID departmentId, LocalDate from, LocalDate to, String prefix) {
        return sumDepartmentDistinct(departmentId, from, to, null, prefix);
    }

    private long sumEmployee(
            UUID serviceInfoId,
            LocalDate from,
            LocalDate to,
            Collection<String> keys,
            String prefix
    ) {
        if (serviceInfoId == null || from == null || to == null) {
            return 0L;
        }
        boolean byKeys = keys != null && !keys.isEmpty();
        boolean byPrefix = prefix != null && !prefix.isBlank();
        if (!byKeys && !byPrefix) {
            return 0L;
        }
        String filter = byKeys ? "and e.metricKey in :keys" : "and e.metricKey like :prefix";
        var loader = dataManager.loadValue("""
                        select coalesce(sum(e.amount), 0)
                        from EmployeeShiftIndicator e
                        where e.serviceInfo.id = :sid
                          and e.shift.date >= :from and e.shift.date <= :to
                        """ + filter, Long.class)
                .parameter("sid", serviceInfoId)
                .parameter("from", from)
                .parameter("to", to);
        if (byKeys) {
            loader.parameter("keys", List.copyOf(keys));
        } else {
            loader.parameter("prefix", prefix + "%");
        }
        Long value = loader.one();
        return value == null ? 0L : value;
    }

    private long sumDepartmentDistinct(
            UUID departmentId,
            LocalDate from,
            LocalDate to,
            Collection<String> keys,
            String prefix
    ) {
        if (departmentId == null || from == null || to == null) {
            return 0L;
        }
        boolean byKeys = keys != null && !keys.isEmpty();
        boolean byPrefix = prefix != null && !prefix.isBlank();
        if (!byKeys && !byPrefix) {
            return 0L;
        }
        String filter = byKeys ? "and e.metricKey in :keys" : "and e.metricKey like :prefix";
        var loader = dataManager.loadValues("""
                        select e.shift.id as sid, e.metricKey as metricKey, e.amount as amount
                        from EmployeeShiftIndicator e
                        join e.serviceInfo si
                        where si.department.id = :dep
                          and e.shift.date >= :from and e.shift.date <= :to
                        """ + filter)
                .properties("sid", "metricKey", "amount")
                .parameter("dep", departmentId)
                .parameter("from", from)
                .parameter("to", to);
        if (byKeys) {
            loader.parameter("keys", List.copyOf(keys));
        } else {
            loader.parameter("prefix", prefix + "%");
        }
        Map<String, Long> oncePerShift = new HashMap<>();
        for (KeyValueEntity row : loader.list()) {
            Object shiftId = row.getValue("sid");
            Object metricKey = row.getValue("metricKey");
            Object rawAmount = row.getValue("amount");
            if (shiftId == null || metricKey == null) {
                continue;
            }
            long amount = rawAmount instanceof Number number ? number.longValue() : 0L;
            oncePerShift.put(shiftId + "|" + metricKey, amount);
        }
        return oncePerShift.values().stream().mapToLong(Long::longValue).sum();
    }

    private void replaceEmployee(Shift shift, Map<String, Integer> metrics) {
        List<EmployeeShiftIndicator> existing = dataManager.load(EmployeeShiftIndicator.class)
                .query("select e from EmployeeShiftIndicator e where e.shift.id = :id")
                .parameter("id", shift.getId())
                .list();
        removeAll(existing);
        if (shift.getEndTime() == null || metrics == null || metrics.isEmpty() || shift.getUnits() == null) {
            return;
        }
        SaveContext saving = new SaveContext();
        for (ServiceInfo unit : shift.getUnits()) {
            if (unit == null || unit.getId() == null) {
                continue;
            }
            for (Map.Entry<String, Integer> metric : metrics.entrySet()) {
                if (metric.getValue() == null || metric.getValue() <= 0) {
                    continue;
                }
                EmployeeShiftIndicator row = dataManager.create(EmployeeShiftIndicator.class);
                row.setShift(shift);
                row.setServiceInfo(unit);
                row.setMetricKey(metric.getKey());
                row.setAmount(metric.getValue());
                saving.saving(row);
            }
        }
        if (!saving.getEntitiesToSave().isEmpty()) {
            dataManager.save(saving);
        }
    }

    private void replaceDay(LocalDate date, Dep department, Map<String, Integer> totals) {
        AllTodayShifts day = dayShiftSyncService.ensureExists(date, department);
        if (day == null) {
            return;
        }
        List<DayShiftIndicator> existing = dataManager.load(DayShiftIndicator.class)
                .query("select e from DayShiftIndicator e where e.dayShift.id = :id")
                .parameter("id", day.getId())
                .list();
        removeAll(existing);
        if (totals == null || totals.isEmpty()) {
            return;
        }
        SaveContext saving = new SaveContext();
        for (Map.Entry<String, Integer> metric : totals.entrySet()) {
            if (metric.getValue() == null || metric.getValue() <= 0) {
                continue;
            }
            DayShiftIndicator row = dataManager.create(DayShiftIndicator.class);
            row.setDayShift(day);
            row.setMetricKey(metric.getKey());
            row.setAmount(metric.getValue());
            saving.saving(row);
        }
        if (!saving.getEntitiesToSave().isEmpty()) {
            dataManager.save(saving);
        }
    }

    private void removeAll(List<?> existing) {
        if (existing == null || existing.isEmpty()) {
            return;
        }
        SaveContext removing = new SaveContext();
        existing.forEach(removing::removing);
        dataManager.save(removing);
    }

    private Shift loadShift(UUID shiftId) {
        return dataManager.load(Shift.class)
                .id(shiftId)
                .fetchPlan(f -> f
                        .add("date")
                        .add("departmentToday")
                        .add("endTime")
                        .add("ibdr")
                        .add("migrant")
                        .add("countOfStatements")
                        .add("countOfClaims")
                        .add("units")
                        .add("administrativeViolations", av -> av.add("article").add("impact"))
                        .add("criminalViolations", cv -> cv.add("type").add("impact")))
                .optional()
                .orElse(null);
    }

    private static String dayKey(LocalDate date, Dep department) {
        return date + "|" + department.getId();
    }
}
