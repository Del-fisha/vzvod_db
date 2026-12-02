package com.company.vzvod.shift;

import com.company.vzvod.entity.AdministrativeViolation;
import com.company.vzvod.entity.ArticleOfAdministrative;
import com.company.vzvod.entity.CriminalViolation;
import com.company.vzvod.entity.Gender;
import com.company.vzvod.entity.NumberOfShift;
import com.company.vzvod.entity.ServiceInfo;
import com.company.vzvod.entity.Shift;
import com.company.vzvod.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@DisplayName("Суммы наряда для рапорта о проделанной работе")
class ShiftResultsCollectorTest {

    @Test
    @DisplayName("складывает строки одного маршрута, отбрасывает «Другое» и берёт сотрудника-мужчину")
    void collect_sumsSameRouteAndSkipsAnother() {
        ServiceInfo petrov = employee("Петров", "Пётр", Gender.MALE);
        ServiceInfo sidorov = employee("Сидоров", "Сидор", Gender.MALE);
        ServiceInfo andreeva = employee("Андреева", "Анна", Gender.FEMALE);

        Shift first = route(NumberOfShift._28, 2, 1);
        first.setUnits(Set.of(sidorov, andreeva));
        first.setAdministrativeViolations(Set.of(
                article(ArticleOfAdministrative._18_8),
                article(ArticleOfAdministrative._20_1_2)
        ));
        first.setCriminalViolations(Set.of(criminal()));

        Shift second = route(NumberOfShift._28, 3, 4);
        second.setUnits(Set.of(petrov));
        second.setAdministrativeViolations(Set.of(article(ArticleOfAdministrative._20_20)));
        second.setCriminalViolations(new HashSet<>());

        Shift another = route(NumberOfShift.ANOTHER, 100, 100);
        another.setAdministrativeViolations(Set.of(article(ArticleOfAdministrative._18_8)));

        Shift sixth = route(NumberOfShift._6, null, null);
        sixth.setAdministrativeViolations(Set.of(
                article(ArticleOfAdministrative._20_1),
                article(ArticleOfAdministrative._19_3),
                article(ArticleOfAdministrative._20_21),
                article(ArticleOfAdministrative._20_25),
                article(ArticleOfAdministrative.ANOTHER)
        ));
        sixth.setCriminalViolations(Set.of(criminal(), criminal()));

        List<Shift> shifts = new ArrayList<>();
        shifts.add(sixth);
        shifts.add(another);
        shifts.add(second);
        shifts.add(first);
        shifts.add(null);

        List<ShiftResultsCollector.ShiftRouteResult> results = ShiftResultsCollector.collect(shifts);

        assertEquals(2, results.size());

        ShiftResultsCollector.ShiftRouteResult route28 = results.get(0);
        assertEquals(NumberOfShift._28, route28.number());
        assertEquals(3, route28.countAdministrativeViolations());
        assertEquals(1, route28.count188());
        assertEquals(0, route28.count201());
        assertEquals(1, route28.count2020());
        assertEquals(5, route28.countIbdr());
        assertEquals(1, route28.countCriminalViolations());
        assertEquals(5, route28.countOfStatements());
        assertEquals("Петров", route28.employee().getUser().getLastName());

        ShiftResultsCollector.ShiftRouteResult route6 = results.get(1);
        assertEquals(NumberOfShift._6, route6.number());
        assertEquals(5, route6.countAdministrativeViolations());
        assertEquals(1, route6.count193());
        assertEquals(1, route6.count201());
        assertEquals(1, route6.count2021());
        assertEquals(1, route6.count2025());
        assertEquals(0, route6.count188());
        assertEquals(0, route6.countIbdr());
        assertEquals(2, route6.countCriminalViolations());
        assertEquals(0, route6.countOfStatements());
        assertNull(route6.employee());
    }

    private static Shift route(NumberOfShift number, Integer ibdr, Integer statements) {
        Shift shift = new Shift();
        shift.setNumber(number);
        shift.setIbdr(ibdr);
        shift.setCountOfStatements(statements);
        return shift;
    }

    private static AdministrativeViolation article(ArticleOfAdministrative article) {
        AdministrativeViolation violation = new AdministrativeViolation();
        violation.setId(UUID.randomUUID());
        violation.setArticle(article);
        return violation;
    }

    private static CriminalViolation criminal() {
        CriminalViolation violation = new CriminalViolation();
        violation.setId(UUID.randomUUID());
        return violation;
    }

    private static ServiceInfo employee(String lastName, String firstName, Gender gender) {
        User user = new User();
        user.setLastName(lastName);
        user.setFirstName(firstName);
        user.setPatronymic("Иванович");
        user.setGender(gender);
        ServiceInfo info = new ServiceInfo();
        info.setId(UUID.randomUUID());
        info.setUser(user);
        return info;
    }
}
