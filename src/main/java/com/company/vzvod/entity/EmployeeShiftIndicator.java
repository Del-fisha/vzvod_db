package com.company.vzvod.entity;

import io.jmix.core.DeletePolicy;
import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.entity.annotation.OnDeleteInverse;
import io.jmix.core.metamodel.annotation.JmixEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

/**
 * Показатель сотрудника за закрытый наряд.
 * Обоим сотрудникам наряда пишется полный результат наряда: во время смены счётчики общие,
 * личная строка появляется, когда у наряда проставлено время окончания.
 * Месяц, год и всего — сумма этих строк, а не отдельные накопители.
 */
@Setter
@Getter
@JmixEntity
@Table(name = "EMPLOYEE_SHIFT_INDICATOR", indexes = {
        @Index(name = "IDX_EMP_SHIFT_IND_SHIFT", columnList = "SHIFT_ID"),
        @Index(name = "IDX_EMP_SHIFT_IND_SI", columnList = "SERVICE_INFO_ID")
}, uniqueConstraints = {
        @UniqueConstraint(name = "UK_EMP_SHIFT_IND", columnNames = {"SHIFT_ID", "SERVICE_INFO_ID", "METRIC_KEY"})
})
@Entity
public class EmployeeShiftIndicator {

    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @jakarta.persistence.Id
    private UUID id;

    @OnDeleteInverse(DeletePolicy.CASCADE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "SHIFT_ID", nullable = false)
    private Shift shift;

    @OnDeleteInverse(DeletePolicy.CASCADE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "SERVICE_INFO_ID", nullable = false)
    private ServiceInfo serviceInfo;

    @Column(name = "METRIC_KEY", nullable = false, length = 64)
    private String metricKey;

    @Column(name = "AMOUNT", nullable = false)
    private Integer amount;
}
