package eva.ware.ui.oldclickgui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import eva.ware.Evaware;
import eva.ware.modules.impl.render.ClickGui;
import eva.ware.utils.SoundUtil;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.gl.Scissor;
import eva.ware.utils.render.rect.DisplayUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.platform.GlStateManager;

import eva.ware.modules.api.Category;
import eva.ware.utils.client.ClientUtil;
import eva.ware.utils.client.IMinecraft;
import eva.ware.utils.client.Vec2i;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.render.*;
import lombok.Getter;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.ITextComponent;
import ru.hogoshi.Animation;
import ru.hogoshi.util.Easings;

public class ClickGuiScreen extends Screen implements IMinecraft {
    private final List<Panel> panels = new ArrayList<>();
    @Getter
    private static Animation animation = new Animation();
    private double mouseX;
    private double mouseY;
    private double delta;

    public ClickGuiScreen(ITextComponent titleIn) {
        super(titleIn);
        for (Category category : Category.values()) {
            panels.add(new Panel(category));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        SoundUtil.playSound("guiopen.wav");
        animation = animation.animate(1, 0.25f, Easings.EXPO_OUT);
        super.init();
    }

    public static float scale = 1.0f;

    @Override
    public void closeScreen() {
        SoundUtil.playSound("guiclose.wav");
        super.closeScreen();
        GLFW.glfwSetCursor(Minecraft.getInstance().getMainWindow().getHandle(), Cursors.ARROW);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        // TODO Auto-generated method stub
        Vec2i fixMouse = adjustMouseCoordinates((int) mouseX, (int) mouseY);

        Vec2i fix = ClientUtil.getMouse(fixMouse.getX(), fixMouse.getY());
        mouseX = fix.getX();
        mouseY = fix.getY();

        for (Panel panel : panels) {
            if (MathUtil.isHovered((float) mouseX, (float) mouseY, panel.getX(), panel.getY(), panel.getWidth(), panel.getHeight()))
                panel.setScroll((float) (panel.getScroll() + (delta * 20)));
        }
//        SoundUtil.playSound("scroll.wav");

        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        for (Panel panel : panels) {
            panel.charTyped(codePoint, modifiers);
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        animation.update();
        mc.gameRenderer.setupOverlayRendering(2);

        if (animation.getValue() < 0.1) {
            closeScreen();
        }

        final float off = 10;
        float width = panels.size() * (105 + off);

        updateScaleBasedOnScreenWidth();

        int windowHeight = (int) scaled().y;
        int windowWidth = (int) scaled().x;

        Vec2i fixMouse = adjustMouseCoordinates(mouseX, mouseY);
        Vec2i fix = ClientUtil.getMouse(fixMouse.getX(), fixMouse.getY());
        ClickGui clickGui = Evaware.getInstance().getModuleManager().getClickGui();

        mouseX = fix.getX();
        mouseY = fix.getY();

        if (clickGui.background.get()) {
            DisplayUtils.drawContrast(1 - (float) (animation.getValue() / 3f) * 0.7f);
            DisplayUtils.drawWhite((float) animation.getValue() * 0.7f);
        }

        if (clickGui.blur.get()) {
            KawaseBlur.blur.updateBlur(clickGui.blurPower.get() - 1, clickGui.blurPower.get().intValue());
            KawaseBlur.blur.BLURRED.draw();
        }

        if (clickGui.images.get()) {
            GifUtils gifUtils = new GifUtils();
            String image = clickGui.imageType.get().toLowerCase();
            String path = "eva/images/gui/";
            int totalFrames = 0;
            int frameDelay = 0;
            boolean fromZero = false;

            if (clickGui.imageType.is("Miku")) {
                totalFrames = 9;
                frameDelay = 40;
            } else if (clickGui.imageType.is("Novoura")) {
                totalFrames = 4;
                frameDelay = 80;
            }

            if (Arrays.asList("Miku", "Novoura").contains(clickGui.imageType.get())) {
                int i = gifUtils.getFrame(totalFrames, frameDelay, fromZero);
                path = "eva/images/gif/" + clickGui.imageType.get().toLowerCase() + "/frame_" + i;
                image = "";
            }

            int size = (int) (512f / 2);
            float x1 = (float) (windowWidth - size);
            float x2 = windowWidth;
            float y1 = windowHeight - size;
            float y2 = windowHeight;
            DisplayUtils.drawImage(new ResourceLocation(path + image + ".png"), x1, y1, x2 - x1, y2 - y1, ColorUtils.reAlphaInt(-1, (int) (255 * (animation.getValue()))));
        }


        GlStateManager.pushMatrix();
        GlStateManager.translatef(windowWidth / 2f, windowHeight / 2f, 0);
        GlStateManager.scaled(animation.getValue(), animation.getValue(), 1);
        GlStateManager.scaled(scale, scale, 1);
        GlStateManager.translatef(-windowWidth / 2f, -windowHeight / 2f, 0);

        for (Panel panel : panels) {
            panel.setY((windowHeight / 2f - 280 / 2f));
            panel.setX((windowWidth / 2f) - (width / 2f) + panel.getCategory().ordinal() * (120 + off) + off / 2f - 30);
            float animationValue = (float) animation.getValue() * scale;
            float halfAnimationValueRest = (1 - animationValue) / 2f;

            float testX = panel.getX() + (panel.getWidth() * halfAnimationValueRest);
            float testY = panel.getY() + (panel.getHeight() * halfAnimationValueRest);
            float testW = panel.getWidth() * animationValue;
            float testH = panel.getHeight() * animationValue;

            testX = testX * animationValue + ((windowWidth - testW) * halfAnimationValueRest);

            Scissor.push();
            Scissor.setFromComponentCoordinates(testX - 10, testY - 10, testW + 20, testH + 20);
            panel.render(matrixStack, mouseX, mouseY);
            Scissor.unset();
            Scissor.pop();
        }
        GlStateManager.popMatrix();
        mc.gameRenderer.setupOverlayRendering();

    }

    private void updateScaleBasedOnScreenWidth() {
        final float PANEL_WIDTH = 105;
        final float MARGIN = 10;
        final float MIN_SCALE = 0.5f;

        float totalPanelWidth = panels.size() * (PANEL_WIDTH + MARGIN);
        float screenWidth = mc.getMainWindow().getScaledWidth();

        if (totalPanelWidth >= screenWidth) {
            scale = screenWidth / totalPanelWidth;
            scale = MathHelper.clamp(scale, MIN_SCALE, 1.0f);
        } else {
            scale = 1f;
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        for (Panel panel : panels) {
            panel.keyPressed(keyCode, scanCode, modifiers);
        }
        // TODO Auto-generated method stub
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            animation = animation.animate(0, 0.2f, Easings.EXPO_OUT);
            return false;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private Vec2i adjustMouseCoordinates(int mouseX, int mouseY) {
        int windowWidth = mc.getMainWindow().getScaledWidth();
        int windowHeight = mc.getMainWindow().getScaledHeight();

        float adjustedMouseX = (mouseX - windowWidth / 2f) / scale + windowWidth / 2f;
        float adjustedMouseY = (mouseY - windowHeight / 2f) / scale + windowHeight / 2f;

        return new Vec2i((int) adjustedMouseX, (int) adjustedMouseY);
    }

    private double pathX(float mouseX, float scale) {
        if (scale == 1) return mouseX;
        int windowWidth = mc.getMainWindow().scaledWidth();
        int windowHeight = mc.getMainWindow().scaledHeight();
        mouseX /= (scale);
        mouseX -= (windowWidth / 2f) - (windowWidth / 2f) * (scale);
        return mouseX;
    }

    private double pathY(float mouseY, float scale) {
        if (scale == 1) return mouseY;
        int windowWidth = mc.getMainWindow().scaledWidth();
        int windowHeight = mc.getMainWindow().scaledHeight();
        mouseY /= scale;
        mouseY -= (windowHeight / 2f) - (windowHeight / 2f) * (scale);
        return mouseY;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {

        Vec2i fixMouse = adjustMouseCoordinates((int) mouseX, (int) mouseY);

        Vec2i fix = ClientUtil.getMouse(fixMouse.getX(), fixMouse.getY());
        mouseX = fix.getX();
        mouseY = fix.getY();

        for (Panel panel : panels) {
            panel.mouseClick((float) mouseX, (float) mouseY, button);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        // TODO Auto-generated method stub
        Vec2i fixMouse = adjustMouseCoordinates((int) mouseX, (int) mouseY);

        Vec2i fix = ClientUtil.getMouse(fixMouse.getX(), fixMouse.getY());
        mouseX = fix.getX();
        mouseY = fix.getY();
        for (Panel panel : panels) {
            panel.mouseRelease((float) mouseX, (float) mouseY, button);
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

}
