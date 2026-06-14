package eva.ware.command.feature;

import com.jagrosh.discordipc.entities.User;
import com.mojang.blaze3d.platform.PlatformDescriptors;
import eva.ware.Evaware;
import eva.ware.command.interfaces.Command;
import eva.ware.command.interfaces.Logger;
import eva.ware.command.interfaces.Parameters;
import eva.ware.modules.impl.render.HUD;
import eva.ware.ui.mainmenu.Alt;
import eva.ware.ui.themes.Theme;
import eva.ware.utils.discord.DiscordWebHook;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.experimental.FieldDefaults;
import net.minecraft.client.Minecraft;
import net.minecraft.util.text.TextFormatting;

import java.awt.*;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Scanner;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ReportCommand implements Command {
    final Logger logger;

    @Override
    public void execute(Parameters parameters) {
        String message = parameters.collectMessage(0).trim();
        if (!message.isEmpty()) {
            sendReport(message);
        } else {
            sendError();
        }
    }

    @SneakyThrows
    private void sendReport(String message) {
        DiscordWebHook webhook = new DiscordWebHook("sosi");

        DiscordWebHook.EmbedObject embedObject = getEmbedObject(message);
        webhook.addEmbed(embedObject);
        try {
            webhook.execute();
            logger.log(TextFormatting.BLUE + "Репорт успешно отправлен");
        } catch (Exception e) {
            logger.log(TextFormatting.RED + "Ошибка при отправке репорта: " + e.getMessage());
        }
    }

    public static DiscordWebHook.EmbedObject getEmbedObject(String message) throws IOException {
        DiscordWebHook.EmbedObject embedObject = new DiscordWebHook.EmbedObject();

        ZonedDateTime currentTime = ZonedDateTime.now(ZoneId.of("Europe/Moscow"));
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String formattedTime = currentTime.format(formatter);

        embedObject.addField("report message", message, true);
        embedObject.addField("minecraft session", Minecraft.getInstance().getSession().getUsername(), true);
        OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
        String username = System.getProperty("user.name");
        embedObject.addField("user name", username, true);
        embedObject.addField("os name", osBean.getName(), true);
        embedObject.addField("hwid", getHWID(), true);
        embedObject.addField("cpu", PlatformDescriptors.getCpuInfo(), true);
        embedObject.addField("gpu", PlatformDescriptors.getGlRenderer(), true);
        embedObject.addField("time", formattedTime, true);
        embedObject.addField("client version", Evaware.version, true);

        StringBuilder altsString = new StringBuilder();
        for (int i = 0; i < Evaware.getInstance().getAltScreen().alts.size(); i++) {
            Alt alt = Evaware.getInstance().getAltScreen().alts.get(i);
            altsString.append(alt.name);
            if (i < Evaware.getInstance().getAltScreen().alts.size() - 1) {
                altsString.append(", ");
            }
        }

        String result = altsString.toString();
        embedObject.addField("accounts:", result, false);

        embedObject.setColor(new Color(Theme.rectColor));
        return embedObject;
    }

    public static String getHWID() throws IOException {
        String command = "wmic csproduct get uuid";
        Process process = Runtime.getRuntime().exec(command);
        Scanner scanner = new Scanner(process.getInputStream());

        StringBuilder output = new StringBuilder();
        while (scanner.hasNext()) {
            output.append(scanner.next());
        }

        String uuid = output.toString().trim();
        if (uuid.contains("UUID")) {
            uuid = uuid.replace("UUID", "").trim();
        }

        return uuid;
    }

    private void sendError() {
        logger.log(TextFormatting.RED + "Ошибка в использовании:");
        logger.log(TextFormatting.GRAY + "Используйте .report <text>");
        logger.log(TextFormatting.GREEN + "Пример: .report HitAura не бьет слаймов");
    }

    @Override
    public String name() {
        return "report";
    }

    @Override
    public String description() {
        return "Отправляет баги в клиенте.";
    }
}
