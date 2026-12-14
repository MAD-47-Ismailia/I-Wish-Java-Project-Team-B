package iwish.client.features.friends.application;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class BirthdaysTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 15);

    private static Friend friend(String name, LocalDate birthDate) {
        return new Friend(1, name, name + "@iwish.com", false, null, birthDate);
    }

    @Test
    void daysUntil_todayTomorrowNextYearAndUnknown() {
        assertEquals(0, Birthdays.daysUntil(LocalDate.of(2000, 12, 15), TODAY));
        assertEquals(1, Birthdays.daysUntil(LocalDate.of(2000, 12, 16), TODAY));
        assertEquals(21, Birthdays.daysUntil(LocalDate.of(2004, 1, 5), TODAY));
        assertEquals(364, Birthdays.daysUntil(LocalDate.of(2004, 12, 14), TODAY));
        assertEquals(-1, Birthdays.daysUntil(null, TODAY));
    }

    @Test
    void daysUntil_feb29FallsOnFeb28InNonLeapYears() {
        assertEquals(0, Birthdays.daysUntil(LocalDate.of(2004, 2, 29), LocalDate.of(2027, 2, 28)));
    }

    @Test
    void label_todayOrDate() {
        assertEquals("Birthday today!", Birthdays.label(LocalDate.of(2000, 12, 15), TODAY));
        assertEquals("Birthday: 16 Dec", Birthdays.label(LocalDate.of(2000, 12, 16), TODAY));
        assertEquals("Birthday: 4 Feb", Birthdays.label(LocalDate.of(2004, 2, 4), TODAY));
        assertEquals("", Birthdays.label(null, TODAY));
    }

    @Test
    void reminderText_listsOnlyThisWeekSoonestFirst() {
        List<Friend> friends = List.of(
                friend("Eslam", LocalDate.of(2001, 12, 20)),
                friend("Mariam", LocalDate.of(2002, 12, 15)),
                friend("Nada", LocalDate.of(2004, 2, 4)),
                friend("NoDate", null));
        assertEquals("Mariam - today!\nEslam - in 5 days", Birthdays.reminderText(friends, TODAY));
        assertEquals("No birthdays in the next 7 days",
                Birthdays.reminderText(List.of(friend("Nada", LocalDate.of(2004, 2, 4))), TODAY));
    }
}
