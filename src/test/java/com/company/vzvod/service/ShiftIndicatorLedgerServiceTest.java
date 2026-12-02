package com.company.vzvod.service;

import com.company.vzvod.dashboard.stats.StatsCompareMode;
import com.company.vzvod.dashboard.stats.StatsPeriod;
import com.company.vzvod.dashboard.stats.StatsQuery;
import com.company.vzvod.dashboard.stats.StatsResult;
import com.company.vzvod.dashboard.stats.WorkMetric;
import com.company.vzvod.dashboard.todayshift.PeriodMetricRow;
import com.company.vzvod.entity.DayShiftIndicator;
import com.company.vzvod.entity.Dep;
import com.company.vzvod.entity.Department;
import com.company.vzvod.entity.EmployeeShiftIndicator;
import com.company.vzvod.entity.IdCard;
import com.company.vzvod.entity.NumberOfShift;
import com.company.vzvod.entity.ServiceInfo;
import com.company.vzvod.entity.Shift;
import com.company.vzvod.entity.TypeOfShift;
import com.company.vzvod.entity.User;
import com.company.vzvod.shift.ShiftIndicatorKeys;
import com.company.vzvod.test_support.PreTestEntities;
import io.jmix.core.DataManager;
import io.jmix.core.security.SystemAuthenticator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test-postgres")
@DisplayName("Записанные показатели наряда и общей смены")
class ShiftIndicatorLedgerServiceTest {

    @Autowired
    private SystemAuthenticator systemAuthenticator;

    @Autowired
    private DataManager dataManager;

    @Autowired
    private ShiftIndicatorLedgerService ledgerService;

    @Autowired
    private DashboardStatisticsService dashboardStatisticsService;

    @Autowired
    private TodayShiftDashboardService todayShiftDashboardService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final LocalDate day = LocalDate.of(2094, 6, 2);

    @BeforeEach
    void setUp() {
        systemAuthenticator.begin();
        cleanup();
    }

    @AfterEach
    void tearDown() {
        cleanup();
        systemAuthenticator.end();
    }

    @Test
    @DisplayName("закрытый наряд пишет полный результат обоим, открытый — только в общую смену")
    void closedShiftCreditsBothEmployees_openShiftStaysOnTheDay() {
        Department department = saveDepartment(77);
        User first = saveUser(department);
        User second = saveUser(department);
        ServiceInfo firstInfo = first.getServiceInfo();
        ServiceInfo secondInfo = second.getServiceInfo();

        Shift closed = shift(day, LocalTime.of(21, 0), 4, firstInfo, secondInfo);
        Shift open = shift(day, null, 3, firstInfo);

        List<EmployeeShiftIndicator> closedRows = indicators(closed.getId());
        assertEquals(2, closedRows.size());
        assertTrue(closedRows.stream().allMatch(row -> row.getAmount() == 4));
        assertTrue(indicators(open.getId()).isEmpty());

        Dep operational = DepartmentConverter.departmentFromDate(day);
        assertEquals(7, ledgerService.sumDay(operational, day, day, List.of(ShiftIndicatorKeys.IBDR)));

        PeriodMetricRow ibdr = todayShiftDashboardService.loadSnapshot(day, operational).periodMetrics().stream()
                .filter(row -> "period.ibdr".equals(row.messageKey()))
                .findFirst()
                .orElseThrow();
        assertEquals(7, ibdr.shiftCount());

        StatsResult personal = dashboardStatisticsService.loadStats(new StatsQuery(
                StatsPeriod.TODAY,
                day,
                EnumSet.of(WorkMetric.IBDR),
                Set.of(),
                Set.of(),
                StatsCompareMode.EMPLOYEES,
                Set.of(),
                Set.of(first.getId(), second.getId())
        ));
        assertEquals(2, personal.series().size());
        assertEquals(4.0, personal.series().get(0).bucketValues()[0], 0.01);
        assertEquals(4.0, personal.series().get(1).bucketValues()[0], 0.01);

        StatsResult byDepartment = dashboardStatisticsService.loadStats(new StatsQuery(
                StatsPeriod.TODAY,
                day,
                EnumSet.of(WorkMetric.IBDR),
                Set.of(),
                Set.of(),
                StatsCompareMode.DEPARTMENTS,
                Set.of(department.getId()),
                Set.of()
        ));
        assertEquals(4.0, byDepartment.series().get(0).bucketValues()[0], 0.01);

        open.setEndTime(LocalTime.of(22, 0));
        dataManager.save(open);
        assertEquals(1, indicators(open.getId()).size());
        assertEquals(3, indicators(open.getId()).get(0).getAmount());
    }

