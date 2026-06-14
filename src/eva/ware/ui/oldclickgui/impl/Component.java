package eva.ware.ui.oldclickgui.impl;

import eva.ware.ui.oldclickgui.Panel;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class Component implements IBuilder {

    private float x, y, width, height;
    private Panel panel;

    public boolean isHovered(float mouseX, float mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    public boolean isHovered(float mouseX, float mouseY, float height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    public boolean isVisible() {
        return true;
    }

    public abstract boolean canExpand();
}
