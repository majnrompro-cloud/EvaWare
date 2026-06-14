package eva.ware.command.feature;

import eva.ware.command.api.CommandException;
import eva.ware.command.api.PrefixImpl;
import eva.ware.command.interfaces.*;
import eva.ware.config.PrefixStorage;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import net.minecraft.util.text.TextFormatting;

import java.util.Collections;
import java.util.List;

@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PrefixCommand implements Command, CommandWithAdvice {

    final Prefix prefix;
    final Logger logger;

    @Override
    public void execute(Parameters parameters) {
        String commandType = parameters.asString(0).orElse("");

        switch (commandType) {
            case "set" -> setPrefix(parameters, logger);
        }
    }

    public void setPrefix(Parameters parameters, Logger logger) {
        String prefixSymbol = parameters.asString(1).orElseThrow(() -> new CommandException(TextFormatting.RED + "Укажите префикс!"));
        PrefixImpl prefixSet = new PrefixImpl();
        prefixSet.set(prefixSymbol);
        PrefixStorage.updatePrefix(prefixSymbol);
        logger.log(TextFormatting.GREEN + "Успешно поставлен префикс: " + TextFormatting.RED + prefixSymbol);
    }

    @Override
    public String name() {
        return "prefix";
    }

    @Override
    public String description() {
        return "Устанавливает кастомный префикс комманд.";
    }

    @Override
    public List<String> adviceMessage() {
        String commandPrefix = prefix.get();
        return List.of(commandPrefix + "prefix set <prefix>",
                "Пример: " + TextFormatting.RED + commandPrefix + "prefix set @"
        );
    }
}
