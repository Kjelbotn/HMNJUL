package no.bangerfabrikken.hmnsjulekalender;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;

public final class JulCommands {
    private JulCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        var root = Commands.literal("jul")
            .executes(c -> MysteryService.open(c.getSource()))
            .then(Commands.literal("leave").executes(c -> MysteryService.leave(c.getSource())))
            .then(Commands.literal("status").executes(c -> MysteryService.status(c.getSource())))
            .then(Commands.literal("luke").executes(c -> MysteryService.showEpisode(c.getSource())))
            .then(Commands.literal("koordinater").executes(c -> MysteryService.showNextCoordinates(c.getSource())))
            .then(Commands.literal("tips").executes(c -> MysteryService.tips(c.getSource())))
            .then(Commands.literal("samtaler")
                .executes(c -> MysteryService.showConversationLog(c.getSource()))
                .then(Commands.argument("side", IntegerArgumentType.integer(1, 4))
                    .executes(c -> MysteryService.showConversationLog(
                        c.getSource(), IntegerArgumentType.getInteger(c, "side")))))
            .then(Commands.literal("back").executes(c -> ArenaTravelService.back(c.getSource())))
            .then(Commands.literal("bp")
                .then(Commands.literal("classic").executes(c -> ArenaTravelService.travel(c.getSource(), "classic")))
                .then(Commands.literal("xmas").executes(c -> ArenaTravelService.travel(c.getSource(), "xmas"))))
            .then(Commands.literal("sak")
                .executes(c -> MysteryService.showCaseSummary(c.getSource()))
                .then(Commands.literal("velg")
                    .then(Commands.argument("kobling", StringArgumentType.word())
                        .then(Commands.argument("valg", StringArgumentType.word())
                            .executes(c -> MysteryService.answerDeduction(
                                c.getSource(),
                                StringArgumentType.getString(c, "kobling"),
                                StringArgumentType.getString(c, "valg")))))))
            .then(Commands.literal("hjelp").executes(c -> MysteryService.help(c.getSource())));

        var theory = Commands.literal("teori")
            .executes(c -> MysteryService.showTheory(c.getSource()))
            .then(Commands.argument("mistenkt", StringArgumentType.word())
                .then(Commands.argument("begrunnelse", StringArgumentType.greedyString())
                    .executes(c -> MysteryService.submitTheory(
                        c.getSource(),
                        StringArgumentType.getString(c, "mistenkt"),
                        StringArgumentType.getString(c, "begrunnelse")))));
        root.then(theory);

        var evidence = Commands.literal("bevis")
            .executes(c -> MysteryService.listEvidence(c.getSource()))
            .then(Commands.argument("id", StringArgumentType.word())
                .executes(c -> MysteryService.showEvidence(c.getSource(),
                    StringArgumentType.getString(c, "id"))));
        root.then(evidence);

        var npc = Commands.literal("npc")
            .then(Commands.literal("bind-prop")
                .then(Commands.argument("targets", EntityArgument.entities())
                    .executes(c -> EasyNpcIntegration.bindProps(
                        c.getSource(), EntityArgument.getEntities(c, "targets")))))
            .then(Commands.literal("bind-nearest")
                .executes(c -> EasyNpcIntegration.bindNearest(c.getSource())))
            .then(Commands.literal("bind")
                .then(Commands.argument("targets", EntityArgument.entities())
                    .executes(c -> EasyNpcIntegration.bind(
                        c.getSource(), EntityArgument.getEntities(c, "targets")))))
            .then(Commands.literal("waypoint")
                .then(Commands.argument("scene", StringArgumentType.word())
                    .executes(c -> NPCSceneService.setWaypoint(
                        c.getSource(), StringArgumentType.getString(c, "scene")))))
            .then(Commands.literal("waypoints")
                .executes(c -> NPCSceneService.listWaypoints(c.getSource())));

