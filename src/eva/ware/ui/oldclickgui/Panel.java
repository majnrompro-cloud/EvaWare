package eva.ware.ui.oldclickgui;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.matrix.MatrixStack;

import eva.ware.Evaware;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.ui.oldclickgui.components.ModuleComponent;
import eva.ware.ui.oldclickgui.impl.Component;
import eva.ware.ui.oldclickgui.impl.IBuilder;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.math.Vector4i;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.render.gl.Scissor;
import eva.ware.utils.render.font.Fonts;
import eva.ware.utils.text.font.ClientFonts;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.client.Minecraft;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector4f;

@Getter
@Setter
public class Panel implements IBuilder {

    private final Category category;
    public float x;
    public float y;
    public final float width = 120f;
    public final float height = 280f;

    private List<ModuleComponent> modules = new ArrayList<>();
    private float scroll, animatedScrool, scrollbarHeight, scrollbarY;
    private boolean draggingScrollbar = false;
    private float lastMouseY;


    public Panel(Category category) {
        this.category = category;

        for (Module module : Evaware.getInstance().getModuleManager().getModules()) {
            if (module.getCategory() == category) {
                ModuleComponent component = new ModuleComponent(module);
                component.setPanel(this);
                modules.add(component);
            }
        }

    }

    @Override
    public void render(MatrixStack stack, float mouseX, float mouseY) {
        float header = 20;
        float headerFont = 8;

        float i = 4;
        float o = 10;

        animatedScrool = MathUtil.fast(animatedScrool, scroll, o);
        scrollbarHeight = MathHelper.clamp((height - header - o) * (height - header - o) / max, o, height - header - o);
        scrollbarY = getY() + header + (-getScroll() / (max - height + header + i)) * (height - header - i - scrollbarHeight) + o;
        scrollbarHeight = MathHelper.clamp(scrollbarHeight, 18, height - header - o);
        scrollbarY = MathHelper.clamp(scrollbarY, getY() + header, getY() + height - scrollbarHeight - i);

        if (draggingScrollbar) {
            float deltaY = mouseY - lastMouseY;
            float scrollRange = max - height + header + 10;
            scroll -= deltaY * 2 * (scrollRange / (height - header - 10));
            scroll = MathHelper.clamp(scroll, -scrollRange, 0);
            lastMouseY = mouseY;
        }

        DisplayUtils.drawShadow(x, y, width, height, 8, ColorUtils.rgba(20, 20, 20, 180));
        DisplayUtils.drawRoundedRect(x, y, width, height, 8, ColorUtils.rgba(20, 20, 20, 180));

        DisplayUtils.drawShadow(x + 2.5f,y + 24, width - 5f, height - 27,8, ColorUtils.rgba(10,10,10,90));
        DisplayUtils.drawRoundedRect(x + 2.5f,y+24, width - 5f, height - 27, 6, ColorUtils.rgba(10,10,10,90));

        ClientFonts.icons_wex[30].drawString(stack, category.getIcon(), x + 5, y + 9F, ColorUtils.getColor(255, 255, 255, 255));
        Fonts.montserrat.drawCenteredText(stack, category.name(), x + width / 2f, y + header / 2f - Fonts.montserrat.getHeight(headerFont) / 2f - 1 + 3, ColorUtils.rgb(255, 255, 255), headerFont, 0.05f);

        drawComponents(stack, mouseX, mouseY);

        if (max > height - header - 10) {
            setScroll(MathHelper.clamp(getScroll(), -max + height - header - 10, 0));
            setAnimatedScrool(MathHelper.clamp(animatedScrool, -max + height - header - 10, 0));

            if (scroll >= 0) {
                setScroll(0);
                setAnimatedScrool(0);
            }
            int u = ColorUtils.rgba(90, 90, 90, 90);
            float scrollx = getX() + getWidth() - 2.5f;
            DisplayUtils.drawRoundedRect(scrollx, scrollbarY, 2.5f,
                    scrollbarHeight, new Vector4f(4, 4, 0,0), new Vector4i(u,u,u,u));
        } else {
            setScroll(0);
            setAnimatedScrool(0);
        }
    }


    float max = 0;

    public void drawComponents(MatrixStack stack, float mouseX, float mouseY) {
        float animationValue = (float) ClickGuiScreen.getAnimation().getValue() * ClickGuiScreen.scale;
        float halfAnimationValueRest = (1 - animationValue) / 2f;
        float height = getHeight();
        float testX = getX() + (getWidth() * halfAnimationValueRest);
        float testY = getY() + 25 + (height * halfAnimationValueRest);
        float testW = getWidth() * animationValue;
        float testH = height * animationValue;

        testX = testX * animationValue + ((Minecraft.getInstance().getMainWindow().getScaledWidth() - testW) *
                halfAnimationValueRest);

        Scissor.push();
        Scissor.setFromComponentCoordinates(testX, testY, testW, testH - 29);
        float offset = -1;
        float header = 25;

        if (max > height - header - 10) {
            scroll = MathHelper.clamp(scroll, -max + height - header - 10, 0);
            animatedScrool = MathHelper.clamp(animatedScrool, -max + height - header - 10, 0);
        }
        else {
            scroll = 0;
            animatedScrool = 0;
        }

        for (ModuleComponent component : modules) {
            component.setX(getX() + 5);
            component.setY(getY() + header + offset + 3f + animatedScrool);
            component.setWidth(getWidth() - 10);
            component.setHeight(20);
            component.animation.update();
            if (component.animation.getValue() > 0) {
                float componentOffset = 0;
                for (Component component2 : component.getComponents()) {
                    if (component2.isVisible())
                        componentOffset += component2.getHeight();

                }
                componentOffset *= component.animation.getValue();
                component.setHeight(component.getHeight() + componentOffset);
            }
            component.render(stack, mouseX, mouseY);
            offset += component.getHeight() + 3.5f;


        }
        max = offset;

        Scissor.unset();
        Scissor.pop();

    }

    @Override
    public void mouseClick(float mouseX, float mouseY, int button) {
        if (!DisplayUtils.isInRegion(mouseX, mouseY, x + 2.5f,y + 24, width - 5f, height - 27)) return;
        for (ModuleComponent component : modules) {
            component.mouseClick(mouseX, mouseY, button);
        }
        float scrollx = getX() + getWidth() - 3f;
//        if (button == 0 && mouseX >= scrollx && mouseX <= scrollx + 5f && mouseY >= scrollbarY && mouseY <= scrollbarY + scrollbarHeight) {
        if (button == 0 && MathUtil.isHovered(mouseX, mouseY, scrollx, scrollbarY - 1f, 3.5f, scrollbarHeight + 2)) {
            System.out.println(true);
            draggingScrollbar = true;
            lastMouseY = mouseY;
        }
    }

    @Override
    public void keyPressed(int key, int scanCode, int modifiers) {
        for (ModuleComponent component : modules) {
            component.keyPressed(key, scanCode, modifiers);
        }
    }

    @Override
    public void charTyped(char codePoint, int modifiers) {
        for (ModuleComponent component : modules) {
            component.charTyped(codePoint, modifiers);
        }
    }

    @Override
    public void mouseRelease(float mouseX, float mouseY, int button) {
        if (!DisplayUtils.isInRegion(mouseX, mouseY, x + 2.5f,y + 24, width - 5f, height - 27)) return;
        for (ModuleComponent component : modules) {
            component.mouseRelease(mouseX, mouseY, button);
        }

        if (button == 0) {
            draggingScrollbar = false;
        }
    }

}
