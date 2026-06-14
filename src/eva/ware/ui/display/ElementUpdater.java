package eva.ware.ui.display;

import eva.ware.events.EventUpdate;
import eva.ware.utils.client.IMinecraft;

public interface ElementUpdater extends IMinecraft {

    void update(EventUpdate e);
}