    @Test
    @DisplayName("общая смена создаётся для отделения этого дня и без нарядов")
    void ensureOperationalDay_createsScheduledDepartmentOnly() {
        java.time.LocalDateTime noon = java.time.LocalDateTime.of(2094, 6, 2, 12, 0);
        LocalDate operational = ShiftOperationalDay.resolveOperationalDate(
                noon,
                java.time.ZoneId.of("Europe/Moscow")
        );
        Dep scheduled = DepartmentConverter.departmentFromDate(operational);
        Dep other = scheduled == Dep.FIRST ? Dep.SECOND : Dep.FIRST;
        dataManager.save(dayRow(operational, other));

        ledgerService.ensureOperationalDay(noon);

        List<com.company.vzvod.entity.AllTodayShifts> rows = dataManager.load(com.company.vzvod.entity.AllTodayShifts.class)
                .query("select e from AllTodayShifts e where e.date = :date")
                .parameter("date", operational)
                .list();
        assertEquals(1, rows.size());
        assertEquals(scheduled, rows.get(0).getDepartment());
    }

    private List<EmployeeShiftIndicator> indicators(java.util.UUID shiftId) {
        return dataManager.load(EmployeeShiftIndicator.class)
                .query("select e from EmployeeShiftIndicator e where e.shift.id = :id and e.metricKey = :key")
                .parameter("id", shiftId)
                .parameter("key", ShiftIndicatorKeys.IBDR)
                .list();
    }

    private Shift shift(LocalDate date, LocalTime endTime, int ibdr, ServiceInfo... units) {
        Shift shift = dataManager.create(Shift.class);
        shift.setDate(date);
        shift.setDepartmentToday(DepartmentConverter.departmentFromDate(date));
        shift.setNumber(NumberOfShift._28);
        shift.setTypeOfShift(TypeOfShift.VZVOD_ROUTE);
        shift.setStartTime(LocalTime.of(9, 0));
        shift.setEndTime(endTime);
        shift.setIbdr(ibdr);
        shift.setMigrant(0);
        shift.setCountOfStatements(0);
        shift.setCountOfClaims(0);
        for (ServiceInfo unit : units) {
            shift.getUnits().add(unit);
        }
        return dataManager.save(shift);
    }

    private com.company.vzvod.entity.AllTodayShifts dayRow(LocalDate date, Dep department) {
        com.company.vzvod.entity.AllTodayShifts row = dataManager.create(com.company.vzvod.entity.AllTodayShifts.class);
        row.setDate(date);
        row.setDepartment(department);
        return row;
    }

    private Department saveDepartment(int number) {
        Department department = dataManager.create(Department.class);
        department.setNumber(number);
        return dataManager.save(department);
    }

    private User saveUser(Department department) {
        User user = dataManager.create(User.class);
        PreTestEntities.updateUser(user);
        user.setUsername("ind" + System.nanoTime());
        user.setPassword(passwordEncoder.encode("x"));
        user = dataManager.save(user);

        IdCard idCard = dataManager.create(IdCard.class);
        PreTestEntities.updateIdCard(idCard);
        idCard = dataManager.save(idCard);

        ServiceInfo serviceInfo = dataManager.create(ServiceInfo.class);
        PreTestEntities.updateServiceInfo(serviceInfo);
        serviceInfo.setUser(user);
        serviceInfo.setDepartment(department);
        serviceInfo.setIdCard(idCard);
        serviceInfo = dataManager.save(serviceInfo);
        user.setServiceInfo(serviceInfo);
        return dataManager.save(user);
    }

    private void cleanup() {
        List<Shift> shifts = dataManager.load(Shift.class)
                .query("select e from Shift e where e.date = :date")
                .parameter("date", day)
                .list();
        for (Shift shift : shifts) {
            dataManager.load(EmployeeShiftIndicator.class)
                    .query("select e from EmployeeShiftIndicator e where e.shift.id = :id")
                    .parameter("id", shift.getId())
                    .list()
                    .forEach(dataManager::remove);
            dataManager.remove(shift);
        }
        List<com.company.vzvod.entity.AllTodayShifts> days = dataManager.load(com.company.vzvod.entity.AllTodayShifts.class)
                .query("select e from AllTodayShifts e where e.date = :date")
                .parameter("date", day)
                .list();
        for (com.company.vzvod.entity.AllTodayShifts dayRow : days) {
            dataManager.load(DayShiftIndicator.class)
                    .query("select e from DayShiftIndicator e where e.dayShift.id = :id")
                    .parameter("id", dayRow.getId())
                    .list()
                    .forEach(dataManager::remove);
            dataManager.remove(dayRow);
        }
    }
}
