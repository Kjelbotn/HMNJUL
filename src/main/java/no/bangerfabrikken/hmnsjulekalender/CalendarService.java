package no.bangerfabrikken.hmnsjulekalender;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.Blocks;

/** First implementation slice. Persistent SavedData and physical loot chests are added in the next milestone. */
public final class CalendarService {
    private static final int FIRST=12, LAST=24, RADIUS=2000;
    private static final Map<UUID,Map<Integer,BlockPos>> DEBUG=new HashMap<>();
    private static final Map<UUID,Map<Integer,BlockPos>> PLAYER_TREASURES=new HashMap<>();
    private static final Map<UUID,Set<Integer>> CLAIMED=new HashMap<>();
    private static final Map<UUID,Integer> HINT_STAGE=new HashMap<>();
    private static final String[] NAMES={"Første julegave","Nissens verktøykasse","Gull og glitter","Den lille skatten","Vinterutstyr","Nissens lager","Magisk jul","Diamantdagen","Alvenes verksted","Nissens hemmelighet","Julemirakelet","Lille julaften","Julaften"};
    private static final String[] CLUES={
        "Nissen har vært i nærheten av grantrær. Se etter et skogområde.",
        "Let etter et åpent område med stein i nærheten.",
        "Skatten ligger ikke langt fra vann eller en bekk.",
        "Se etter et sted der terrenget heller litt nedover.",
        "Nissen tok en pause mellom høye trær.",
        "Se etter et område med både jord og stein.",
        "Skatten venter i nærheten av en naturlig høyde.",
        "Let etter et rolig skogholt.",
        "Nissen fulgte terrenget mot et lite dalsøkk.",
        "Se etter grantrær og en steinete kant.",
        "Skatten ligger i nærheten av et større naturområde.",
        "Let i et område der snøen gjerne legger seg.",
        "Nissens største gave er gjemt i et lunt skogsområde."
    };
    private CalendarService() {}

    public static int open(CommandSourceStack s) {
        if (!(s.getEntity() instanceof ServerPlayer player)) return 0;
        JulModeService.enter(player);
        s.sendSuccess(() -> Component.literal("§c§l✦ JULEMYSTERIET ✦\n§6Julemodus er aktivert. §fNPC-ene og mysteriet er nå synlige for deg.\n§7Skriv §f/jul leave §7når du vil tilbake til vanlig gameplay."), false);
        return status(s);
    }

    public static int leave(CommandSourceStack s) {
        if (!(s.getEntity() instanceof ServerPlayer player)) return 0;
        JulModeService.leave(player);
        s.sendSuccess(() -> Component.literal("§7Julemodus er avsluttet. NPC-ene er skjult for deg. Vanlig gameplay er tilbake."), false);
        return 1;
    }

