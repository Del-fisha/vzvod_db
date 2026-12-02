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
 * Записанный показатель операционных суток ({@link AllTodayShifts}).
 * Одна строка — один ключ показателя. Месяц, год и итог взвода считаются суммой таких строк.
 */
@Setter
@Getter
@JmixEntity
@Table(name = "DAY_SHIFT_INDICATOR", indexes = {
        @Index(name = "IDX_DAY_SHIFT_IND_DAY", columnList = "DAY_SHIFT_ID")
}, uniqueConstraints = {
        @UniqueConstraint(name = "UK_DAY_SHIFT_IND", columnNames = {"DAY_SHIFT_ID", "METRIC_KEY"})
})
@Entity
public class DayShiftIndicator {

    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @jakarta.persistence.Id
    private UUID id;

    @OnDeleteInverse(DeletePolicy.CASCADE)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "DAY_SHIFT_ID", nullable = false)
    private AllTodayShifts dayShift;

    @Column(name = "METRIC_KEY", nullable = false, length = 64)
    private String metricKey;

    @Column(name = "AMOUNT", nullable = false)
    private Integer amount;
}
