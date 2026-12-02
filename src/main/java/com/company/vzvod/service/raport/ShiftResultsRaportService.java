package com.company.vzvod.service.raport;

import com.company.vzvod.entity.NumberOfShift;
import com.company.vzvod.entity.ServiceInfo;
import com.company.vzvod.entity.Shift;
import com.company.vzvod.entity.User;
import com.company.vzvod.service.dto.raport.PersonDto;
import com.company.vzvod.service.dto.raport.ShiftResultRouteDto;
import com.company.vzvod.service.dto.raport.ShiftResultsRaportDto;
import com.company.vzvod.shift.ShiftResultsCollector;
import com.company.vzvod.shift.ShiftResultsCollector.ShiftRouteResult;
import io.jmix.core.DataManager;
import io.jmix.core.Messages;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;

@Service
public class ShiftResultsRaportService {

    static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final DataManager dataManager;
    private final Messages messages;

    public ShiftResultsRaportService(DataManager dataManager, Messages messages) {
        this.dataManager = dataManager;
        this.messages = messages;
    }

    public LocalDate today() {
        return LocalDate.now(MOSCOW);
    }

    public List<NumberOfShift> todayRouteNumbers() {
        return collect(today()).stream().map(ShiftRouteResult::number).toList();
    }

    /**
     * @param selected {@code null} — все сегодняшние наряды, кроме «Другое»
     */
    public ShiftResultsRaportDto build(PersonDto recipient, Collection<NumberOfShift> selected) {
        LocalDate today = today();
        List<ShiftRouteResult> routes = collect(today);
        if (selected != null) {
            routes = routes.stream().filter(route -> selected.contains(route.number())).toList();
        }

        ShiftResultsRaportDto dto = new ShiftResultsRaportDto();
        dto.setRecipient(recipient);
        dto.setShiftDate(today.format(DATE));
        dto.setRoutes(routes.stream().map(this::toRoute).toList());
        return dto;
    }

    private List<ShiftRouteResult> collect(LocalDate date) {
        List<Shift> shifts = dataManager.load(Shift.class)
                .query("""
                        select s from Shift s
                        where s.date = :date
                          and s.number is not null
                          and s.number <> :another
                          and s.number <> 'Another'
                        """)
                .parameter("date", date)
                .parameter("another", NumberOfShift.ANOTHER.getId())
                .fetchPlan(fp -> fp
                        .add("number")
                        .add("ibdr")
                        .add("countOfStatements")
                        .add("administrativeViolations", violation -> violation.add("article"))
                        .add("criminalViolations", violation -> violation.add("id"))
                        .add("units", unit -> unit
                                .add("post")
                                .add("rank")
                                .add("user", user -> user
                                        .add("firstName")
                                        .add("lastName")
                                        .add("patronymic")
                                        .add("gender"))))
                .list();
        return ShiftResultsCollector.collect(shifts);
    }

    private ShiftResultRouteDto toRoute(ShiftRouteResult result) {
        ShiftResultRouteDto dto = new ShiftResultRouteDto();
        dto.setNumberOfShift(result.number().getId());
        dto.setCountAdministrativeViolations(result.countAdministrativeViolations());
        dto.setCount188(result.count188());
        dto.setCount193(result.count193());
        dto.setCount201(result.count201());
        dto.setCount2020(result.count2020());
        dto.setCount2021(result.count2021());
        dto.setCount2025(result.count2025());
        dto.setCountIbdr(result.countIbdr());
        dto.setCountCrimitalViolations(result.countCriminalViolations());
        dto.setCountOfStatements(result.countOfStatements());
        dto.setEmployee(toPerson(result.employee()));
        return dto;
    }

    private PersonDto toPerson(ServiceInfo serviceInfo) {
        if (serviceInfo == null || serviceInfo.getUser() == null) {
            return null;
        }
        User user = serviceInfo.getUser();
        String rank = serviceInfo.getRank() == null ? null : messages.getMessage(serviceInfo.getRank());
        String position = serviceInfo.getPost() == null ? null : messages.getMessage(serviceInfo.getPost());
        return PersonDto.builder()
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .middleName(user.getPatronymic())
                .rank(rank)
                .position(position)
                .gender("MALE")
                .build();
    }
}
