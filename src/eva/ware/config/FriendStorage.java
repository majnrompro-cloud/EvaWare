package eva.ware.config;

import eva.ware.utils.SoundUtil;
import lombok.Getter;
import lombok.SneakyThrows;
import lombok.experimental.UtilityClass;

import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

import eva.ware.utils.client.IMinecraft;

import static java.io.File.separator;

@UtilityClass
public class FriendStorage implements IMinecraft {

    @Getter
    private int color = new Color(128, 255, 128).getRGB();

    @Getter
    private final Set<String> friends = new HashSet<>();
    private final File file = new File(mc.gameDir, separator + "saves" + separator + "files" + separator + "other" + separator + "friends.cfg");

    @SneakyThrows
    public void load() {
        if (file.exists()) {
            friends.addAll(Files.readAllLines(file.toPath()));
        } else {
            file.createNewFile();
        }
    }

    public void add(String name) {
        friends.add(name);
        SoundUtil.playSound("friendadd.wav");
        save();
    }

    public void remove(String name) {
        friends.remove(name);
        SoundUtil.playSound("friendremove.wav");
        save();
    }

    public void clear() {
        friends.clear();
        SoundUtil.playSound("friendremove.wav");
        save();
    }

    public boolean isFriend(String name) {
        return friends.contains(name);
    }

    @SneakyThrows
    private void save() {
        Files.write(file.toPath(), friends);
    }
}
