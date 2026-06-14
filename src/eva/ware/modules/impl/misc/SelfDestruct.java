package eva.ware.modules.impl.misc;

import net.minecraft.client.GameConfiguration;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.TextFormatting;
import net.optifine.shaders.Shaders;
import org.apache.commons.lang3.RandomStringUtils;

import eva.ware.Evaware;
import eva.ware.modules.api.Category;
import eva.ware.modules.api.Module;
import eva.ware.modules.api.ModuleRegister;
import eva.ware.utils.client.ClientUtil;
import eva.ware.utils.math.StopWatch;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.DosFileAttributeView;
import java.util.ArrayList;
import java.util.List;

@ModuleRegister(name = "SelfDestruct", category = Category.Misc)
public class SelfDestruct extends Module {

    public static boolean unhooked = false;
    public String secret = RandomStringUtils.randomAlphabetic(2);
    public StopWatch stopWatch = new StopWatch();

    @Override
    public void onEnable() {
        super.onEnable();
        process();
        print("Что бы вернуть чит напишите в чат " + TextFormatting.RED + secret);
        print("Все сообщения удалятся через 10 секунд");
        stopWatch.reset();

        new Thread(() -> {
            try {
                Thread.sleep(10000);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            mc.ingameGUI.getChatGUI().clearChatMessages(false);
            toggle();
        }).start();


        unhooked = true;

    }

    public List<Module> saved = new ArrayList<>();

    public void process() {
        for (Module module : Evaware.getInstance().getModuleManager().getModules()) {
            if (module == this) continue;
            if (module.isState()) {
                saved.add(module);
                module.setState(false, false);
            }
        }
        ClientUtil.stopRPC();
        File folder = new File(Minecraft.getInstance().gameDir, "\\saves\\files");
        hiddenFolder(folder, true);
    }

    public void hook() {
        for (Module module : saved) {
            if (module == this) continue;
            if (!module.isState()) {
                module.setState(true, false);
            }
        }
        File folder = new File(Minecraft.getInstance().gameDir, "\\saves\\files");
        hiddenFolder(folder, false);
        ClientUtil.startRPC();
        unhooked = false;
    }

    private void hiddenFolder(File folder, boolean hide) {
        if (folder.exists()) {
            try {
                Path folderPathObj = folder.toPath();
                DosFileAttributeView attributes = Files.getFileAttributeView(folderPathObj, DosFileAttributeView.class);
                attributes.setHidden(true);
            } catch (IOException e) {
                System.out.println("Не удалось скрыть папку: " + e.getMessage());
            }
        }
    }
}
