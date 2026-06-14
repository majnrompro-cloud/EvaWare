package eva.ware.ui.oldclickgui.components;

import com.mojang.blaze3d.matrix.MatrixStack;

import eva.ware.modules.api.Module;
import eva.ware.modules.settings.Setting;
import eva.ware.modules.settings.impl.*;
import eva.ware.ui.oldclickgui.components.settings.*;
import eva.ware.ui.oldclickgui.impl.Component;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.SoundUtil;
import eva.ware.utils.client.IMinecraft;
import eva.ware.utils.client.KeyStorage;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.math.Vector4i;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.Cursors;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.render.gl.Stencil;
import eva.ware.utils.render.font.Fonts;
import eva.ware.utils.text.GradientUtil;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import lombok.Getter;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.vector.Vector4f;
import net.minecraft.util.text.ITextComponent;
import org.lwjgl.glfw.GLFW;
import ru.hogoshi.Animation;
import ru.hogoshi.util.Easings;

@Getter
public class ModuleComponent extends Component implements IMinecraft {
    private final Vector4f ROUNDING_VECTOR = new Vector4f(7, 7, 7, 7);
    private final Vector4i BORDER_COLOR = new Vector4i(ColorUtils.rgb(45, 46, 53), ColorUtils.rgb(25, 26, 31), ColorUtils.rgb(45, 46, 53), ColorUtils.rgb(25, 26, 31));

    private final Module module;
    public Animation animation = new Animation();
    public Animation animationDesc = new Animation();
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

