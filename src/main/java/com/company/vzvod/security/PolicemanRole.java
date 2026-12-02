package com.company.vzvod.security;

import com.company.vzvod.entity.*;
import io.jmix.security.model.EntityAttributePolicyAction;
import io.jmix.security.model.EntityPolicyAction;
import io.jmix.security.model.SecurityScope;
import io.jmix.security.role.annotation.EntityAttributePolicy;
import io.jmix.security.role.annotation.EntityPolicy;
import io.jmix.security.role.annotation.ResourceRole;
import io.jmix.security.role.annotation.SpecificPolicy;
import io.jmix.securityflowui.role.annotation.MenuPolicy;
import io.jmix.securityflowui.role.annotation.ViewPolicy;

@ResourceRole(name = "PolicemanRole", code = PolicemanRole.CODE, scope = SecurityScope.UI)
public interface PolicemanRole {
    String CODE = "policeman-role";

    @EntityAttributePolicy(
            entityClass = User.class,
            attributes = {
                    "id",
                    "username",
                    "password",
                    "firstName",
                    "lastName",
                    "patronymic",
                    "dateOfBirth",
                    "serviceInfo",
                    "contactsInfo",
                    "education",
                    "armyService",
                    "vehicleInfo",
                    "gender",
                    "authorities"
            },
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = User.class, actions = EntityPolicyAction.ALL)
    void userEntityFullAccess();

    @EntityAttributePolicy(
            entityClass = ServiceInfo.class,
            attributes = {
                    "id",
                    "user",
                    "department",
                    "rank",
                    "status",
                    "post",
                    "idCard",
                    "token",
                    "breastplate",
                    "startDate",
                    "startOfPost",
                    "serviceBreaks",
                    "penalty",
                    "incentive",
                    "shifts",
                    "vocations",
                    "medicalExamination",
                    "qualificationClass",
                    "vacationDaysEntitled",
                    "vacationDaysAvailable",
                    "vacationDaysUsed"
            },
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = ServiceInfo.class, actions = EntityPolicyAction.ALL)
    void serviceInfoFullAccess();

    @EntityAttributePolicy(
            entityClass = ServiceBreak.class,
            attributes = {"id", "serviceInfo", "fromDate", "toDate"},
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = ServiceBreak.class, actions = EntityPolicyAction.ALL)
    void serviceBreakFullAccess();

    @EntityAttributePolicy(
            entityClass = IdCard.class,
            attributes = {"id", "issued", "spl", "until"},
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = IdCard.class, actions = EntityPolicyAction.ALL)
    void idCardFullAccess();

    @EntityAttributePolicy(
            entityClass = Penalty.class,
            attributes = {
                    "id",
                    "date",
                    "description",
                    "initiator",
                    "orderNumber",
                    "penaltyStatus",
                    "penaltyType",
                    "userServiceInfo"
            },
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = Penalty.class, actions = EntityPolicyAction.ALL)
    void penaltyFullAccess();

    @EntityAttributePolicy(
            entityClass = Incentive.class,
            attributes = {
                    "id",
                    "date",
                    "description",
                    "incentiveType",
                    "initiator",
                    "orderNumber",
                    "userServiceInfo"
            },
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = Incentive.class, actions = EntityPolicyAction.ALL)
    void incentiveFullAccess();

    @EntityAttributePolicy(
            entityClass = Shift.class,
            attributes = {
                    "id",
                    "date",
                    "departmentToday",
                    "typeOfShift",
                    "number",
                    "startTime",
                    "endTime",
                    "units",
                    "countOfStatements",
                    "countOfClaims",
                    "ibdr",
                    "migrant",
                    "administrativeViolations",
                    "criminalViolations"
            },
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = Shift.class, actions = EntityPolicyAction.ALL)
    void shiftFullAccess();

    @EntityAttributePolicy(
            entityClass = AllTodayShifts.class,
            attributes = {"id", "date", "department"},
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = AllTodayShifts.class, actions = {EntityPolicyAction.READ, EntityPolicyAction.DELETE})
    void allTodayShiftsRead();

    @EntityAttributePolicy(
            entityClass = DayShiftIndicator.class,
            attributes = {"id", "dayShift", "metricKey", "amount"},
            action = EntityAttributePolicyAction.VIEW
    )
    @EntityPolicy(entityClass = DayShiftIndicator.class, actions = {EntityPolicyAction.READ})
    void dayShiftIndicatorRead();

    @EntityAttributePolicy(
            entityClass = EmployeeShiftIndicator.class,
            attributes = {"id", "shift", "serviceInfo", "metricKey", "amount"},
            action = EntityAttributePolicyAction.VIEW
    )
    @EntityPolicy(entityClass = EmployeeShiftIndicator.class, actions = {EntityPolicyAction.READ})
    void employeeShiftIndicatorRead();

    @EntityAttributePolicy(
            entityClass = Vocation.class,
            attributes = {
                    "id",
                    "userServiceInfo",
                    "typeId",
                    "type",
                    "startDate",
                    "endDate",
                    "displayEndDate",
                    "countOfDays",
                    "hasDeparture",
                    "cityToDrive",
                    "daysAddedByDeparture"
            },
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = Vocation.class, actions = EntityPolicyAction.ALL)
    void vocationFullAccess();

    @EntityAttributePolicy(
            entityClass = Contacts.class,
            attributes = {
                    "id",
                    "user",
                    "phoneNumber",
                    "registration",
                    "habitation",
                    "nearestMetroStation"
            },
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = Contacts.class, actions = EntityPolicyAction.ALL)
    void contactsFullAccess();

