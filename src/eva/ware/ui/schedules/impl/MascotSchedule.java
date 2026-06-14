package eva.ware.ui.schedules.impl;

import eva.ware.ui.schedules.Schedule;
import eva.ware.ui.schedules.TimeType;

public class MascotSchedule
        extends Schedule {
    @Override
    public String getName() {
        return "Талисман";
    }

    @Override
    public TimeType[] getTimes() {
        return new TimeType[]{TimeType.NINETEEN_HALF};
    }
}