    // draw components
    public void drawComponents(MatrixStack stack, float mouseX, float mouseY) {
        if (animation.getValue() > 0) {
            if (animation.getValue() > 0.1 && components.stream().filter(Component::isVisible).count() >= 1) {
                DisplayUtils.drawRectVerticalW(getX() + 5, getY() + 20, getWidth() - 10, 0.5f, ColorUtils.rgb(42, 44, 50), ColorUtils.rgb(28, 28, 33));
            }
            Stencil.initStencilToWrite();
            DisplayUtils.drawRoundedRect(getX() + 0.5f, getY() + 0.5f, getWidth() - 1, getHeight() - 1, ROUNDING_VECTOR, ColorUtils.rgba(23, 23, 23, (int) (255 * 0.33)));
            Stencil.readStencilBuffer(1);
            float y = getY() + 20;
            for (Component component : components) {
                if (component.isVisible()) {
                    component.setX(getX());
                    component.setY(y);
                    component.setWidth(getWidth());
                    component.render(stack, mouseX, mouseY);
                    y += component.getHeight();
                }
            }
            Stencil.uninitStencilBuffer();
        }

        if (MathUtil.isHovered(mouseX, mouseY, getX(), getY(), getWidth(), 20)) {
            int size = 7;
            String text = module.getDesc();
            float moduleWidth = Fonts.montserrat.getWidth(text, size);
            float x = (float) (window.getScaledWidth() / 2) - (moduleWidth / 2);
            Fonts.montserrat.drawText(stack, text, x, 6, -1, size);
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
        int color = ColorUtils.interpolate(-1, ColorUtils.rgb(161, 164, 177), (float) module.getAnimation().getValue());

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
            } else {
                module.setBind(key);
            }
            bind = false;
        }
        super.keyPressed(key, scanCode, modifiers);
    }

    private void drawOutlinedRect(float mouseX, float mouseY, int color) {
        int i = ColorUtils.reAlphaInt(Theme.rectColor, (int) (255 * module.getAnimation().getValue()));
        int o = ColorUtils.reAlphaInt(Theme.mainRectColor, (int) (255 * module.getAnimation().getValue()));

        Stencil.initStencilToWrite();
        DisplayUtils.drawRoundedRect(getX() + 0.5f, getY() + 0.5f, getWidth() - 1, getHeight() - 1, ROUNDING_VECTOR, ColorUtils.rgba(23, 23, 23, (int) (255 * 0.33)));
        Stencil.readStencilBuffer(0);
        if (!module.isState()) {
            DisplayUtils.drawShadow(getX(), getY(), getWidth(), getHeight(), 8, i,o);
            DisplayUtils.drawRoundedRect(getX(), getY(), getWidth(), getHeight(), ROUNDING_VECTOR, BORDER_COLOR);
        } else {
            DisplayUtils.drawRoundedRect(getX(), getY(), getWidth(), getHeight(), ROUNDING_VECTOR, new Vector4i(o, o, i, i));
        }
        Stencil.uninitStencilBuffer();
        DisplayUtils.drawRoundedRect(getX(), getY(), getWidth(), getHeight(), ROUNDING_VECTOR, ColorUtils.rgba(17, 17, 17, (int) (255 * 0.33)));
        if (DisplayUtils.isInRegion(mouseX, mouseY, getPanel().getX(), getPanel().getY(), getPanel().getWidth(), getPanel().getHeight())) {
            if (MathUtil.isHovered(mouseX, mouseY, getX(), getY(), getWidth(), 20)) {
                if (!hovered) {
                    GLFW.glfwSetCursor(Minecraft.getInstance().getMainWindow().getHandle(), Cursors.HAND);
                    hovered = true;
                }
            } else {
                if (hovered) {
                    GLFW.glfwSetCursor(Minecraft.getInstance().getMainWindow().getHandle(), Cursors.ARROW);
                    hovered = false;
                }
            }
        }
    }

    private void drawText(MatrixStack stack, int color) {
        int i = ColorUtils.setAlpha(Theme.rectColor, (int) (72 * module.getAnimation().getValue()));
        int o = ColorUtils.setAlpha(Theme.mainRectColor, (int) (72 * module.getAnimation().getValue()));

        ITextComponent name = GradientUtil.gradient(module.getName());

        if (module.isState()) {
            DisplayUtils.drawShadow(getX() + 6, getY() + 6.5f, Fonts.montserrat.getWidth(module.getName(), 7) + 3, Fonts.montserrat.getHeight(7), 10, o, i);
            Fonts.montserrat.drawText(stack, name, getX() + 6, getY() + 6.5f, 7, (int) (255 * module.getAnimation().getValue()));
        } else {
            Fonts.montserrat.drawText(stack, module.getName(), getX() + 6, getY() + 6.5f, color, 7);
        }

        if (components.stream().filter(Component::isVisible).count() >= 1) {
            if (bind) {
                Fonts.montserrat.drawText(stack, module.getBind() == 0 ? "..." : KeyStorage.getReverseKey(module.getBind()), getX() + getWidth() - 6 - Fonts.montserrat.getWidth(module.getBind() == 0 ? "..." : KeyStorage.getReverseKey(module.getBind()), 6, 0.1f), getY() + Fonts.icons.getHeight(6) + 1, ColorUtils.rgb(161, 164, 177), 6, 0.1f);
            } else
                Fonts.icons.drawText(stack, !open ? "B" : "C", getX() + getWidth() - 6 - Fonts.icons.getWidth(!open ? "B" : "C", 6), getY() + Fonts.icons.getHeight(6) + 1, ColorUtils.rgb(161, 164, 177), 6);
        } else {
            if (bind) {
                Fonts.montserrat.drawText(stack, module.getBind() == 0 ? "..." : KeyStorage.getReverseKey(module.getBind()), getX() + getWidth() - 6 - Fonts.montserrat.getWidth(module.getBind() == 0 ? "..." : KeyStorage.getReverseKey(module.getBind()), 6, 0.1f), getY() + Fonts.icons.getHeight(6) + 1, ColorUtils.rgb(161, 164, 177), 6, 0.1f);
            }
        }
    }

    @Override
    public boolean canExpand() {
        return true;
    }
}
