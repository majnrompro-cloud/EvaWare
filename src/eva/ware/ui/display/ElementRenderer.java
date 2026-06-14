package eva.ware.ui.display;

import eva.ware.events.EventDisplay;
import eva.ware.utils.client.IMinecraft;

public interface ElementRenderer extends IMinecraft {
    void render(EventDisplay eventDisplay);
}
