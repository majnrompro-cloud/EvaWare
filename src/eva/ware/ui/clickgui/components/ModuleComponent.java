package eva.ware.ui.clickgui.components;

import com.mojang.blaze3d.matrix.MatrixStack;
import eva.ware.modules.api.Module;
import eva.ware.modules.settings.Setting;
import eva.ware.modules.settings.impl.*;
import eva.ware.ui.clickgui.Panel;
import eva.ware.ui.clickgui.components.builder.Component;
import eva.ware.ui.clickgui.components.settings.*;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.SoundUtil;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.math.Vector4i;
import eva.ware.utils.render.Cursors;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.font.Fonts;
import eva.ware.utils.render.gl.Stencil;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.text.BetterText;
import eva.ware.utils.text.font.ClientFonts;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.vector.Vector4f;
import org.lwjgl.glfw.GLFW;
import ru.hogoshi.Animation;
import ru.hogoshi.util.Easings;
import eva.ware.utils.client.KeyStorage;

import java.util.List;

@Getter
public class ModuleComponent extends Component {
    private final Vector4f ROUNDING_VECTOR = new Vector4f(5, 5, 5, 5);
    private final Vector4i BORDER_COLOR = new Vector4i(ColorUtils.rgb(45, 46, 53), ColorUtils.rgb(25, 26, 31), ColorUtils.rgb(45, 46, 53), ColorUtils.rgb(25, 26, 31));
    private final Module module;
    protected Panel panel;

    public Animation animation = new Animation();
    public boolean open;
    private boolean bind;

    private final ObjectArrayList<Component> components = new ObjectArrayList<>();

    public ModuleComponent(Module module) {
        this.module = module;
        for (Setting<?> setting : module.getSettings()) {
            if (setting instanceof BooleanSetting bool) {
                components.add(new BooleanComponent(bool));
            }
            if (setting instanceof SliderSetting slider) {
                components.add(new SliderComponent(slider));
            }
            if (setting instanceof BindSetting bind) {
                components.add(new BindComponent(bind));
            }
            if (setting instanceof ModeSetting mode) {
                components.add(new ModeComponent(mode));
            }
            if (setting instanceof ModeListSetting mode) {
                components.add(new MultiBoxComponent(mode));
            }
            if (setting instanceof StringSetting string) {
                components.add(new StringComponent(string));
            }
            if (setting instanceof ColorSetting color) {
                components.add(new ColorComponent(color));
            }


        }
        animation = animation.animate(open ? 1 : 0, 0.3);
    }

    public void drawComponents(MatrixStack stack, float mouseX, float mouseY) {
        if (animation.getValue() > 0) {
            if (animation.getValue() > 0.1 && components.stream().filter(Component::isVisible).count() >= 1) {
                DisplayUtils.drawRectVerticalW(getX() + 5, getY() + 18, getWidth() - 10, 0.5f, Theme.rectColor, Theme.rectColor);
            }
            Stencil.initStencilToWrite();
            DisplayUtils.drawRoundedRect(getX() + 0.5f, getY() + 0.5f, getWidth() - 1, getHeight() - 1, ROUNDING_VECTOR, ColorUtils.rgba(23, 23, 23, (int) (255 * 0.33)));
            Stencil.readStencilBuffer(1);
            float y = getY() + 20;
            for (Component component : components) {
                if (component.isVisible()){
                    component.setX(getX());
                    component.setY(y);
                    component.setWidth(getWidth());
                    component.render(stack, mouseX, mouseY );
                    y += component.getHeight();
                }
            }
            Stencil.uninitStencilBuffer();

        }
    }

    @Override
    public void mouseRelease(float mouseX, float mouseY, int mouse) {
        // TODO Auto-generated method stub

        for (Component component : components) {
            component.mouseRelease(mouseX, mouseY, mouse);
        }

        super.mouseRelease(mouseX, mouseY, mouse);
    }

    private boolean hovered = false;

    @Override
    public void render(MatrixStack stack, float mouseX, float mouseY) {
        int color = ColorUtils.interpolate(Theme.textColor, ColorUtils.rgb(161, 164, 177), (float) module.getAnimation().getValue());

        module.getAnimation().update();
        super.render(stack, mouseX, mouseY);

        drawOutlinedRect(mouseX, mouseY, color);
        drawText(stack, color);
        drawComponents(stack, mouseX, mouseY);

    }