    public static int help(CommandSourceStack s) {
        s.sendSuccess(() -> Component.literal("§c§lJulemysteriet §8| §f/jul §7| §f/jul leave §7| §f/jul hint §7| §f/jul status"), false); return 1;
    }
    public static int status(CommandSourceStack s) {
        if (!(s.getEntity() instanceof ServerPlayer p)) return 0;
        Set<Integer> found=CLAIMED.computeIfAbsent(p.getUUID(),k->new HashSet<>());
        int count=found.size();
        s.sendSuccess(() -> Component.literal("§6Julekalender §8» §f"+count+"/13 skatter funnet. Skatter du ikke har hentet blir liggende!"),false);
        for(int d=FIRST;d<=LAST;d++){ final int day=d; String mark=found.contains(d)?"§a✓ Funnet":"§e● Venter på deg"; s.sendSuccess(() -> Component.literal("§f"+day+". desember §8— "+mark+" §7"+NAMES[day-FIRST]),false); }
        return 1;
    }
    public static int hint(CommandSourceStack s) {
        if (!(s.getEntity() instanceof ServerPlayer p)) return 0;
        int day=ZonedDateTime.now(ZoneId.of("Europe/Oslo")).getDayOfMonth();
        if(ZonedDateTime.now(ZoneId.of("Europe/Oslo")).getMonthValue()!=12 || day<FIRST || day>LAST){s.sendFailure(Component.literal("§cJulekalenderen er åpen fra 12. til 24. desember."));return 0;}
        int stage=HINT_STAGE.merge(p.getUUID(),1,Integer::sum);
        String clue=CLUES[day-FIRST];
        s.sendSuccess(() -> Component.literal("§6☃ Nissens hint §8("+Math.min(stage,3)+"/3)\n§f"+clue+"\n§7Skatten ligger trygt gjemt under bakken!"),false);
        return 1;
    }
    public static int debugGenerate(CommandSourceStack s) {
        if(!(s.getEntity() instanceof ServerPlayer p))return 0;
        Map<Integer,BlockPos> m=DEBUG.computeIfAbsent(p.getUUID(),k->new HashMap<>());
        for(int d=FIRST;d<=LAST;d++){final int day=d;m.computeIfAbsent(d,k->find((ServerLevel)p.level(),p.blockPosition(),day,p.getUUID().hashCode()+day));}
        s.sendSuccess(() -> Component.literal("§aDebug: genererte/registrerte alle 13 testplasseringene. Testdata er adskilt fra spillerdata."),false);return 1;
    }
    public static int debugLocate(CommandSourceStack s) {
        if(!(s.getEntity() instanceof ServerPlayer p))return 0;
        DEBUG.getOrDefault(p.getUUID(),Map.of()).forEach((d,pos)->s.sendSuccess(() -> Component.literal("§eDag "+d+" §8» §f"+pos.toShortString()),false));return 1;
    }
    public static int debugStatus(CommandSourceStack s) {
        if(!(s.getEntity() instanceof ServerPlayer p))return 0;
        int n=DEBUG.getOrDefault(p.getUUID(),Map.of()).size();s.sendSuccess(() -> Component.literal("§6Debug §8» §f"+n+"/13 testplasseringer registrert. §7Ingen spillerbelønninger endres."),false);return 1;
    }
    public static int debugReset(CommandSourceStack s) {
        if(!(s.getEntity() instanceof ServerPlayer p))return 0;DEBUG.remove(p.getUUID());s.sendSuccess(() -> Component.literal("§eDebugdata nullstilt. Ingen ekte spillerdata ble endret."),false);return 1;
    }
    public static int debugTeleport(CommandSourceStack s,int day) {
        if(!(s.getEntity() instanceof ServerPlayer p))return 0;BlockPos pos=DEBUG.getOrDefault(p.getUUID(),Map.of()).get(day);
        if(pos==null){s.sendFailure(Component.literal("§cTestskatten mangler. Kjør /jul admin debug generate først."));return 0;}
        p.teleportTo((ServerLevel)p.level(),pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,Set.of(),p.getYRot(),p.getXRot());return 1;
    }
    private static BlockPos find(ServerLevel level,BlockPos center,int day,int salt) {
        RandomSource r=RandomSource.create(((long)salt<<32)^day^level.getSeed());
        for(int tries=0;tries<800;tries++){
            double a=r.nextDouble()*Math.PI*2,dist=Math.sqrt(r.nextDouble())*RADIUS;
            int x=center.getX()+(int)Math.round(Math.cos(a)*dist),z=center.getZ()+(int)Math.round(Math.sin(a)*dist);
            int y=level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);BlockPos g=new BlockPos(x,y-1,z);
            if(!level.getBlockState(g).isSolid()||level.getBlockState(g).is(Blocks.WATER)||level.getBlockState(g).is(Blocks.LAVA))continue;
            if(level.getBlockState(g.above()).isAir()&&level.getBlockState(g.above(2)).isAir())return g.below(2);
        }
        return center.offset(day*13,-3,day*17);
    }
}
