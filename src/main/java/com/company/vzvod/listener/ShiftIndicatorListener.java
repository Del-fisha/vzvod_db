package com.company.vzvod.listener;

import com.company.vzvod.entity.AdministrativeViolation;
import com.company.vzvod.entity.CriminalViolation;
import com.company.vzvod.entity.Dep;
import com.company.vzvod.entity.Shift;
import com.company.vzvod.service.ShiftIndicatorLedgerService;
import io.jmix.core.Id;
import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.event.EntityChangedEvent;
import io.jmix.core.security.SystemAuthenticator;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.UUID;

/**
 * После сохранения наряда или нарушения переписывает записанные показатели.
 * Событие приходит уже после flush, поэтому строки ссылаются на существующий наряд.
 */
@Component
public class ShiftIndicatorListener {

    private final ShiftIndicatorLedgerService ledgerService;
    private final UnconstrainedDataManager dataManager;
    private final SystemAuthenticator systemAuthenticator;

    public ShiftIndicatorListener(
            ShiftIndicatorLedgerService ledgerService,
            UnconstrainedDataManager dataManager,
            SystemAuthenticator systemAuthenticator
    ) {
        this.ledgerService = ledgerService;
        this.dataManager = dataManager;
        this.systemAuthenticator = systemAuthenticator;
    }

    @EventListener
    public void onShiftChanged(EntityChangedEvent<Shift> event) {
        systemAuthenticator.runWithSystem(() -> {
            if (event.getType() == EntityChangedEvent.Type.DELETED) {
                ledgerService.recomputeDay(oldDate(event), oldDepartment(event));
                return;
            }
            if (event.getType() == EntityChangedEvent.Type.UPDATED
                    && (event.getChanges().isChanged("date") || event.getChanges().isChanged("departmentToday"))) {
                ledgerService.recomputeDay(oldDate(event), oldDepartment(event));
            }
            Object id = event.getEntityId().getValue();
            if (id instanceof UUID shiftId) {
                ledgerService.syncShift(shiftId);
            }
        });
    }

    @EventListener
    public void onAdministrativeViolationChanged(EntityChangedEvent<AdministrativeViolation> event) {
        UUID shiftId = event.getType() == EntityChangedEvent.Type.DELETED
                ? oldShiftId(event)
                : administrativeShiftId(event.getEntityId());
        syncShift(shiftId);
    }

    @EventListener
    public void onCriminalViolationChanged(EntityChangedEvent<CriminalViolation> event) {
        UUID shiftId = event.getType() == EntityChangedEvent.Type.DELETED
                ? oldShiftId(event)
                : criminalShiftId(event.getEntityId());
        syncShift(shiftId);
    }

    private UUID administrativeShiftId(Id<AdministrativeViolation> id) {
        AdministrativeViolation violation = dataManager.load(id)
                .fetchPlan(f -> f.add("shift", s -> s.add("id")))
                .optional()
                .orElse(null);
        return violation == null || violation.getShift() == null ? null : violation.getShift().getId();
    }

    private UUID criminalShiftId(Id<CriminalViolation> id) {
        CriminalViolation violation = dataManager.load(id)
                .fetchPlan(f -> f.add("shift", s -> s.add("id")))
                .optional()
                .orElse(null);
        return violation == null || violation.getShift() == null ? null : violation.getShift().getId();
    }

    private void syncShift(UUID shiftId) {
        if (shiftId == null) {
            return;
        }
        systemAuthenticator.runWithSystem(() -> ledgerService.syncShift(shiftId));
    }

    private static UUID oldShiftId(EntityChangedEvent<?> event) {
        Id<?> ref = event.getChanges().getOldReferenceId("shift");
        Object value = ref == null ? null : ref.getValue();
        return value instanceof UUID id ? id : null;
    }

    private static LocalDate oldDate(EntityChangedEvent<Shift> event) {
        Object value = event.getChanges().getOldValue("date");
        return value instanceof LocalDate date ? date : null;
    }

    private static Dep oldDepartment(EntityChangedEvent<Shift> event) {
        Object value = event.getChanges().getOldValue("departmentToday");
        if (value instanceof Dep dep) {
            return dep;
        }
        if (value instanceof Number number) {
            return Dep.fromId(number.intValue());
        }
        return null;
    }
}