        var path = Commands.literal("path")
            .then(Commands.literal("start")
                .then(Commands.argument("scene", StringArgumentType.word())
                    .executes(c -> NPCSceneService.beginPath(c.getSource(),
                        StringArgumentType.getString(c, "scene")))))
            .then(Commands.literal("add")
                .then(Commands.argument("scene", StringArgumentType.word())
                    .executes(c -> NPCSceneService.addPathPoint(c.getSource(),
                        StringArgumentType.getString(c, "scene")))))
            .then(Commands.literal("stop")
                .then(Commands.argument("scene", StringArgumentType.word())
                    .then(Commands.argument("punkt", IntegerArgumentType.integer(1, 10))
                        .then(Commands.argument("instruksjon", StringArgumentType.greedyString())
                            .executes(c -> NPCSceneService.setStop(c.getSource(),
                                StringArgumentType.getString(c, "scene"),
                                IntegerArgumentType.getInteger(c, "punkt"),
                                StringArgumentType.getString(c, "instruksjon")))))))
            .then(Commands.literal("remove")
                .then(Commands.argument("scene", StringArgumentType.word())
                    .then(Commands.argument("punkt", IntegerArgumentType.integer(1, 10))
                        .executes(c -> NPCSceneService.removePathPoint(c.getSource(),
                            StringArgumentType.getString(c, "scene"),
                            IntegerArgumentType.getInteger(c, "punkt"))))))
            .then(Commands.literal("list")
                .then(Commands.argument("scene", StringArgumentType.word())
                    .executes(c -> NPCSceneService.listPath(c.getSource(),
                        StringArgumentType.getString(c, "scene")))))
            .then(Commands.literal("clear")
                .then(Commands.argument("scene", StringArgumentType.word())
                    .executes(c -> NPCSceneService.clearPath(c.getSource(),
                        StringArgumentType.getString(c, "scene")))));
        npc.then(path);

        var adminEvidence = Commands.literal("evidence")
            .then(Commands.literal("list").executes(c -> MysteryService.adminEvidenceList(c.getSource())))
            .then(Commands.literal("place")
                .then(Commands.argument("id", StringArgumentType.word())
                    .executes(c -> MysteryService.adminPlaceEvidence(c.getSource(),
                        StringArgumentType.getString(c, "id")))
                    .then(Commands.argument("mode", StringArgumentType.word())
                        .executes(c -> MysteryService.adminPlaceEvidence(
                            c.getSource(),
                            StringArgumentType.getString(c, "id"),
                            StringArgumentType.getString(c, "mode"))))))
            .then(Commands.literal("remove")
                .then(Commands.argument("id", StringArgumentType.word())
                    .executes(c -> MysteryService.adminRemoveEvidence(c.getSource(),
                        StringArgumentType.getString(c, "id")))));

        var props = Commands.literal("prop")
            .then(Commands.literal("add").executes(c -> MysteryPropService.add(c.getSource())))
            .then(Commands.literal("remove").executes(c -> MysteryPropService.remove(c.getSource())))
            .then(Commands.literal("list").executes(c -> MysteryPropService.list(c.getSource())));

        var doors = Commands.literal("door")
            .then(Commands.literal("add").executes(c -> MysteryService.adminMysteryDoor(c.getSource(), true)))
            .then(Commands.literal("remove").executes(c -> MysteryService.adminMysteryDoor(c.getSource(), false)))
            .then(Commands.literal("list").executes(c -> MysteryService.adminMysteryDoorList(c.getSource())));

        var reset = Commands.literal("reset")
            .then(Commands.argument("player", EntityArgument.player())
                .executes(c -> MysteryService.adminResetPlayer(
                    c.getSource(), EntityArgument.getPlayer(c, "player"))));

        var finale = Commands.literal("fasit")
            .executes(c -> MysteryService.adminFinaleStatus(c.getSource()))
            .then(Commands.literal("reveal")
                .executes(c -> MysteryService.adminRevealStatus(c.getSource())))
            .then(Commands.literal("set")
                .then(Commands.argument("morder", StringArgumentType.word())
                    .then(Commands.argument("forklaring", StringArgumentType.greedyString())
                        .executes(c -> MysteryService.configureFinale(c.getSource(),
                            StringArgumentType.getString(c, "morder"),
                            StringArgumentType.getString(c, "forklaring"))))));

        var adminBooks = Commands.literal("bok")
            .then(Commands.literal("handling").executes(c -> AdminBookService.giveStory(c.getSource())))
            .then(Commands.literal("oppsett").executes(c -> AdminBookService.giveSetup(c.getSource())));

        var adminBp = Commands.literal("bp")
            .then(Commands.literal("set")
                .then(Commands.literal("classic").executes(c -> ArenaTravelService.setArena(c.getSource(), "classic")))
                .then(Commands.literal("xmas").executes(c -> ArenaTravelService.setArena(c.getSource(), "xmas"))));

        var admin = Commands.literal("admin").requires(s -> s.hasPermission(2))
            .then(adminBooks)
            .then(adminBp)
            .then(npc)
            .then(adminEvidence)
            .then(props)
            .then(doors)
            .then(reset)
            .then(finale)
            .then(Commands.literal("setup").executes(c -> MysteryService.adminSetupCheck(c.getSource())))
            .then(Commands.literal("guide").executes(c -> MysteryService.adminSetupGuide(c.getSource())));
        root.then(admin);

        dispatcher.register(root);
    }
}
