package no.bangerfabrikken.hmnsjulekalender;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;

public final class JulCommands {
    private JulCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("jul")
            .executes(c -> CalendarService.open(c.getSource()))
            .then(Commands.literal("leave").executes(c -> CalendarService.leave(c.getSource())))
            .then(Commands.literal("hint").executes(c -> CalendarService.hint(c.getSource())))
            .then(Commands.literal("status").executes(c -> CalendarService.status(c.getSource())))
            .then(Commands.literal("hjelp").executes(c -> CalendarService.help(c.getSource())))
            .then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                .then(Commands.literal("npc")
                    .then(Commands.literal("bind")
                        .then(Commands.argument("targets", EntityArgument.entities())
                            .executes(c -> EasyNpcIntegration.bind(
                                c.getSource(), EntityArgument.getEntities(c, "targets"))))))
                .then(Commands.literal("debug")
                    .then(Commands.literal("generate").executes(c -> CalendarService.debugGenerate(c.getSource())))
                    .then(Commands.literal("locate").executes(c -> CalendarService.debugLocate(c.getSource())))
                    .then(Commands.literal("status").executes(c -> CalendarService.debugStatus(c.getSource())))
                    .then(Commands.literal("reset").executes(c -> CalendarService.debugReset(c.getSource())))
                    .then(Commands.literal("tp").then(Commands.argument("dag", IntegerArgumentType.integer(12, 24))
                        .executes(c -> CalendarService.debugTeleport(c.getSource(), IntegerArgumentType.getInteger(c, "dag"))))))));
    }
}
