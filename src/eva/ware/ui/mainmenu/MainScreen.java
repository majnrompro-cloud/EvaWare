package eva.ware.ui.mainmenu;

import eva.ware.utils.SoundUtil;
import eva.ware.utils.render.GifUtils;
import eva.ware.utils.shader.ShaderUtil;
import com.mojang.blaze3d.matrix.MatrixStack;

import com.mojang.blaze3d.platform.GlStateManager;
import eva.ware.Evaware;
import eva.ware.utils.client.ClientUtil;
import eva.ware.utils.client.IMinecraft;
import eva.ware.utils.client.Vec2i;
import eva.ware.utils.math.MathUtil;
import eva.ware.utils.math.StopWatch;
import eva.ware.utils.render.color.ColorUtils;
import eva.ware.utils.render.rect.DisplayUtils;
import eva.ware.utils.render.font.Fonts;
import eva.ware.utils.text.BetterText;
import eva.ware.utils.text.font.ClientFonts;
import lombok.Getter;
import net.minecraft.client.MainWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.MultiplayerScreen;
import net.minecraft.client.gui.screen.OptionsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.WorldSelectionScreen;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;


public class MainScreen extends Screen implements IMinecraft {
    public MainScreen() {
        super(ITextComponent.getTextComponentOrEmpty(""));

    }

    public final StopWatch timer = new StopWatch();
    public static float o = 0;

    private final ResourceLocation backmenu = new ResourceLocation("eva/images/backmenu.png");
    private final List<Button> buttons = new ArrayList<>();


    @Override
    public void init(Minecraft minecraft, int width, int height) {
        super.init(minecraft, width, height);
        float widthButton = 330 / 4f;
        float heightButton = 50 / 2f - 5;
        float x = ClientUtil.calc(width) / 2f - widthButton / 2f;
        float y = Math.round(ClientUtil.calc(height) / 2f + 1) - 60;
        buttons.clear();
        buttons.add(new Button(x, y, widthButton, heightButton, "singleplayer", () -> {
            mc.displayGuiScreen(new WorldSelectionScreen(this));
        }));
        y += 50 / 2f;
        buttons.add(new Button(x, y, widthButton, heightButton, "multiplayer", () -> {
            mc.displayGuiScreen(new MultiplayerScreen(this));
        }));
        y += 50 / 2f;
        buttons.add(new Button(x, y, widthButton, heightButton, "altmanager", () -> {
            mc.displayGuiScreen(Evaware.getInstance().getAltScreen());
        }));
        y += 50 / 2f;
        buttons.add(new Button(x, y, widthButton, heightButton, "options", () -> {
            mc.displayGuiScreen(new OptionsScreen(this, mc.gameSettings));
        }));
        y += 50 / 2f;
        buttons.add(new Button(x, y, widthButton, heightButton, "exit", mc::shutdownMinecraftApplet));

    }


    private final StopWatch stopWatch = new StopWatch();
    static boolean start = false;

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTicks) {
        super.render(matrixStack, mouseX, mouseY, partialTicks);

        MainWindow mainWindow = mc.getMainWindow();
        DisplayUtils.drawRoundedRect(0,0, mainWindow.getScaledWidth(), mainWindow.getScaledHeight(), 0, ColorUtils.rgb(15, 15, 15));

        float y = Math.round(ClientUtil.calc(height) / 2f - (ClientFonts.msSemiBold[22].getFontHeight())) - 60;
        mc.gameRenderer.setupOverlayRendering(2);

        for (float i=0;i<1488;i++) {
            if(timer.isReached(10)){
                o++;
                i=0;
                timer.reset();
            }
        }

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();

        ShaderUtil.MainMenuShader.attach();
        ShaderUtil.MainMenuShader.setUniform("time", o/30);
        ShaderUtil.MainMenuShader.setUniform("width", (float)mainWindow.getWidth());
        ShaderUtil.MainMenuShader.setUniform("height", (float)mainWindow.getHeight());

        DisplayUtils.drawQuads(0, 0, mainWindow.getScaledWidth(), mainWindow.getScaledHeight(), 7);

        ShaderUtil.MainMenuShader.detach();

        GlStateManager.disableBlend();
        GlStateManager.popMatrix();

        float widthRect = 330 / 4f + 10;
        float xRect = mainWindow.getScaledWidth() / 2f - widthRect / 2f;
        float heightRect = (50 / 2f - 5) * 4 + 70;

        DisplayUtils.drawShadow(mainWindow.getScaledWidth() / 2 - 4 - (ClientFonts.msSemiBold[22].getWidth("EvaWare") / 2), y + 2, ClientFonts.msSemiBold[22].getWidth("EvaWare") + 8, ClientFonts.msSemiBold[22].getFontHeight(), 12, ColorUtils.reAlphaInt(-1, 80));
        DisplayUtils.drawShadow(xRect, y - 5, widthRect, heightRect, 8, ColorUtils.rgba(31, 26, 43, 140));
        DisplayUtils.drawRoundedRect(xRect, y - 5, widthRect, heightRect, 4, ColorUtils.rgba(31, 26, 43, 140));

        ClientFonts.msSemiBold[22].drawCenteredString(matrixStack, "EvaWare", mainWindow.getScaledWidth() / 2, y + 2, -1);
        ClientFonts.msSemiBold[14].drawString(matrixStack, setMessage(), 3, mainWindow.getScaledHeight() - ClientFonts.msSemiBold[14].getFontHeight() + 1, -1);
//        ClientFonts.icon[30].drawString(matrixStack, "k", xRect + widthRect - ClientFonts.icon[30].getWidth("k") / 2, y - 5, ColorUtils.rgb(170, 170, 170));
        drawButtons(matrixStack, mouseX, mouseY, partialTicks);
        mc.gameRenderer.setupOverlayRendering();

    }

    private final BetterText gavno = new BetterText(List.of(
            " <3", " >_<", " UwU", " O_O", " OwO", " :>", " <3", " >w<", "~~"
    ), 2000);

    private String setMessage() {
        gavno.update();
        String emoji = gavno.getOutput().toString();
        String userName = ClientUtil.getUsername() + emoji;

        return ClientUtil.getGreetingMessage() + ", " + userName;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Vec2i fixed = ClientUtil.getMouse((int) mouseX, (int) mouseY);
        buttons.forEach(b -> b.click(fixed.getX(), fixed.getY(), button));
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void drawButtons(MatrixStack stack, int mX, int mY, float pt) {
        buttons.forEach(b -> b.render(stack, mX, mY, pt));
    }

    private class Button {
        @Getter
        private final float x, y, width, height;
        private String text;
        private Runnable action;
        public float animation;

        public Button(float x, float y, float width, float height, String text, Runnable action) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.text = text;
            this.action = action;
        }

        public void render(MatrixStack stack, int mouseX, int mouseY, float pt) {
            DisplayUtils.drawShadow(x, y + 2, width, height, 8, ColorUtils.rgba(35, 30, 48, 180));
            DisplayUtils.drawRoundedRect(x, y + 2, width, height, 4, ColorUtils.rgba(35, 30, 48, 180));
            int color = MathUtil.isHovered(mouseX, mouseY, x, y, width, height) ? -1 : ColorUtils.rgba(100, 100, 100, (int) (255));
            Fonts.montserrat.drawCenteredText(stack, text, x + width / 2f, y + height / 2f - 2f, color, 8f, 0.05f);
        }

        public void click(int mouseX, int mouseY, int button) {
            if (MathUtil.isHovered(mouseX, mouseY, x, y, width, height)) {
                action.run();
                SoundUtil.playSound("select.wav", .1f);
            }
        }

    }

}
