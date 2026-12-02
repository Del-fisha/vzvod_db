package com.company.vzvod.security;

import io.jmix.security.model.SecurityScope;
import io.jmix.security.role.annotation.ResourceRole;
import io.jmix.security.role.annotation.SpecificPolicy;
import io.jmix.securityflowui.role.UiMinimalPolicies;
import io.jmix.securityflowui.role.annotation.ViewPolicy;

@ResourceRole(name = "UI: minimal access", code = UiMinimalRole.CODE, scope = SecurityScope.UI)
public interface UiMinimalRole extends UiMinimalPolicies {

    String CODE = "ui-minimal";

    @ViewPolicy(viewIds = {
            "MainViewTopMenu",
            "PrintHubView",
            "CompensatoryTimeRaportView",
            "DailyShiftRaportView",
            "ShiftTransferRaportView",
            "FinancialAssistanceRaportView",
            "ShiftResultsRaportView"
    })
    void main();

    @ViewPolicy(viewIds = "ChangePasswordView")
    void changePassword();

    @ViewPolicy(viewIds = "LoginView")
    @SpecificPolicy(resources = "ui.loginToUi")
    void login();
}
