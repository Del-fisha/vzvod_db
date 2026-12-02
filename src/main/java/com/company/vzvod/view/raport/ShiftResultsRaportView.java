package com.company.vzvod.view.raport;

import com.company.vzvod.entity.NumberOfShift;
import com.company.vzvod.service.dto.raport.PersonDto;
import com.company.vzvod.service.dto.raport.ShiftResultsRaportDto;
import com.company.vzvod.service.raport.ShiftResultsRaportSender;
import com.company.vzvod.service.raport.ShiftResultsRaportService;
import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.StreamRegistration;
import com.vaadin.flow.server.StreamResource;
import com.vaadin.flow.server.VaadinSession;
import io.jmix.core.Messages;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.component.checkbox.JmixCheckbox;
import io.jmix.flowui.component.combobox.JmixComboBox;
import io.jmix.flowui.component.multiselectcombobox.JmixMultiSelectComboBox;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.view.StandardOutcome;
import io.jmix.flowui.view.StandardView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import org.springframework.beans.factory.annotation.Autowired;

import java.io.ByteArrayInputStream;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@ViewController("ShiftResultsRaportView")
@ViewDescriptor(value = "shift-results-raport-view.xml", path = "shift-results-raport-view.xml")
public class ShiftResultsRaportView extends StandardView {

    private static final String MSG_PREFIX = "com.company.vzvod.view.raport/shiftResultsRaportView.";
    private static final String RECIPIENT_PREFIX = "com.company.vzvod.view.raport/compensatoryTimeRaportView.";
    private static final String OOOP_DEPUTY_FULL_DEFAULT =
            "Зам. начальника ОООП Самусенко Виктор Александрович подполковник";
    private static final String OOOP_DEPUTY_PREFIX_DEFAULT = "Зам. начальника ОООП";
    private static final String OOOP_DEPUTY_POSITION_DEFAULT = "Зам. начальника ОООП";

    @Autowired
    private Messages messages;

    @Autowired
    private Notifications notifications;

    @Autowired
    private ShiftResultsRaportService shiftResultsRaportService;

    @Autowired
    private ShiftResultsRaportSender raportSender;

    @ViewComponent
    private JmixComboBox<String> commanderComboBox;

    @ViewComponent
    private JmixCheckbox allRoutesCheckBox;

    @ViewComponent
    private JmixMultiSelectComboBox<NumberOfShift> routesComboBox;

    private List<NumberOfShift> todayRoutes = List.of();
    private boolean syncing;

    @Subscribe
    public void onInit(InitEvent event) {
        String ooopDeputyFull = msgOrDefault(RECIPIENT_PREFIX + "recipient.ooopDeputy.full", OOOP_DEPUTY_FULL_DEFAULT);
        commanderComboBox.setItems(
                messages.getMessage(RECIPIENT_PREFIX + "recipient.chief.full"),
                messages.getMessage(RECIPIENT_PREFIX + "recipient.deputy.full"),
                ooopDeputyFull,
                messages.getMessage(RECIPIENT_PREFIX + "recipient.actingChief.full")
        );

        todayRoutes = shiftResultsRaportService.todayRouteNumbers();
        syncing = true;
        routesComboBox.setItems(todayRoutes);
        routesComboBox.setItemLabelGenerator(NumberOfShift::getId);
        allRoutesCheckBox.setValue(true);
        routesComboBox.setValue(new LinkedHashSet<>(todayRoutes));
        syncing = false;
    }

    @Subscribe("allRoutesCheckBox")
    public void onAllRoutesCheckBoxValueChange(
            AbstractField.ComponentValueChangeEvent<JmixCheckbox, Boolean> event) {
        if (syncing) {
            return;
        }
        syncing = true;
        try {
            if (Boolean.TRUE.equals(event.getValue())) {
                routesComboBox.setValue(new LinkedHashSet<>(todayRoutes));
            } else if (event.isFromClient()) {
                routesComboBox.clear();
            }
        } finally {
            syncing = false;
        }
    }

    @Subscribe("routesComboBox")
    public void onRoutesComboBoxValueChange(
            AbstractField.ComponentValueChangeEvent<JmixMultiSelectComboBox<NumberOfShift>, Set<NumberOfShift>> event) {
        if (syncing) {
            return;
        }
        Set<NumberOfShift> selected = event.getValue() == null ? Set.of() : event.getValue();
        boolean all = !todayRoutes.isEmpty()
                && selected.size() == todayRoutes.size()
                && selected.containsAll(todayRoutes);
        if (all == Boolean.TRUE.equals(allRoutesCheckBox.getValue())) {
            return;
        }
        syncing = true;
        try {
            allRoutesCheckBox.setValue(all);
        } finally {
            syncing = false;
        }
    }

