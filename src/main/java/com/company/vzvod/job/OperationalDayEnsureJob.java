package com.company.vzvod.job;

import com.company.vzvod.service.ShiftIndicatorLedgerService;
import io.jmix.core.security.Authenticated;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * В 04:05 по Москве операционные сутки уже сменились (граница 04:00).
 * Строка общей смены создаётся даже если нарядов в эти сутки ещё нет.
 */
public class OperationalDayEnsureJob implements Job {

    @Autowired
    private ShiftIndicatorLedgerService ledgerService;

    @Authenticated
    @Override
    public void execute(JobExecutionContext context) {
        ledgerService.ensureOperationalDay(LocalDateTime.now(ZoneId.of("Europe/Moscow")));
    }
}