    @EntityAttributePolicy(
            entityClass = Address.class,
            attributes = {
                    "id",
                    "index",
                    "city",
                    "street",
                    "houseNumber",
                    "body",
                    "flat",
                    "typeOfHousing",
                    "statusOfHousing"
            },
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = Address.class, actions = EntityPolicyAction.ALL)
    void addressFullAccess();

    @EntityAttributePolicy(
            entityClass = Education.class,
            attributes = {
                    "id",
                    "status",
                    "type",
                    "nameOfInstitution",
                    "started",
                    "until"
            },
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = Education.class, actions = EntityPolicyAction.ALL)
    void educationFullAccess();

    @EntityAttributePolicy(
            entityClass = AdministrativeViolation.class,
            attributes = {"id", "impact", "shift", "article"},
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = AdministrativeViolation.class, actions = EntityPolicyAction.ALL)
    void administrativeViolationFullAccess();

    @EntityAttributePolicy(
            entityClass = CriminalViolation.class,
            attributes = {"id", "impact", "shift", "type"},
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = CriminalViolation.class, actions = EntityPolicyAction.ALL)
    void criminalViolationFullAccess();

    @EntityAttributePolicy(
            entityClass = RouteCheck.class,
            attributes = {"id", "shift", "serviceInfo", "routeNumber", "checkedAt"},
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = RouteCheck.class, actions = EntityPolicyAction.ALL)
    void routeCheckFullAccess();

    @EntityAttributePolicy(
            entityClass = Event.class,
            attributes = {"id", "name", "description", "eventType", "date", "time", "place", "shiftOfDepartment"},
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = Event.class, actions = EntityPolicyAction.ALL)
    void eventFullAccess();

    @EntityAttributePolicy(
            entityClass = DeletedEvent.class,
            attributes = {
                    "id",
                    "name",
                    "description",
                    "eventType",
                    "date",
                    "time",
                    "place",
                    "shiftOfDepartment",
                    "originalEventId",
                    "restorable"
            },
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = DeletedEvent.class, actions = EntityPolicyAction.ALL)
    void deletedEventFullAccess();

    @EntityAttributePolicy(
            entityClass = Vehicle.class,
            attributes = {
                    "id",
                    "user",
                    "ownerShortFio",
                    "brand",
                    "model",
                    "stateNumber",
                    "registrationCertificate",
                    "insurance"
            },
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = Vehicle.class, actions = EntityPolicyAction.ALL)
    void vehicleFullAccess();

    @EntityAttributePolicy(
            entityClass = Department.class,
            attributes = {"id", "number", "serviceInfos"},
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = Department.class, actions = EntityPolicyAction.ALL)
    void departmentFullAccess();

    @EntityAttributePolicy(
            entityClass = AnnualMark.class,
            attributes = {"id", "serviceInfo", "kind", "markYear", "checked", "performedOn", "validUntil"},
            action = EntityAttributePolicyAction.MODIFY
    )
    @EntityPolicy(entityClass = AnnualMark.class, actions = EntityPolicyAction.ALL)
    void annualMarkFullAccess();

    @ViewPolicy(viewIds = {
            "MainView",
            "UserListView",
            "UserCardView",
            "User.detail",
            "ServiceInfo.list",
            "ServiceInfo.detail",
            "ServiceBreak.detail",
            "IdCard.detail",
            "Penalty.detail",
            "Penalty.list",
            "MyPenalty.list",
            "Incentive.detail",
            "Incentive.list",
            "MyIncentive.list",
            "Shift.detail",
            "Shift.list",
            "Vocation.list",
            "Vocation.detail",
            "Contacts.detail",
            "Address.detail",
            "Education.detail",
            "UserCardView",
            "ShiftBlankView",
            "AdministrativeViolation.detail",
            "AdministrativeViolation.list",
            "MyAdministrativeViolation.list",
            "ProfileRedirect",
            "CriminalViolation.detail",
            "CriminalViolation.list",
            "MyCriminalViolation.list",
            "MyShift.list",
            "Event.list",
            "LastEvent.list",
            "LastEvent.detail",
            "Event.detail",
            "DeletedEvent.detail",
            "DeletedEvent.list",
            "Vehicle.list",
            "Vehicle.detail",
            "MyVehicle.list",
            "Department.list",
            "MainViewTopMenu",
            "CompensatoryTimeRaportView",
            "DailyShiftRaportView",
            "ShiftTransferRaportView",
            "FinancialAssistanceRaportView",
            "ShiftResultsRaportView",
            "WorkResultsStatisticsDialog",
            "TodayShiftDashboardView",
            "DayShiftDashboardView",
            "AllTodayShifts.list",
            "AnnualProfView",
            "AnnualCpdView",
            "AnnualTestsView",
            "AnnualPsychView",
            "AnnualOthersView"
    })
    void userViews();

    @MenuPolicy(menuIds = {
            "my_data",
            "my_profile",
            "my_transport",
            "my_shifts",
            "my_administrative_violations",
            "my_criminal_violations",
            "my_penalties",
            "my_incentives",
            "events",
            "raports",
            "future_events",
            "last_events",
            "deleted_events",
            "CompensatoryTimeRaportView",
            "DailyShiftRaportView",
            "ShiftTransferRaportView",
            "FinancialAssistanceRaportView",
            "ShiftResultsRaportView",
            "annual",
            "annual_prof",
            "annual_cpd",
            "annual_tests",
            "annual_psych",
            "annual_others"
    })
    void userMenu();

    @SpecificPolicy(resources = "ui.loginToUi")
    void loginToUi();
}