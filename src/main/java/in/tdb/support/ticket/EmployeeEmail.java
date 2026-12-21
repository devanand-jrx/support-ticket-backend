package in.tdb.support.ticket;

import java.util.Locale;

final class EmployeeEmail {

    private EmployeeEmail() {
    }

    static String normalise(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
