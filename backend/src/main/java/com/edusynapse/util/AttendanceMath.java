package com.edusynapse.util;

import com.edusynapse.entity.Attendance;
import com.edusynapse.entity.AttendanceStatus;
import java.util.Collection;

/** Attendance % = (PRESENT + LATE) / (all records except EXCUSED) * 100, rounded to 1 decimal. */
public final class AttendanceMath {
    private AttendanceMath() {}

    public static double percentage(long present, long late, long absent) {
        long denom = present + late + absent;
        return denom == 0 ? 0.0 : Math.round((present + late) * 1000.0 / denom) / 10.0;
    }

    public static double percentage(Collection<Attendance> records) {
        long p = 0, l = 0, a = 0;
        for (Attendance r : records) {
            if (r.getStatus() == AttendanceStatus.PRESENT) p++;
            else if (r.getStatus() == AttendanceStatus.LATE) l++;
            else if (r.getStatus() == AttendanceStatus.ABSENT) a++;
        }
        return percentage(p, l, a);
    }
}
