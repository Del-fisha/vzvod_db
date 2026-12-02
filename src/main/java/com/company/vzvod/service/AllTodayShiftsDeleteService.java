package com.company.vzvod.service;

import com.company.vzvod.entity.AdministrativeViolation;
import com.company.vzvod.entity.CriminalViolation;
import com.company.vzvod.entity.Dep;
import com.company.vzvod.entity.EmployeeShiftIndicator;
import com.company.vzvod.entity.RouteCheck;
import com.company.vzvod.entity.Shift;
import io.jmix.core.DataManager;
import io.jmix.core.SaveContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AllTodayShiftsDeleteService {

    private final DataManager dataManager;

    public AllTodayShiftsDeleteService(DataManager dataManager) {
        this.dataManager = dataManager;
    }

    /**
     * Удаляет все смены операционного дня (и связанные проверки/нарушения).
     * Строка {@link AllTodayShifts} остаётся: общая смена есть и в сутки без нарядов.
     */
    @Transactional
    public void deleteDay(LocalDate date, Dep department) {
        if (date == null || department == null) {
            return;
        }
        List<Shift> shifts = dataManager.load(Shift.class)
                .query("select e from Shift e where e.date = :date and e.departmentToday = :department")
                .parameter("date", date)
                .parameter("department", department.getId())
                .list();
        deleteShifts(shifts);
    }

    @Transactional
    public void deleteShifts(Collection<Shift> shifts) {
        if (shifts == null || shifts.isEmpty()) {
            return;
        }

        Set<UUID> shiftIds = new HashSet<>();
        SaveContext saveContext = new SaveContext();

        for (Shift shift : shifts) {
            if (shift == null || shift.getId() == null) {
                continue;
            }
            Shift loaded = dataManager.load(Shift.class)
                    .id(shift.getId())
                    .optional()
                    .orElse(null);
            if (loaded == null || !shiftIds.add(loaded.getId())) {
                continue;
            }

            removeViolations(loaded.getId(), saveContext);
            removeRouteChecks(loaded.getId(), saveContext);
            removeEmployeeIndicators(loaded.getId(), saveContext);
            saveContext.removing(loaded);
        }

        if (shiftIds.isEmpty()) {
            return;
        }

        dataManager.save(saveContext);
    }

    private void removeViolations(UUID shiftId, SaveContext saveContext) {
        dataManager.load(AdministrativeViolation.class)
                .query("select v from AdministrativeViolation v where v.shift.id = :shiftId")
                .parameter("shiftId", shiftId)
                .list()
                .forEach(saveContext::removing);

        dataManager.load(CriminalViolation.class)
                .query("select v from CriminalViolation v where v.shift.id = :shiftId")
                .parameter("shiftId", shiftId)
                .list()
                .forEach(saveContext::removing);
    }

    private void removeRouteChecks(UUID shiftId, SaveContext saveContext) {
        dataManager.load(RouteCheck.class)
                .query("select c from RouteCheck c where c.shift.id = :shiftId")
                .parameter("shiftId", shiftId)
                .list()
                .forEach(saveContext::removing);
    }

    private void removeEmployeeIndicators(UUID shiftId, SaveContext saveContext) {
        dataManager.load(EmployeeShiftIndicator.class)
                .query("select e from EmployeeShiftIndicator e where e.shift.id = :shiftId")
                .parameter("shiftId", shiftId)
                .list()
                .forEach(saveContext::removing);
    }
}
