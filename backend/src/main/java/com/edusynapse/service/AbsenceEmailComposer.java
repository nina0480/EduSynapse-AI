package com.edusynapse.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Pattern;

/** Builds the absence e-mail text. Plain Java on purpose: no framework, easy to test. */
public final class AbsenceEmailComposer {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@,;<>]+@[^\\s@,;<>]+\\.[^\\s@,;<>]+$");

    private AbsenceEmailComposer() {}

    public record Message(String subject, String body) {}

    public static boolean isValidEmail(String email) {
        return email != null && email.length() <= 150 && EMAIL.matcher(email.trim()).matches();
    }

    /** Removes line breaks and control characters so user-entered text can never inject extra mail headers. */
    static String clean(String s) {
        return s == null ? "" : s.replaceAll("[\\r\\n\\t\\p{Cntrl}]+", " ").trim();
    }

    public static Message compose(String guardianName, String studentName, String enrollmentNo, String branchName, String branchPhone, LocalDate date) {
        String guardian = clean(guardianName).isEmpty() ? "Parent/Guardian" : clean(guardianName);
        String student = clean(studentName), branch = clean(branchName), when = date.format(DATE);
        String contact = clean(branchPhone).isEmpty() ? "the branch office" : "the branch office on " + clean(branchPhone);
        String subject = "Absence notice: " + student + " on " + when;
        String body = "Dear " + guardian + ",\n\n"
                + "This is to inform you that " + student + " (Enrollment No. " + clean(enrollmentNo) + ") was marked absent on " + when
                + " at " + branch + ".\n\n"
                + "If this absence was planned, or you believe it was recorded by mistake, please contact " + contact + ".\n\n"
                + "Regards,\n" + branch + "\nEduSynapse AI\n\n"
                + "This is an automated message.";
        return new Message(subject, body);
    }
}
