package ru.mrbrein.orescanner.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import ru.mrbrein.orescanner.client.OreScannerClient;

public final class CommandReloadOres extends CommandBase {
    private final OreScannerClient scanner;

    public CommandReloadOres(OreScannerClient scanner) {
        this.scanner = scanner;
    }

    @Override
    public String getName() {
        return "orescanner";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/orescanner reload";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length != 1 || !"reload".equalsIgnoreCase(args[0])) {
            throw new CommandException(getUsage(sender));
        }

        int count = scanner.reloadOres();
        sender.sendMessage(new TextComponentString("Ore Scanner: загружено записей руд: " + count));
    }
}
