package com.company.vzvod.util;

import com.company.vzvod.entity.Department;
import com.company.vzvod.entity.Post;
import com.company.vzvod.entity.Rank;
import com.company.vzvod.entity.ServiceInfo;
import com.company.vzvod.entity.User;

import java.util.Comparator;
import java.util.Locale;

/**
 * Единый порядок списков сотрудников: должность, звание (убыв.), фамилия.
 */
public final class EmployeeOrdering {

    public static final String JPQL_USER_SUFFIX =
            "order by u.serviceInfo.post, u.serviceInfo.rank desc, u.lastName";

    public static final String JPQL_SERVICE_INFO_SUFFIX =
            "order by e.post, e.rank desc, e.user.lastName";

    private EmployeeOrdering() {
    }

    public static Comparator<ServiceInfo> serviceInfoComparator() {
        return Comparator
                .comparing(EmployeeOrdering::postKey, Comparator.nullsLast(String::compareTo))
                .thenComparing(EmployeeOrdering::rankSortKey, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(si -> lastNameSortKey(si.getUser()), Comparator.nullsLast(String::compareTo));
    }

    public static Comparator<User> userComparator() {
        return Comparator
                .comparing((User u) -> postKey(u.getServiceInfo()), Comparator.nullsLast(String::compareTo))
                .thenComparing(u -> rankSortKey(u.getServiceInfo()), Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(u -> lastNameKey(u), Comparator.nullsLast(String::compareTo));
    }

    /**
     * Должность, затем фамилия. Звание в этот порядок не входит.
     */
    public static Comparator<User> userByPostThenLastName() {
        return Comparator
                .comparing((User u) -> postKey(u.getServiceInfo()), Comparator.nullsLast(String::compareTo))
                .thenComparing(u -> lastNameKey(u), Comparator.nullsLast(String::compareTo));
    }

    /**
     * Выбор напарника: своё отделение, затем другое, затем без отделения.
     * Внутри группы — фамилия. {@code myDepartment} — 1 или 2, иначе группы «своё» нет.
     */
    public static Comparator<User> partnerPickOrder(Integer myDepartment) {
        Integer mine = myDepartment != null && (myDepartment == 1 || myDepartment == 2)
                ? myDepartment
                : null;
        return Comparator
                .comparingInt((User u) -> partnerDepartmentGroup(u, mine))
                .thenComparing(u -> lastNameKey(u), Comparator.nullsLast(String::compareTo))
                .thenComparing(u -> firstNameKey(u), Comparator.nullsLast(String::compareTo));
    }

    public static String postSortKey(ServiceInfo si) {
        return postKey(si);
    }

    public static String lastNameSortKey(User user) {
        return lastNameKey(user);
    }

    public static void sortServiceInfosInPlace(Iterable<ServiceInfo> items) {
        if (items instanceof java.util.List<ServiceInfo> list) {
            list.sort(serviceInfoComparator());
        }
    }

    private static String postKey(ServiceInfo si) {
        if (si == null) {
            return null;
        }
        Post post = si.getPost();
        return post == null ? null : post.getId();
    }

    private static String rankSortKey(ServiceInfo si) {
        if (si == null) {
            return null;
        }
        Rank rank = si.getRank();
        return rank == null ? null : rank.getId();
    }

    private static String lastNameKey(User user) {
        if (user == null || user.getLastName() == null) {
            return null;
        }
        return user.getLastName().trim().toLowerCase(Locale.ROOT);
    }

    private static String firstNameKey(User user) {
        if (user == null || user.getFirstName() == null) {
            return null;
        }
        return user.getFirstName().trim().toLowerCase(Locale.ROOT);
    }

    private static int partnerDepartmentGroup(User user, Integer mine) {
        Integer number = departmentNumber(user);
        if (number == null) {
            return 2;
        }
        if (mine != null && mine.equals(number)) {
            return 0;
        }
        return 1;
    }

    private static Integer departmentNumber(User user) {
        if (user == null || user.getServiceInfo() == null) {
            return null;
        }
        Department department = user.getServiceInfo().getDepartment();
        if (department == null) {
            return null;
        }
        Integer number = department.getNumber();
        if (number == null || (number != 1 && number != 2)) {
            return null;
        }
        return number;
    }
}
