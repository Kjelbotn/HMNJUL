package no.bangerfabrikken.hmnsjulekalender;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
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
            .then(Commands.literal("teori")
                .executes(c -> MysteryService.showTheory(c.getSource()))
                .then(Commands.argument("mistenkt", StringArgumentType.word())
                    .executes(c -> MysteryService.submitTheory(c.getSource(),
                        StringArgumentType.getString(c, "mistenkt")))))
            .then(Commands.literal("bevis")
                .executes(c -> MysteryService.listEvidence(c.getSource()))
                .then(Commands.argument("id", StringArgumentType.word())
                    .executes(c -> MysteryService.showEvidence(c.getSource(),
                        StringArgumentType.getString(c, "id")))))
            .then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                .then(Commands.literal("npc")
                    .then(Commands.literal("bind")
                        .then(Commands.argument("targets", EntityArgument.entities())
                            .executes(c -> EasyNpcIntegration.bind(
                                c.getSource(), EntityArgument.getEntities(c, "targets"))))))
                .then(Commands.literal("evidence")
                    .then(Commands.literal("list").executes(c -> MysteryService.adminEvidenceList(c.getSource())))
                    .then(Commands.literal("place")
                        .then(Commands.argument("id", StringArgumentType.word())
                            .executes(c -> MysteryService.adminPlaceEvidence(c.getSource(),
                                StringArgumentType.getString(c, "id")))))
                    .then(Commands.literal("remove")
                        .then(Commands.argument("id", StringArgumentType.word())
                            .executes(c -> MysteryService.adminRemoveEvidence(c.getSource(),
                                StringArgumentType.getString(c, "id"))))))
                .then(Commands.literal("fasit")
                    .executes(c -> MysteryService.adminRevealStatus(c.getSource()))
                    .then(Commands.literal("set")
                        .then(Commands.argument("morder", StringArgumentType.word())
                            .then(Commands.argument("forklaring", StringArgumentType.greedyString())
                                .executes(c -> MysteryService.configureFinale(c.getSource(),
                                    StringArgumentType.getString(c, "morder"),
                                    StringArgumentType.getString(c, "forklaring"))))))));
    }
}
