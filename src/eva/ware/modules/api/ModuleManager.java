package eva.ware.modules.api;

import com.google.common.eventbus.Subscribe;

import eva.ware.Evaware;
import eva.ware.events.EventKey;
import eva.ware.modules.impl.combat.*;
import eva.ware.modules.impl.misc.*;
import eva.ware.modules.impl.movement.*;
import eva.ware.modules.impl.render.*;
import eva.ware.utils.render.font.Font;
import eva.ware.utils.text.font.ClientFonts;
import lombok.Getter;

import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Getter
public class ModuleManager {
    private final List<Module> modules = new CopyOnWriteArrayList<>();

    private PlayerHelper playerHelper;
    private NoServerDesync noServerDesync;
    private ViewModel viewModel;
    private HUD hud;
    private AutoGapple autoGapple;
    private AutoSprint autoSprint;
    private Velocity velocity;
    private NoRender noRender;
    private Timer timer;
    private InventoryPlus inventoryPlus;
    private ElytraHelper elytrahelper;
    private Phase phase;
    private AutoBuy autoBuy;
    private PotionThrower autopotion;
    private TriggerBot triggerbot;
    private ClickFriend clickfriend;
    private ESP esp;
    private FTHelper FTHelper;
    private ItemCooldown itemCooldown;
    private ClickPearl clickPearl;
    private AutoSwap autoSwap;
    private EntityBox entityBox;
    private AntiPush antiPush;
    private FreeCam freeCam;
    private ChestStealer chestStealer;
    private AutoLeave autoLeave;
    private Fly fly;
    private TargetStrafe targetStrafe;
    private ClientTune clientTune;
    private AutoTotem autoTotem;
    private AutoExplosion autoExplosion;
    private HitAura hitAura;
    private AntiBot antiBot;
    private Trails trails;
    private Crosshair crosshair;
    private DeathEffect deathEffect;
    private Strafe strafe;
    private ElytraFly elytraFly;
    private ChinaHat chinaHat;
    private Snow snow;
    private Particles particles;
    private TargetESP targetESP;
    private JumpCircle jumpCircle;
    private ItemPhysic itemPhysic;
    private Predictions predictions;
    private NoEntityTrace noEntityTrace;
    private NoClip noClip;
    private StorageESP storageESP;
    private Spider spider;
    private NameProtect nameProtect;
    private NoInteract noInteract;
    private Tracers tracers;
    private SelfDestruct selfDestruct;
    private AntiAFK antiAFK;
    private BetterMinecraft betterMinecraft;
    private Backtrack backtrack;
    private SeeInvisibles seeInvisibles;
    private Jesus jesus;
    private Speed speed;
    private AirJump airJump;
    private Disabler disabler;
    private WaterSpeed waterSpeed;
    private NoFriendHurt noFriendHurt;
    private SuperBow superBow;
    private SafeWalk safeWalk;
    private ElytraSpeed elytraSpeed;
    private TPInfluence TPInfluence;
    private AutoFix autoFix;
    private ClickGui clickGui;
    private TNTTimer tntTimer;
    private Blink blink;
    private SlowPackets slowPackets;
    private Scaffold scaffold;
    private WorldTweaks worldTweaks;
    private Arrows arrows;
    private RWJoiner rwJoiner;
    private ChatHelper chatHelper;
    private CrystalAura crystalAura;
    private FakePlayer fakePlayer;
    private ElytraBounce elytraBounce;
    private Criticals criticals;
    private AutoActions autoActions;
    private NoFall noFall;
    private FullBright fullBright;
    private TestFeature testFeature;
    private AutoDuel autoDuel;
    private SexAura sexAura;
    private AutoSort autoSort;
    private MoveHelper moveHelper;
    private ElytraBooster elytraBooster;