    @Override
    public void mouseClick(float mouseX, float mouseY, int button) {
        if (isHovered(mouseX, mouseY, 20)) {
            if (button == 0) module.toggle();
            if (button == 1) {
                if (!module.getSettings().isEmpty()) {
                    open = !open;
                    SoundUtil.playSound(open ? "moduleopen.wav" : "moduleclose.wav");
                    animation = animation.animate(open ? 1 : 0, open ? 0.2 : 0.1, Easings.CIRC_OUT);
                }
            }
            if (button == 2) {
                bind = !bind;
            }
        }
        if (isHovered(mouseX, mouseY)) {
            if (open) {
                for (Component component : components) {
                    if (component.isVisible()) component.mouseClick(mouseX, mouseY, button);
                }
            }
        }
        super.mouseClick(mouseX, mouseY, button);
    }

    @Override
    public void charTyped(char codePoint, int modifiers) {
        for (Component component : components) {
            if (component.isVisible()) component.charTyped(codePoint, modifiers);
        }
        super.charTyped(codePoint, modifiers);
    }

    @Override
    public void keyPressed(int key, int scanCode, int modifiers) {
        for (Component component : components) {
            if (component.isVisible()) component.keyPressed(key, scanCode, modifiers);
        }
        if (bind) {
            if (key == GLFW.GLFW_KEY_DELETE) {
                module.setBind(0);
            } else module.setBind(key);
            bind = false;
        }
        super.keyPressed(key, scanCode, modifiers);
    }


    private void drawOutlinedRect(float mouseX, float mouseY, int color) {
        int alpha = (int) (20 * module.getAnimation().getValue());
        int i = module.isState() ? ColorUtils.setAlpha(Theme.rectColor, alpha) : ColorUtils.setAlpha(Theme.mainRectColor, 25);
        DisplayUtils.drawRoundedRect(getX() + 0.7f, getY() + 1 , getWidth() - 2f, getHeight() - 2f, 2, i);
        if (MathUtil.isHovered(mouseX, mouseY, getX(), getY(), getWidth(), 20.0F)) {
            if (!this.hovered) {
                GLFW.glfwSetCursor(Minecraft.getInstance().getMainWindow().getHandle(), Cursors.HAND);
                this.hovered = true;
            }
        } else if (this.hovered) {
            GLFW.glfwSetCursor(Minecraft.getInstance().getMainWindow().getHandle(), Cursors.ARROW);
            this.hovered = false;
        }
    }

    private final BetterText gavno = new BetterText(List.of(
            "...", "...", "..."
    ), 100);

    private void drawText(MatrixStack stack, int color) {
        gavno.update();
        int i = ColorUtils.interpolate(Theme.rectColor, Theme.mainRectColor, (float) module.getAnimation().getValue());
        float fontWidth = ClientFonts.msMedium[17].getWidth(module.getName());
        if (!bind) {
            DisplayUtils.drawShadow((getX() + getWidth() / 2f) - (fontWidth / 2), getY() + 6F, Fonts.montserrat.getWidth(module.getName(), 7.0F) + 3.0F, Fonts.montserrat.getHeight(7.0F), 10, ColorUtils.setAlpha(color, (int)(72.0D * this.module.getAnimation().getValue())));
        }
        ClientFonts.msMedium[17].drawCenteredString(stack, !bind ? module.getName() : "",  (int)( getX() + getWidth() / 2f), getY() + 7.5F, color);

        if (this.components.stream().filter(Component::isVisible).count() >= 1L) {
            if (bind) {
                Fonts.montserrat.drawCenteredText(stack, (module.getBind() == 0) ? "Bind" + gavno.getOutput().toString() : KeyStorage.getReverseKey(module.getBind()), getX() + getWidth() / 2f, getY() + 7.5F, ColorUtils.rgb(161, 164, 177), 6.0F, 0.1F);
            } else {
                DisplayUtils.drawShadowCircle(getX() + getWidth() - 6, getY() + 10, 3, i);
                DisplayUtils.drawCircle(getX() + getWidth() - 6, getY() + 10 + 0.5f, 1.5f, i);
            }
        } else if (bind) {
            Fonts.montserrat.drawCenteredText(stack, (module.getBind() == 0) ? "Bind" + gavno.getOutput().toString() : KeyStorage.getReverseKey(module.getBind()), getX() + getWidth() / 2f, getY() + 7.5F, ColorUtils.rgb(161, 164, 177), 6.0F, 0.1F);
        }
    }
}