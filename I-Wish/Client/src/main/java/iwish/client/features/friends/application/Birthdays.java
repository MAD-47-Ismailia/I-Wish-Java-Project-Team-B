package iwish.client.features.friends.application;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Friend birthday maths and labels. Feb 29 birthdays fall on Feb 28 in other years. */
public final class Birthdays {

    /** How many days ahead counts as "coming up". */
    public static final int SOON_DAYS = 7;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

    private Birthdays() {
    }

    /** Days until the next birthday (0 = today), or -1 when the birth date is unknown. */
    public static int daysUntil(LocalDate birthDate, LocalDate today) {
        if (birthDate == null) {
            return -1;
        }
        LocalDate next = birthDate.withYear(today.getYear());
        if (next.isBefore(today)) {
            next = birthDate.withYear(today.getYear() + 1);
        }
        return (int) ChronoUnit.DAYS.between(today, next);
    }

    /** Short text for a friend card, or "" when the birth date is unknown. Cards highlight it when soon. */
    public static String label(LocalDate birthDate, LocalDate today) {
        int days = daysUntil(birthDate, today);
        if (days < 0) {
            return "";
        }
        return days == 0 ? "Birthday today!" : "Birthday: " + DAY.format(birthDate);
    }

    /** Friends whose birthday is within {@link #SOON_DAYS} days, soonest first. */
    public static List<Friend> upcoming(List<Friend> friends, LocalDate today) {
        return friends.stream()
                .filter(f -> {
                    int days = daysUntil(f.birthDate(), today);
                    return days >= 0 && days <= SOON_DAYS;
                })
                .sorted(Comparator.comparingInt(f -> daysUntil(f.birthDate(), today)))
                .toList();
    }

    /** One line per upcoming birthday, e.g. "Mariam - today", for the Home reminder card. */
    public static String reminderText(List<Friend> friends, LocalDate today) {
        List<Friend> soon = upcoming(friends, today);
        if (soon.isEmpty()) {
            return "No birthdays in the next " + SOON_DAYS + " days";
        }
        StringBuilder text = new StringBuilder();
        for (Friend friend : soon) {
            int days = daysUntil(friend.birthDate(), today);
            String when = days == 0 ? "today!" : days == 1 ? "tomorrow" : "in " + days + " days";
            if (text.length() > 0) {
                text.append('\n');
            }
            text.append(friend.displayName()).append(" - ").append(when);
        }
        return text.toString();
    }
}
