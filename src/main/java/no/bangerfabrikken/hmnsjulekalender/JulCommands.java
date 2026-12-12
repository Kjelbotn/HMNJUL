package no.bangerfabrikken.hmnsjulekalender;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;

public final class JulCommands {
    private JulCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("jul")
            .executes(c -> MysteryService.open(c.getSource()))
            .then(Commands.literal("leave").executes(c -> MysteryService.leave(c.getSource())))
            .then(Commands.literal("status").executes(c -> MysteryService.status(c.getSource())))
            .then(Commands.literal("hjelp").executes(c -> MysteryService.help(c.getSource())))
            .then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                .then(Commands.literal("npc")
                    .then(Commands.literal("bind")
                        .then(Commands.argument("targets", EntityArgument.entities())
                            .executes(c -> EasyNpcIntegration.bind(
                                c.getSource(), EntityArgument.getEntities(c, "targets"))))))
                .then(Commands.literal("fasit")
                    .executes(c -> MysteryService.adminRevealStatus(c.getSource())))));
    }
}