    public void init() {
        registerAll(
                moveHelper = new MoveHelper(), elytraBooster = new ElytraBooster(),
                fullBright = new FullBright(), autoDuel = new AutoDuel(), sexAura = new SexAura(), autoSort = new AutoSort(),
                crystalAura = new CrystalAura(), fakePlayer = new FakePlayer(), elytraBounce = new ElytraBounce(),
                criticals = new Criticals(), autoActions = new AutoActions(), noFall = new NoFall(), rwJoiner = new RWJoiner(),
                hud = new HUD(), chatHelper = new ChatHelper(), arrows = new Arrows(),
                autoBuy = new AutoBuy(), noServerDesync = new NoServerDesync(), playerHelper = new PlayerHelper(),
                worldTweaks = new WorldTweaks(), scaffold = new Scaffold(), slowPackets = new SlowPackets(),
                blink = new Blink(), tntTimer = new TNTTimer(), deathEffect = new DeathEffect(),
                clickGui = new ClickGui(), autoFix = new AutoFix(), TPInfluence = new TPInfluence(),
                elytraSpeed = new ElytraSpeed(),
                safeWalk = new SafeWalk(), superBow = new SuperBow(),
                noFriendHurt = new NoFriendHurt(), waterSpeed = new WaterSpeed(), disabler = new Disabler(), jesus = new Jesus(),
                airJump = new AirJump(), speed = new Speed(), autoGapple = new AutoGapple(), autoSprint = new AutoSprint(),
                velocity = new Velocity(), noRender = new NoRender(), inventoryPlus = new InventoryPlus(),
                seeInvisibles = new SeeInvisibles(), elytrahelper = new ElytraHelper(), phase = new Phase(), autopotion = new PotionThrower(),
                noClip = new NoClip(), triggerbot = new TriggerBot(), clickfriend = new ClickFriend(),
                esp = new ESP(), FTHelper = new FTHelper(),
                entityBox = new EntityBox(), antiPush = new AntiPush(),
                freeCam = new FreeCam(), chestStealer = new ChestStealer(), autoLeave = new AutoLeave(),
                fly = new Fly(), clientTune = new ClientTune(), autoExplosion = new AutoExplosion(),
                antiBot = new AntiBot(), trails = new Trails(), crosshair = new Crosshair(),
                autoTotem = new AutoTotem(), itemCooldown = new ItemCooldown(), hitAura = new HitAura(autopotion),
                clickPearl = new ClickPearl(itemCooldown), autoSwap = new AutoSwap(autoTotem), targetStrafe = new TargetStrafe(hitAura),
                strafe = new Strafe(targetStrafe, hitAura), viewModel = new ViewModel(hitAura), targetESP = new TargetESP(hitAura),
                elytraFly = new ElytraFly(), chinaHat = new ChinaHat(),
                snow = new Snow(), particles = new Particles(), jumpCircle = new JumpCircle(), itemPhysic = new ItemPhysic(),
                predictions = new Predictions(), noEntityTrace = new NoEntityTrace(),
                storageESP = new StorageESP(), spider = new Spider(), timer = new Timer(), nameProtect = new NameProtect(),
                noInteract = new NoInteract(), tracers = new Tracers(), selfDestruct = new SelfDestruct(),
                antiAFK = new AntiAFK(), betterMinecraft = new BetterMinecraft(),
                backtrack = new Backtrack(), new LongJump(), new OreFinder(), new Parkour(), new RWHelper());

        sortModulesByWidth();

        Evaware.getInstance().getEventBus().register(this);
    }

    private void registerAll(Module... modules) {
//        Arrays.sort(modules, Comparator.comparing(Module::getName));
        this.modules.addAll(List.of(modules));
    }

    private void sortModulesByWidth() {
        try {
            modules.sort(Comparator.comparingDouble(module -> {
                return ClientFonts.msSemiBold[17].getWidth(module.getClass().getName());
            }).reversed());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public List<Module> getSorted(Font font, float size) {
        return modules.stream().sorted((f1, f2) -> Float.compare(font.getWidth(f2.getName(), size), font.getWidth(f1.getName(), size))).toList();
    }

    public List<Module> get(final Category category) {
        return modules.stream().filter(module -> module.getCategory() == category).collect(Collectors.toList());
    }
    
    public int countEnabledModules() {
        int enabledModules = 0;
        for (Module module : modules) {
            if (module.isState()) {
                enabledModules++;
            }
        }
        return enabledModules;
    }

    @Subscribe
    private void onKey(EventKey e) {
        if (selfDestruct.unhooked) return;
        for (Module Module : modules) {
            if (Module.getBind() == e.getKey()) {
                Module.toggle();
            }
        }
    }
}