    @Subscribe("printBtn")
    public void onPrintBtnClick(ClickEvent<JmixButton> event) {
        String commander = commanderComboBox.getValue();
        boolean allRoutes = Boolean.TRUE.equals(allRoutesCheckBox.getValue());
        Set<NumberOfShift> selected = routesComboBox.getValue();
        if (commander == null || commander.isBlank()
                || (!allRoutes && (selected == null || selected.isEmpty()))) {
            notifications.create(messages.getMessage(MSG_PREFIX + "validation.fillAllFields"))
                    .withType(Notifications.Type.WARNING)
                    .show();
            return;
        }

        ShiftResultsRaportDto raport = shiftResultsRaportService.build(
                fromRecipientString(commander),
                allRoutes ? null : selected
        );
        if (raport.getRoutes() == null || raport.getRoutes().isEmpty()) {
            notifications.create(messages.getMessage(MSG_PREFIX + "validation.noRoutes"))
                    .withType(Notifications.Type.WARNING)
                    .show();
            return;
        }

        try {
            byte[] pdfBytes = raportSender.sendShiftResultsPdf(raport);
            if (pdfBytes == null || pdfBytes.length == 0) {
                notifications.create(messages.getMessage(MSG_PREFIX + "notification.serviceUnavailable"))
                        .withType(Notifications.Type.ERROR)
                        .show();
                return;
            }
            openPdfInNewTab(pdfBytes, "shift-results-" + UUID.randomUUID() + ".pdf");
            notifications.create(messages.getMessage(MSG_PREFIX + "notification.sent"))
                    .withType(Notifications.Type.SUCCESS)
                    .show();
            close(StandardOutcome.CLOSE);
        } catch (org.springframework.web.client.HttpStatusCodeException e) {
            String status = e.getStatusCode().toString();
            notifications.create(messages.getMessage(MSG_PREFIX + "notification.sendErrorWithStatus", status))
                    .withType(Notifications.Type.ERROR)
                    .show();
        } catch (org.springframework.web.client.RestClientException e) {
            notifications.create(messages.getMessage(MSG_PREFIX + "notification.serviceUnavailable"))
                    .withType(Notifications.Type.ERROR)
                    .show();
        }
    }

    private void openPdfInNewTab(byte[] bytes, String fileName) {
        StreamResource resource = new StreamResource(fileName, () -> new ByteArrayInputStream(bytes));
        resource.setContentType("application/pdf");
        StreamRegistration registration = VaadinSession.getCurrent()
                .getResourceRegistry()
                .registerResource(resource);
        UI.getCurrent().getPage().open(registration.getResourceUri().toString(), "_blank");
    }

    private PersonDto fromRecipientString(String s) {
        String position;
        String lastName;
        String firstName;
        String middleName;
        String rank;

        String chiefPrefix = messages.getMessage(RECIPIENT_PREFIX + "recipient.chief.prefix");
        String deputyPrefix = messages.getMessage(RECIPIENT_PREFIX + "recipient.deputy.prefix");
        String actingChiefPrefix = messages.getMessage(RECIPIENT_PREFIX + "recipient.actingChief.prefix");
        String ooopDeputyPrefix = msgOrDefault(RECIPIENT_PREFIX + "recipient.ooopDeputy.prefix", OOOP_DEPUTY_PREFIX_DEFAULT);

        String sNorm = normalizePrefixLike(s);
        String chiefNorm = normalizePrefixLike(chiefPrefix);
        String deputyNorm = normalizePrefixLike(deputyPrefix);
        String actingChiefNorm = normalizePrefixLike(actingChiefPrefix);
        String ooopDeputyNorm = normalizePrefixLike(ooopDeputyPrefix);

        if (sNorm.startsWith(ooopDeputyNorm)) {
            String[] parts = s.split("\\s+");
            position = msgOrDefault(RECIPIENT_PREFIX + "recipient.ooopDeputy.position", OOOP_DEPUTY_POSITION_DEFAULT);
            lastName = parts[3];
            firstName = parts[4];
            middleName = parts[5];
            rank = parts[6];
        } else if (sNorm.startsWith(actingChiefNorm)) {
            String[] parts = s.split("\\s+");
            position = messages.getMessage(RECIPIENT_PREFIX + "recipient.actingChief.position");
            lastName = parts[2];
            firstName = parts[3];
            middleName = parts[4];
            rank = parts[5];
        } else if (sNorm.startsWith(deputyNorm)) {
            String[] parts = s.split("\\s+");
            position = messages.getMessage(RECIPIENT_PREFIX + "recipient.deputy.position");
            lastName = parts[2];
            firstName = parts[3];
            middleName = parts[4];
            rank = parts[5];
        } else if (sNorm.startsWith(chiefNorm)) {
            String[] parts = s.split("\\s+");
            position = messages.getMessage(RECIPIENT_PREFIX + "recipient.chief.position");
            lastName = parts[1];
            firstName = parts[2];
            middleName = parts[3];
            rank = parts[4];
        } else {
            position = s;
            lastName = s;
            firstName = "UNKNOWN";
            middleName = null;
            rank = null;
        }

        return PersonDto.builder()
                .firstName(firstName)
                .lastName(lastName)
                .middleName(middleName)
                .rank(rank)
                .position(position)
                .gender(null)
                .build();
    }

    private static String normalizePrefixLike(String v) {
        if (v == null) {
            return "";
        }
        return v.toLowerCase()
                .replace(".", "")
                .replace(" ", "")
                .trim();
    }

    private String msgOrDefault(String key, String defaultValue) {
        String v = messages.getMessage(key);
        return key.equals(v) ? defaultValue : v;
    }
}
