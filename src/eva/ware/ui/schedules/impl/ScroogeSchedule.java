package eva.ware.ui.schedules.impl;

import eva.ware.ui.schedules.Schedule;
import eva.ware.ui.schedules.TimeType;

public class ScroogeSchedule
        extends Schedule {
    @Override
    public String getName() {
        return "Скрудж";
    }

    @Override
    public TimeType[] getTimes() {
        return new TimeType[]{TimeType.FIFTEEN_HALF};
    }
}
