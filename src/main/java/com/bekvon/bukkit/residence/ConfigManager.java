package com.bekvon.bukkit.residence;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.TreeMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import com.bekvon.bukkit.residence.containers.EconomyType;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.containers.GenMessageType;
import com.bekvon.bukkit.residence.containers.RandomTeleport;
import com.bekvon.bukkit.residence.containers.lm;
import com.bekvon.bukkit.residence.listenersCache.DenyMessageCache;
import com.bekvon.bukkit.residence.listenersCache.DenyMessageCache_Legacy;
import com.bekvon.bukkit.residence.protection.FlagPermissions;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagState;
import com.bekvon.bukkit.residence.selection.SelectionManager;
import com.bekvon.bukkit.residence.selection.VisualizerConfig;
import com.bekvon.bukkit.residence.storage.StorageType;

import com.bekvon.bukkit.residence.compat.CMIMaterial;
import com.bekvon.bukkit.residence.compat.CMIChatColor;
import com.bekvon.bukkit.residence.compat.CMIList;
import com.bekvon.bukkit.residence.compat.CMINumber;
import com.bekvon.bukkit.residence.compat.CMIParticle;
import com.bekvon.bukkit.residence.compat.ConfigReader;
import com.bekvon.bukkit.residence.compat.CMIMaterial;
import com.bekvon.bukkit.residence.compat.YmlMaker;
import com.bekvon.bukkit.residence.compat.Version;

public class ConfigManager {
    protected String defaultGroup;
    protected boolean useLeases;
    protected boolean ResMoneyBack;
    private boolean ResBankBack;
    protected boolean enableEconomy;
    protected boolean chargeOnCreation;
    protected boolean chargeOnExpansion;
    protected boolean chargeOnAreaAdd;
    private EconomyType VaultEconomy;
    protected boolean ExtraEnterMessage;
    protected boolean adminsOnly;
    protected boolean allowEmptyResidences;
    protected boolean NoLava;
    protected boolean NoWater;
    protected boolean NoLavaPlace;
    protected boolean useBlockFall;
    protected boolean NoWaterPlace;
    protected boolean AutoCleanUp;
    protected boolean SellSubzone;
    protected boolean LwcOnDelete = false;
    protected boolean LwcOnBuy = false;
    protected boolean LwcOnUnrent = false;
    protected Set<Material> LwcMatList = EnumSet.noneOf(Material.class);
    protected boolean UseClean = false;
    protected boolean PvPFlagPrevent;

    protected boolean BlockAnyTeleportation;

    protected int AutoCleanUpDays;
    protected boolean AutoCleanDetailsOnUnknown;
    protected boolean AutoCleanUpRegenerate;
    protected boolean CanTeleportIncludeOwner;
    private boolean LoadEveryWorld;
    public boolean CleanerStartupLog;
    protected boolean adminOps;
    protected boolean AdminFullAccess;
    protected String multiworldPlugin;
    protected boolean enableRentSystem;
    protected boolean RentPreventRemoval;
    private boolean DeductFromBank;
    private boolean DeductFromBankThenPlayer;
    protected boolean RentInformOnEnding;
    protected boolean RentAllowRenewing;
    protected boolean RentStayInMarket;
    protected boolean RentAllowAutoPay;
    protected boolean RentPlayerAutoPay;
    protected boolean leaseAutoRenew;
    protected boolean ShortInfoUse;
    private boolean InfoExcludeDFlags;
    protected boolean OnlyLike;
    protected int RentInformBefore;
    protected int RentInformDelay;
    protected int rentCheckInterval;
    protected int chatPrefixLength;
    protected int leaseCheckInterval;
    protected int autoSaveInt;

    private int ItemPickUpDelay;

    private boolean ARCRatioInform;
    private boolean ARCRatioConfirmation;
    private int ARCRatioValue;
    private boolean ARCCheckCollision;
    private boolean ARCOldMethod;
    private String ARCIncrementFormat;
    private int ARCSizePercentage;
    private boolean ARCSizeEnabled;
    private int ARCSizeMin;
    private int ARCSizeMax;

    private boolean ConsoleLogsShowFlagChanges = true;

    // Backup stuff
    protected boolean BackupAutoCleanUpUse;
    protected int BackupAutoCleanUpDays;
    protected boolean UseZipBackup;
    protected boolean BackupWorldFiles;
    protected boolean BackupforsaleFile;
    protected boolean BackupleasesFile;
    protected boolean BackuppermlistsFile;
    protected boolean BackuprentFile;
    protected boolean BackupflagsFile;
    protected boolean BackupgroupsFile;
    protected boolean BackupconfigFile;

    protected int FlowLevel;
    protected int PlaceLevel;
    protected int BlockFallLevel;
    protected int CleanLevel = 63;
    protected int NewPlayerRangeX;
    protected int NewPlayerRangeY;
    protected int NewPlayerRangeZ;
    protected int TeleportDelay;
    protected boolean TeleportTitleMessage;
    private List<String> TeleportBlockedWorlds;
    protected boolean flagsInherit;
    protected boolean ignoreGroupedFlagAcess;
    protected CMIChatColor chatColor;
    protected boolean chatEnable;
    private boolean chatListening;
    private GenMessageType GeneralMessageType;
    protected List<String> MessageType;
    protected int FlagDenyMessageCooldown;

    protected boolean ActionBarOnSelection;
    protected boolean visualizer;
    protected int minMoveUpdate;

    protected int VoteRangeFrom;
    protected int HealInterval;
    protected int FeedInterval;
    protected int SafeZoneInterval;
    protected int VoteRangeTo;
    protected FlagPermissions globalCreatorDefaults;
    protected FlagPermissions globalRentedDefaults;
    protected FlagPermissions globalResidenceDefaults;
    protected Map<String, FlagPermissions> globalGroupDefaults;
    protected String language;
    protected String DefaultWorld;
    protected String DateFormat;
    protected String DateFormatShort;
    protected String TimeZone;
    protected boolean preventBuildInRent;
    protected boolean PreventSubZoneRemoval;
    protected boolean stopOnSaveError;

    protected String namefix;
    protected int nameLength;
    protected boolean showIntervalMessages;
    protected boolean ShowNoobMessage;
    protected boolean NewPlayerUse;
    protected boolean NewPlayerFree;
    protected boolean NewPlayerCommandFree;
    protected boolean spoutEnable;
    protected boolean AutoMobRemoval;
    protected boolean useFlagGUI;
    protected int AutoMobRemovalInterval;
    protected boolean enableLeaseMoneyAccount;
    protected boolean Couldroncompatibility;
    protected boolean enableDebug = false;
    protected boolean versionCheck = true;

    protected boolean DisabledWorld;
    protected boolean DisableListeners;
    protected boolean DisableCommands;
    private boolean DisableResidenceCreation;
    private boolean HopperCrossResidenceCheck;
    private boolean AutoMobRemovalIgnoreNamedMobs;

    // Town
//    private boolean TownEnabled = false;
//    private int TownMinRange = 0;

//    protected boolean DisableNoFlagMessageUse;
//    protected List<String> DisableNoFlagMessageWorlds = new ArrayList<String>();

    private HashMap<String, Integer> AntiGreefRangeGaps = new HashMap<String, Integer>();

    protected boolean TNTExplodeBelow;
    protected int TNTExplodeBelowLevel;
    protected boolean CreeperExplodeBelow;
    protected int CreeperExplodeBelowLevel;

    protected Set<Material> customContainers = EnumSet.noneOf(Material.class);
    protected Set<Material> customBothClick = EnumSet.noneOf(Material.class);
    protected Set<Material> customRightClick = EnumSet.noneOf(Material.class);
    protected Set<Material> CleanBlocks = EnumSet.noneOf(Material.class);

    protected List<String> NoFlowWorlds;
    protected List<String> AutoCleanUpWorlds;

    private boolean AutoCleanTrasnferToUser;
    private String AutoCleanUserName;
    private boolean autoCleanKeepFlags = true;
    private boolean autoCleanRestoreOnReturn = true;
    private boolean keepFlagsOnOwnerTransfer = true;
    protected List<String> NoPlaceWorlds;
    protected List<String> BlockFallWorlds;
    protected List<String> CleanWorlds;
    protected List<String> FlagsList;
    protected List<String> NegativePotionEffects = new ArrayList<String>();
    protected List<String> NegativeLingeringPotionEffects = new ArrayList<String>();
    private double WalkSpeed1;
    private double WalkSpeed2;
    private int SignsMaxPerResidence;

    protected Location KickLocation;
    protected Location FlyLandLocation;

    protected List<RandomTeleport> RTeleport = new ArrayList<RandomTeleport>();

    protected List<String> DisabledWorldsList = new ArrayList<String>();
    protected List<String> EnabledWorldsList = new ArrayList<String>();
    protected Set<String> DisabledWorldsSet = Collections.emptySet();
    protected Set<String> EnabledWorldsSet = Collections.emptySet();

    protected int rtCooldown;
    protected int rtMaxTries;

    private HashMap<FlagState, ItemStack> guiBottonStates = new HashMap<FlagState, ItemStack>();

    private boolean enforceAreaInsideArea;

    // DiscordSRV 整合與 Lag 掃描器設定
    private boolean discordEnabled = true;
    private String discordChannel = "residence";
    private String discordAdminChannel = "residence-admin";
    private boolean discordDmEnabled = true;
    private boolean discordEventCreate = true;
    private boolean discordEventDelete = true;
    private boolean discordEventOwnerChange = true;
    private boolean discordEventRaid = true;
    private boolean discordEventLagAlert = true;
    private boolean discordEventAdminAction = true;
    private int discordRateLimitSeconds = 3;
    private int lagScannerWarnScore = 50;
    private int lagScannerCriticalScore = 120;

    // Raid
    public static boolean RaidEnabled = false;
    public static boolean RaidAttackerBlockBreak = false;
    public static boolean RaidAttackerBlockPlace = false;
    public static boolean RaidDefenderBlockBreak = false;
    public static boolean RaidDefenderBlockPlace = false;
    public static boolean RaidDefenderTeleport = false;
    public static boolean RaidDefenderContainerUsage = false;
    public static boolean RaidFriendlyFire = false;
    public static int PreRaidTimer = 120;
    public static int RaidTimer = 120;
    public static int RaidCooldown = 120;
    public static int RaidPlayerCooldown = 120;
    // Raid

    private boolean bankEnabled = true;
    public double BankCapacity = 0D;
    // Schematics
    public boolean RestoreAfterRentEnds;
    public boolean SchematicsSaveOnFlagChange;
    // Schematics

    // Global chat
    public boolean GlobalChatEnabled;
    public boolean GlobalChatSelfModify;
    public String GlobalChatFormat;
    // Global chat

    private Residence plugin;
    private Set<Flags> yamlDisabledFlags = new HashSet<Flags>();

    public ConfigManager(Residence plugin) {
        this.plugin = plugin;
        globalCreatorDefaults = new FlagPermissions();
        globalRentedDefaults = new FlagPermissions();
        globalResidenceDefaults = new FlagPermissions();
        globalGroupDefaults = new HashMap<String, FlagPermissions>();
        UpdateConfigFile();
        this.loadFlags();
    }

    public static String Colors(String text) {
        return CMIChatColor.translate(text);
    }

    public static List<String> getClassesFromPackage(String pckgname, String cleaner) throws ClassNotFoundException {
        List<String> result = new ArrayList<String>();
        try {
            for (URL jarURL : ((URLClassLoader) Residence.class.getClassLoader()).getURLs()) {
                try {
                    result.addAll(getClassesInSamePackageFromJar(pckgname, jarURL.toURI().getPath(), cleaner));
                } catch (URISyntaxException e) {
                    e.printStackTrace();
                }
            }
        } catch (NullPointerException x) {
            throw new ClassNotFoundException(pckgname + " does not appear to be a valid package (Null pointer exception)");
        }
        return result;
    }

    private static List<String> getClassesInSamePackageFromJar(String packageName, String jarPath, String cleaner) {
        JarFile jarFile = null;
        List<String> listOfCommands = new ArrayList<String>();
        try {
            jarFile = new JarFile(jarPath);
            Enumeration<JarEntry> en = jarFile.entries();
            while (en.hasMoreElements()) {
                JarEntry entry = en.nextElement();
                String entryName = entry.getName();
                packageName = packageName.replace(".", "/");
                if (entryName != null && entryName.endsWith(".yml") && entryName.startsWith(packageName)) {
                    String name = entryName.replace(packageName, "").replace(".yml", "").replace("/", "");
                    if (name.contains("$"))
                        name = name.split("\\$")[0];
                    if (cleaner != null)
                        name = name.replace(cleaner, "");
                    listOfCommands.add(name);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (jarFile != null)
                try {
                    jarFile.close();
                } catch (Exception e) {
                    e.printStackTrace();
                }
        }
        return listOfCommands;
    }

    public void copyOverTranslations() {

        ArrayList<String> languages = new ArrayList<String>();
        try {
            languages.addAll(getClassesFromPackage("Language", null));
        } catch (ClassNotFoundException e1) {
            e1.printStackTrace();
        }

        for (String one : languages) {
            File file = new File(plugin.getDataFolder(), "Language" + File.separator + one + ".yml");
            if (!file.exists()) {
                YmlMaker f = new YmlMaker(plugin, "Language" + File.separator + one + ".yml");
                f.saveDefaultConfig();
                f.ConfigFile.renameTo(file);
            }
        }
    }

    public void ChangeConfig(String path, Boolean stage) {
        File f = new File(plugin.getDataFolder(), "config.yml");

        YamlConfiguration conf = YamlConfiguration.loadConfiguration(f);

        if (!conf.isBoolean(path))
            return;

        conf.set(path, stage);

        try {
            conf.save(f);
        } catch (IOException e) {
            e.printStackTrace();
        }
        plugin.getConfigManager().UpdateConfigFile();
    }

    public static List<String> ColorsArray(List<String> text, Boolean colorize) {
        List<String> temp = new ArrayList<String>();
        for (String part : text) {
            if (colorize)
                part = Colors(part);
            temp.add(Colors(part));
        }
        return temp;
    }

    void UpdateFlagFile() {

        File f = new File(plugin.getDataFolder(), "flags.yml");
        YamlConfiguration conf = YamlConfiguration.loadConfiguration(f);

//	if (!conf.isConfigurationSection("Global.CompleteDisable"))
//	    conf.crea.createSection("Global.CompleteDisable");

        if (!conf.isList("Global.TotalFlagDisabling"))
            conf.set("Global.TotalFlagDisabling", Arrays.asList("Completely", "Disable", "Particular", "Flags"));

        if (!conf.isBoolean("Global.CommandLimits.Global.Inherit"))
            conf.set("Global.CommandLimits.Global.Inherit", false);

        if (!conf.isList("Global.CommandLimits.Global.WhiteList"))
            conf.set("Global.CommandLimits.Global.WhiteList", Arrays.asList("some allowed command"));

        if (!conf.isList("Global.CommandLimits.Global.BlackList"))
            conf.set("Global.CommandLimits.Global.BlackList", Arrays.asList("some blocked command"));

        TreeMap<String, Flags> sorted = new TreeMap<>();
        for (Flags fl : Flags.values()) {
            sorted.put(fl.getName(), fl);
        }

        for (Flags fl : sorted.values()) {
            if (conf.isBoolean("Global.FlagPermission." + fl))
                continue;
            conf.createSection("Global.FlagPermission." + fl);
            conf.set("Global.FlagPermission." + fl, fl.isEnabled());
        }

        if (!conf.isConfigurationSection("Global.FlagGui")) {
            conf.createSection("Global.FlagGui");
        }

        if (!conf.isConfigurationSection("Global.RentedDefault")) {
            for (Entry<String, Boolean> one : this.getGlobalCreatorDefaultFlags().getFlags().entrySet()) {
                conf.set("Global.RentedDefault." + one.getKey(), one.getValue());
            }
            conf.set("Global.RentedDefault.admin", true);
        }

        ConfigurationSection guiSection = conf.getConfigurationSection("Global.FlagGui");

        for (Flags fl : sorted.values()) {
            guiSection.set(fl.toString(), guiSection.get(fl.toString(), fl.getIcon().toString()));
        }

        try {
            conf.save(f);
        } catch (IOException e) {
            e.printStackTrace();
        }

        ConfigReader cfg = null;
        try {
            cfg = new ConfigReader(f);
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (cfg == null)
            return;
        cfg.load();
        cfg.addComment("Global", "These are Global Settings for Residence.");
        cfg.addComment("Global.Flags", "These are world flags that are applied when the player is NOT within a residence.");
        cfg.addComment("Global.Flags.Global", "these are default for all worlds unless specified below, they can be overridden per group",
                "Using command: false flag will allow you to disable and allow predefined commands. Command list can be difined under CommandLimits section");

        cfg.addComment("Global.CommandLimits", "Provide list of commands you want to allow or block", "This is when using 'command: false' flag for global/world flags",
                "For example 'res create' under allow section and '*' would block everything except 'res create' command", "Can be defined per world just like world flags can be",
                "This will NOT apply inside residences. Inside residence command limits are based on residence command flag and its set commands limits",
                "Residence itself will need to have 'command: false' to override global command limits with specific to that residence ones");

        cfg.addComment("Global.CommandLimits.Global.Inherit",
                "When enabled allowed and blocked commands inside residence will be inherited from global list and combined with residence command limits");

        cfg.addComment("Global.FlagPermission", "This gives permission to change certain flags to all groups, unless specifically denied to the group.");
        cfg.addComment("Global.GroupedFlagsIgnoreAccess", "When enabled players will not be required to have access to defined flags to use that group");
        cfg.addComment("Global.FlagGui", "This sets GUI items to represent each flag, if not given, then gray wool will be used");
        cfg.addComment("Global.ResidenceDefault", "These are default flags applied to all residences from any user group.");
        cfg.addComment("Global.CreatorDefault", "These are default flags applied to the residence creator of any group.");
        cfg.addComment("Global.RentedDefault", "These are default flags applied to the residence renter of any group.");
        cfg.addComment("Global.GroupedFlags",
                "These are grouped flags, so when using /res pset nickname redstone true, player will get all flags in list, same when setting to false or removing them.",
                "By default flag will be set to true, optionally it can be defined as false or remove",
                "Examples 'use-remove' or 'tp-false'");
        cfg.addComment("Global.GroupedFlags.trusted", "This group of flags will be used for padd sub command");
        cfg.addComment("Global.TotalFlagDisabling", "Completely disables defined flag which will no longer be accesable even with resadmin command",
                "Can save some of the server processing resources if you don't want to utilize specific checks for specific flags");
        cfg.addComment("Global.GroupDefault", "These are default group flags applied to a residence made by a user of any group.");
        cfg.addComment("ItemList", "this is where you can create blacklists / whitelists");
        cfg.addComment("ItemList.DefaultList", "list name is not important, as long as it is unique. Its good to use a descripive name.");
        cfg.addComment("ItemList.DefaultList.Type", "type of the list, can be blacklist, whitelist, or ignorelist");
        cfg.addComment("ItemList.DefaultList.Items", "If you want, you can have this list only apply to one world, otherwise it applies to all worlds",
                "World: world",
                "You can also have the list apply only to one group, otherwise it applies for all groups",
                "Group: default",
                "this is the actual list of material names that this list allows or disallows",
                "You can look up the material name by item ID in game by typing /res material <id>",
                "Alternativly, you can simply use the item ID in the list, but its less descriptive and harder to see what the list allows or dissallows at a glance",
                "Items:", "- Apple", "- Stone", "- Lava_Bucket");

        for (Flags fl : Flags.values()) {
            cfg.addComment("Global.FlagPermission." + fl, "Applies to: " + fl.getFlagMode(), fl.getDesc());
        }

        cfg.save();
    }

    public void UpdateGroupedFlagsFile() {

        File f = new File(plugin.getDataFolder(), "flags.yml");
        YamlConfiguration conf = YamlConfiguration.loadConfiguration(f);

        if (!conf.isConfigurationSection("Global.GroupedFlagsIgnoreAccess")) {
            conf.set("Global.GroupedFlagsIgnoreAccess", true);
            try {
                conf.save(f);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        FlagPermissions.setIgnoreGroupedFlagsAccess(conf.getBoolean("Global.GroupedFlagsIgnoreAccess"));

        if (!conf.isConfigurationSection("Global.GroupedFlags")) {
            conf.createSection("Global.GroupedFlags");
            conf.set("Global.GroupedFlags.redstone", Arrays.asList(
                    Flags.note.toString(),
                    Flags.pressure.toString(),
                    Flags.lever.toString(),
                    Flags.button.toString(),
                    Flags.diode.toString()));
            conf.set("Global.GroupedFlags.crafting", Arrays.asList(
                    Flags.brew.toString(),
                    Flags.cartography.toString(),
                    Flags.enchant.toString(),
                    Flags.fletching.toString(),
                    Flags.grindstone.toString(),
                    Flags.loom.toString(),
                    Flags.smithing.toString(),
                    Flags.stonecutter.toString(),
                    Flags.table.toString()));
            conf.set("Global.GroupedFlags.trusted", Arrays.asList(
                    Flags.use.toString(),
                    Flags.tp.toString(),
                    Flags.build.toString(),
                    Flags.container.toString(),
                    Flags.move.toString(),
                    Flags.leash.toString(),
                    Flags.animalkilling.toString(),
                    Flags.mobkilling.toString(),
                    Flags.shear.toString(),
                    Flags.chat.toString()));
            conf.set("Global.GroupedFlags.fire", Arrays.asList(
                    Flags.ignite.toString(),
                    Flags.firespread.toString()));

            try {
                conf.save(f);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        for (Flags one : Flags.values()) {
            one.resetGroups();
        }

        for (String oneGroup : conf.getConfigurationSection("Global.GroupedFlags").getKeys(false)) {
            for (String oneFlag : conf.getStringList("Global.GroupedFlags." + oneGroup)) {

                Flags flag = Flags.getFlag(oneFlag);
                if (flag != null) {
                    flag.addGroup(oneGroup);
                }

                FlagPermissions.addFlagToFlagGroup(oneGroup, oneFlag);
            }
        }
    }

    public void UpdateConfigFile() {

        String defaultWorldName = Bukkit.getServer().getWorlds().size() > 0 ? Bukkit.getServer().getWorlds().get(0).getName() : "world";

        ConfigReader c = null;
        try {
            c = new ConfigReader(Residence.getInstance(), "config.yml");
        } catch (Exception e) {
            e.printStackTrace();
        }

        if (c == null)
            return;

        c.copyDefaults(true);

        c.addComment("Global", "These are Global Settings for Residence.");

        c.addComment("Global.versionCheck", "Players with residence.versioncheck permission node will be noticed about new residence version on login");
        versionCheck = c.get("Global.versionCheck", true);

        c.addComment("Global.Language", "This loads the <language>.yml file in the Residence Language folder",
                "All Residence text comes from this file. (NOT DONE YET)");
        language = c.get("Global.Language", "English");

        SelectionManager.loadConfig(c);
        VisualizerConfig.loadConfig(c);


        c.addComment("Global.Optimizations.LoadEveryWorld", "When enabled we will load data from every single world file even if world doesn't exist but might be loaded later on",
                "Usually only useful when you have multiverse plugin which loads worlds durring server work time");
        LoadEveryWorld = c.get("Global.Optimizations.LoadEveryWorld", true);

        c.addComment("Global.Optimizations.CleanerStartupLog", "While enabled we will avoid showing extra feedback lines on startup");
        CleanerStartupLog = c.get("Global.Optimizations.CleanerStartupLog", true);

        c.addComment("Global.Optimizations.CanTeleportIncludeOwner", "This will slightly change behavior of groups file CanTeleport section which will include server owner into check",
                "When this is set to false and CanTeleport set to false, players will not have option to teleport to other player residences, only to their own",
                "When this is set to true and CanTeleport set to false, players will not have option to teleport to residences in general",
                "Keep in mind that this only applies for commands like /res tp");
        CanTeleportIncludeOwner = c.get("Global.Optimizations.CanTeleportIncludeOwner", false);

        c.addComment("Global.Optimizations.DefaultWorld", "Name of your main residence world. Usually normal starting world 'world'. Capitalization essential");
        DefaultWorld = c.get("Global.Optimizations.DefaultWorld", defaultWorldName);

        c.addComment("Global.Optimizations.DisabledWorlds.BlackList", "List Of Worlds where this plugin is disabled", "Make sure that world names capitalization is correct",
                "In case WhiteList contains any entries then this section is ignored entirely");
        DisabledWorldsList = c.get("Global.Optimizations.DisabledWorlds.BlackList", (List<String>) c.getC().getList("Global.Optimizations.DisabledWorlds.List", new ArrayList<String>()));
        DisabledWorldsSet = DisabledWorldsList.isEmpty() ? Collections.emptySet() : new HashSet<String>(DisabledWorldsList);

        c.addComment("Global.Optimizations.DisabledWorlds.WhiteList", "List Of Worlds where this plugin is enabled", "Make sure that world names capitalization is correct",
                "In case WhiteList contains any entries then BlackList section is ignored entirely");
        EnabledWorldsList = c.get("Global.Optimizations.DisabledWorlds.WhiteList", new ArrayList<String>());
        EnabledWorldsSet = EnabledWorldsList.isEmpty() ? Collections.emptySet() : new HashSet<String>(EnabledWorldsList);

        c.addComment("Global.Optimizations.DisabledWorlds.DisableListeners", "Disables all listeners in included worlds");
        DisableListeners = c.get("Global.Optimizations.DisabledWorlds.DisableListeners", true);
        c.addComment("Global.Optimizations.DisabledWorlds.DisableCommands", "Disables any command usage in included worlds");
        DisableCommands = c.get("Global.Optimizations.DisabledWorlds.DisableCommands", true);
        c.addComment("Global.Optimizations.DisabledWorlds.DisableResidenceCreation", "Disables residence creation in included worlds");
        DisableResidenceCreation = c.get("Global.Optimizations.DisabledWorlds.DisableResidenceCreation", true);

        if (DisabledWorldsList.isEmpty() && EnabledWorldsList.isEmpty()) {
            DisabledWorld = false;
            DisableListeners = false;
            DisableCommands = false;
            DisableResidenceCreation = false;
        } else {
            DisabledWorld = true;
        }

        c.addComment("Global.Optimizations.ItemPickUpDelay", "Delay in seconds between item pickups after residence flag prevents it", "Keep it at arround 10 sec to lower unesecery checks");
        ItemPickUpDelay = c.get("Global.Optimizations.ItemPickUpDelay", 10);

        c.addComment("Global.Optimizations.AutomaticResidenceCreation.CheckCollision",
                "When set to true /res auto command will check for new area collision with other residences to avoid overlapping.",
                "Set it to false to gain some performace but new residence can often overlap with old ones");
        ARCCheckCollision = c.get("Global.Optimizations.AutomaticResidenceCreation.CheckCollision", true);

        c.addComment("Global.Optimizations.AutomaticResidenceCreation.Ratio",
                "Weird shaped residence detection when using automatic residence creation",
                "This will inform player about residence shape being iregular cuboid before creation of it");
        ARCRatioInform = c.get("Global.Optimizations.AutomaticResidenceCreation.Ratio.Inform", true);

        c.addComment("Global.Optimizations.AutomaticResidenceCreation.Confirmation",
                "While enabled player will be required to click on chat message or perform /res create [resName] to finalize creation of residence when its in a weird shape");
        ARCRatioConfirmation = c.get("Global.Optimizations.AutomaticResidenceCreation.Ratio.Confirmation", true);

        c.addComment("Global.Optimizations.AutomaticResidenceCreation.Ratio.Value",
                "Defines value of ration when residence will be counted as weird shaped ones",
                "Value of 3 will mean that one of the sides of cuboid is atleast 3 times bigger than one of the remaining ones");
        ARCRatioValue = c.get("Global.Optimizations.AutomaticResidenceCreation.Ratio.Value", 3);

        c.addComment("Global.Optimizations.AutomaticResidenceCreation.OldMethod",
                "Enabled this will switch to old method for calculating new residence area",
                "Old method is allot less efficient, so its not recomended to be used when you have residence areas over 100");
        ARCOldMethod = c.get("Global.Optimizations.AutomaticResidenceCreation.OldMethod", false);

        c.addComment("Global.Optimizations.AutomaticResidenceCreation.IncrementFormat",
                "Defines new residence name increment when using automatic residence creation command if residence with that name already exist");
        ARCIncrementFormat = c.get("Global.Optimizations.AutomaticResidenceCreation.IncrementFormat", "_[number]");

        c.addComment("Global.Optimizations.AutomaticResidenceCreation.Size.Enabled",
                "When enabled we will try to create region by defined bounds");
        ARCSizeEnabled = c.get("Global.Optimizations.AutomaticResidenceCreation.Size.Enabled", false);

        c.addComment("Global.Optimizations.AutomaticResidenceCreation.Size.Percentage",
                "Value between 1 and 100 which will define size of residence we will create in percentage depending on players permission group");
        ARCSizePercentage = c.get("Global.Optimizations.AutomaticResidenceCreation.Size.Percentage", 50);
        ARCSizePercentage = CMINumber.clamp(ARCSizePercentage, 1, 100);

        c.addComment("Global.Optimizations.AutomaticResidenceCreation.Size.Min",
                "Value in blocks. While previous percentage will determine general size, this can be used to avoid having tiny residences",
                "For example if player has access to 30x30 residence and Percentage is set to 50% then instead of using 15 block size we will use 20 (default)",
                "Keep in mind that this will not override actual max/min residence sizes player can have");
        ARCSizeMin = c.get("Global.Optimizations.AutomaticResidenceCreation.Size.Min", 5);
        ARCSizeMin = ARCSizeMin < 1 ? 1 : ARCSizeMin;

        c.addComment("Global.Optimizations.AutomaticResidenceCreation.Size.Max",
                "Value in blocks. While previous percentage will determine general size, this can be used to avoid having huge residences",
                "For example if player has access to 500x500 residence and Percentage is set to 50% then instead of using 250 block size we will use 100 (default)",
                "Keep in mind that this will not override actual max/min residence sizes player can have");
        ARCSizeMax = c.get("Global.Optimizations.AutomaticResidenceCreation.Size.Max", 100);
        ARCSizeMax = ARCSizeMax < ARCSizeMin ? ARCSizeMin : ARCSizeMax;

//	c.addComment("Global.Optimizations.DisabledNoFlagMessage.Use", "Enable if you want to hide no flag error messages in particular worlds",
//	    "You can bypass this with residence.checkbadflags permission node");
//	DisableNoFlagMessageUse = c.get("Global.Optimizations.DisabledNoFlagMessage.Use", false);
//	c.addComment("Global.Optimizations.DisabledNoFlagMessage.Worlds", "List Of Worlds where player wont get error messages");
//	DisableNoFlagMessageWorlds = c.get("Global.Optimizations.DisabledNoFlagMessage.Worlds", Arrays.asList(Bukkit.getWorlds().get(0).getName()));

        c.addComment("Global.Optimizations.GlobalChat.Enabled",
                "Enables or disables chat modification by including players main residence name");
        GlobalChatEnabled = c.get("Global.Optimizations.GlobalChat.Enabled", false);
        c.addComment("Global.Optimizations.GlobalChat.SelfModify",
                "Modifys chat to add chat titles.  If you're using a chat manager, you may add the tag {residence} to your chat format and disable this.");
        GlobalChatSelfModify = c.get("Global.Optimizations.GlobalChat.SelfModify", true);
        GlobalChatFormat = c.get("Global.Optimizations.GlobalChat.Format", "&c[&e%1&c]");

        c.addComment("Global.Optimizations.BlockAnyTeleportation",
                "When this set to true, any teleportation to residence where player don't have tp flag, action will be denyied",
                "This can prevent from teleporting players to residence with 3rd party plugins like esentials /tpa");
        BlockAnyTeleportation = c.get("Global.Optimizations.BlockAnyTeleportation", true);

        // residence kick location
        c.addComment("Global.Optimizations.KickLocation.Use",
                "By setting this to true, when player kicks another player from residence, he will be teleported to this location instead of getting outside residence");
        boolean useKick = c.get("Global.Optimizations.KickLocation.Use", false);
        String KickLocationWorld = c.get("Global.Optimizations.KickLocation.World", defaultWorldName);
        Double KickLocationX = c.get("Global.Optimizations.KickLocation.X", 0.5);
        Double KickLocationY = c.get("Global.Optimizations.KickLocation.Y", 63.0);
        Double KickLocationZ = c.get("Global.Optimizations.KickLocation.Z", 0.5);
        c.addComment("Global.Optimizations.KickLocation.Pitch", "Less than 0 - head up, more than 0 - head down. Range from -90 to 90");
        Double KickPitch = c.get("Global.Optimizations.KickLocation.Pitch", 0.0);
        c.addComment("Global.Optimizations.KickLocation.Yaw", "Head position to left and right. Range from -180 to 180");
        Double KickYaw = c.get("Global.Optimizations.KickLocation.Yaw", 0.0);
        if (useKick) {
            World world = Bukkit.getWorld(KickLocationWorld);
            if (world != null) {
                KickLocation = new Location(world, KickLocationX, KickLocationY, KickLocationZ);
                KickLocation.setPitch(KickPitch.floatValue());
                KickLocation.setYaw(KickYaw.floatValue());
            }
        } else {
            KickLocation = null;
        }

        c.addComment("Global.Optimizations.FlyLandLocation.World", "Used when players fly state is being turned to false because of fly flag and there is no solid land where to land for player");
        String FlyLocationWorld = c.get("Global.Optimizations.FlyLandLocation.World", defaultWorldName);
        Double FlyLocationX = c.get("Global.Optimizations.FlyLandLocation.X", 0.5);
        Double FlyLocationY = c.get("Global.Optimizations.FlyLandLocation.Y", 63.0);
        Double FlyLocationZ = c.get("Global.Optimizations.FlyLandLocation.Z", 0.5);
        c.addComment("Global.Optimizations.FlyLandLocation.Pitch", "Less than 0 - head up, more than 0 - head down. Range from -90 to 90");
        Double FlyPitch = c.get("Global.Optimizations.FlyLandLocation.Pitch", 0.0);
        c.addComment("Global.Optimizations.FlyLandLocation.Yaw", "Head position to left and right. Range from -180 to 180");
        Double FlyYaw = c.get("Global.Optimizations.FlyLandLocation.Yaw", 0.0);
        World world = Bukkit.getWorld(FlyLocationWorld);
        if (world != null) {
            FlyLandLocation = new Location(world, FlyLocationX, FlyLocationY, FlyLocationZ);
            FlyLandLocation.setPitch(FlyPitch.floatValue());
            FlyLandLocation.setYaw(FlyYaw.floatValue());
        }

        c.addComment("Global.Optimizations.InfoCommand.ShortInformation",
                "By setting this to true, when checking residence info with /res info, you will get only names in list, by hovering on them, you will get flag list");
        ShortInfoUse = c.get("Global.Optimizations.InfoCommand.ShortInformation", c.getC().getBoolean("Global.Optimizations.ShortInfo.Use", true));

        c.addComment("Global.Optimizations.InfoCommand.ExcludeDefaultFlags",
                "When set to true default residence flags set in flags.yml file will get excluded from info command output and will not be shown",
                "If flag gets different state then it will be shown");
        InfoExcludeDFlags = c.get("Global.Optimizations.InfoCommand.ExcludeDefaultFlags", false);

        // Vote range
        c.addComment("Global.Optimizations.Vote.RangeFrom", "Range players can vote to, by default its from 0 to 10 points");
        VoteRangeFrom = c.get("Global.Optimizations.Vote.RangeFrom", 0);
        VoteRangeTo = c.get("Global.Optimizations.Vote.RangeTo", 10);

        c.addComment("Global.Optimizations.Vote.OnlyLike", "If this true, players can only give like for shop instead of point voting");
        OnlyLike = c.get("Global.Optimizations.Vote.OnlyLike", false);

        c.addComment("Global.Optimizations.ConsoleLogs.ShowFlagChanges", "If this true, flag changes throw GUI will be recorded in console");
        ConsoleLogsShowFlagChanges = c.get("Global.Optimizations.ConsoleLogs.ShowFlagChanges", true);

        // Healing/Feed interval
        c.addComment("Global.Optimizations.Intervals.Heal", "How often in seconds to heal/feed players in residence with appropriate flag",
                "Bigger numbers can save some server resources", "Set to 0 if you want to disable specific checks entirely. Recommended in case you are not using specific flags");
        HealInterval = c.get("Global.Optimizations.Intervals.Heal", 1);
        FeedInterval = c.get("Global.Optimizations.Intervals.Feed", 5);
        SafeZoneInterval = c.get("Global.Optimizations.Intervals.SafeZone", 3);

        c.addComment("Global.Optimizations.WalkSpeed",
                "Defines speed for particular wspeed1 and wspeed2 flags. It can be from 0 up to 5");
        WalkSpeed1 = c.get("Global.Optimizations.WalkSpeed.1", 0.5D);
        WalkSpeed1 = WalkSpeed1 < 0 ? 0 : WalkSpeed1;
        WalkSpeed1 = WalkSpeed1 > 5 ? 5 : WalkSpeed1;
        WalkSpeed1 = WalkSpeed1 / 5.0;
        WalkSpeed2 = c.get("Global.Optimizations.WalkSpeed.2", 2D);
        WalkSpeed2 = WalkSpeed2 < 0 ? 0 : WalkSpeed2;
        WalkSpeed2 = WalkSpeed2 > 5 ? 5 : WalkSpeed2;
        WalkSpeed2 = WalkSpeed2 / 5.0;

        c.addComment("Global.Optimizations.ExtraProtection.HopperCrossResidenceCheck",
                "Whether to check hoppers crossing Residence borders to prevent edge container theft (default: true)",
                "If Flags.container is globally disabled, this option has no effect");
        HopperCrossResidenceCheck = c.get("Global.Optimizations.ExtraProtection.HopperCrossResidenceCheck", true);

        SignsMaxPerResidence = c.get("Global.Signs.MaxPerResidence", 5);
        SignsMaxPerResidence = SignsMaxPerResidence < 0 ? 0 : SignsMaxPerResidence;

        c.addComment("Global.MoveCheckInterval", "The interval, in milliseconds, between movement checks.", "Reducing this will increase the load on the server.",
                "Increasing this will allow players to move further in movement restricted zones before they are teleported out.");
        minMoveUpdate = c.get("Global.MoveCheckInterval", 500);

        c.addComment("Global.Tp.TeleportDelay", "The interval, in seconds, for teleportation.", "Use 0 to disable");
        TeleportDelay = c.get("Global.Tp.TeleportDelay", 3);
        c.addComment("Global.Tp.TeleportTitleMessage", "Show aditional message in title message area when player is teleporting to residence");
        TeleportTitleMessage = c.get("Global.Tp.TeleportTitleMessage", true);

        c.addComment("Global.Tp.BlockedWorlds", "List of worlds where teleportation using /res tp is not allowed", "This only blocks teleportation to those worlds, not from them");
        TeleportBlockedWorlds = c.get("Global.Tp.BlockedWorlds", Arrays.asList("SomeWorldNames"));
        CMIList.toLowerCase(TeleportBlockedWorlds);

        Set<World> worlds = new HashSet<World>();

        for (int i = 0; i < 3 && i < Bukkit.getWorlds().size(); i++) {
            worlds.add(Bukkit.getWorlds().get(i));
        }

        worlds.addAll(Bukkit.getWorlds());

        RTeleport.clear();
        boolean commented = false;
        if (c.getC().isConfigurationSection("Global.RandomTeleportation.Worlds")) {
            ConfigurationSection sec = c.getC().getConfigurationSection("Global.RandomTeleportation.Worlds");
            if (sec != null)
                for (String one : sec.getKeys(false)) {
                    String path = "Global.RandomTeleportation.Worlds." + one + ".";

                    boolean enabled = c.get(path + "Enabled", true);

                    if (!commented)
                        c.addComment("Global.RandomTeleportation.Worlds." + one,
                                "World name to use this feature. Add annother one with appropriate name to enable random teleportation");

                    if (!commented)
                        c.addComment(path + "MaxCoord", "Max coordinate to teleport, setting to 1000, player can be teleported between -1000 and 1000 coordinates");
                    int MaxCoord = c.get(path + "MaxCoord", 1000);

                    if (!commented)
                        c.addComment(path + "MinCoord",
                                "If maxcoord set to 1000 and mincoord to 500, then player can be teleported between -1000 to -500 and 500 to 1000 coordinates");
                    int MinCoord = c.get(path + "MinCoord", c.getC().getInt(path + "MinCord", 500));
                    int CenterX = c.get(path + "CenterX", 0);
                    int CenterZ = c.get(path + "CenterZ", 0);

                    World w = getWorld(one);

                    if (w == null) {
                        lm.consoleMessage("&cCan't find world with (" + one + ") name");
                        continue;
                    }

                    commented = true;
                    worlds.remove(w);

                    if (!enabled)
                        continue;
                    RTeleport.add(new RandomTeleport(w, MaxCoord, MinCoord, CenterX, CenterZ));
                }
        }

        for (World one : worlds) {
            String name = one.getName();
            name = name.replace(".", "_");

            String path = "Global.RandomTeleportation.Worlds." + name + ".";
            boolean enabled = c.get(path + "Enabled", true);
            int MaxCoord = c.get(path + "MaxCoord", 1000);
            int MinCoord = c.get(path + "MinCoord", c.getC().getInt(path + "MinCord", 500));
            int CenterX = c.get(path + "CenterX", 0);
            int CenterZ = c.get(path + "CenterZ", 0);

            if (!enabled)
                continue;
            RTeleport.add(new RandomTeleport(one, MaxCoord, MinCoord, CenterX, CenterZ));
        }

        c.addComment("Global.RandomTeleportation.Cooldown", "How long force player to wait before using command again.");
        rtCooldown = c.get("Global.RandomTeleportation.Cooldown", 5);

        c.addComment("Global.RandomTeleportation.MaxTries", "How many times to try find correct location for teleportation.",
                "Keep it at low number, as player always can try again after delay");
        rtMaxTries = c.get("Global.RandomTeleportation.MaxTries", 20);

        c.addComment("Global.SaveInterval", "The interval, in minutes, between residence saves.");
        autoSaveInt = c.get("Global.SaveInterval", 10);

        c.addComment("Global.Backup.AutoCleanUp.Use",
                "Do you want to automatically remove backup files from main backup folder if they are older than defined day amount");
        BackupAutoCleanUpUse = c.get("Global.Backup.AutoCleanUp.Use", false);
        BackupAutoCleanUpDays = c.get("Global.Backup.AutoCleanUp.Days", 30);

        c.addComment("Global.Backup.UseZip", "Do you want to backup files by creating zip files in main residence folder in backup folder",
                "This wont have effect on regular backuped files made in save folder");
        UseZipBackup = c.get("Global.Backup.UseZip", true);

        BackupWorldFiles = c.get("Global.Backup.IncludeFiles.Worlds", true);
        BackupforsaleFile = c.get("Global.Backup.IncludeFiles.forsale", true);
        BackupleasesFile = c.get("Global.Backup.IncludeFiles.leases", true);
        BackuppermlistsFile = c.get("Global.Backup.IncludeFiles.permlists", true);
        BackuprentFile = c.get("Global.Backup.IncludeFiles.rent", true);
        BackupflagsFile = c.get("Global.Backup.IncludeFiles.flags", true);
        BackupgroupsFile = c.get("Global.Backup.IncludeFiles.groups", true);
        BackupconfigFile = c.get("Global.Backup.IncludeFiles.config", true);

        // Auto remove old residences
        c.addComment("Global.AutoCleanUp.Use", "HIGHLY EXPERIMENTAL residence cleaning on server startup if player is offline for x days.",
                "Players can bypass this with residence.cleanbypass permission node");
        AutoCleanUp = c.get("Global.AutoCleanUp.Use", false);
        c.addComment("Global.AutoCleanUp.Days", "For how long player should be offline to delete hes residence");
        AutoCleanUpDays = c.get("Global.AutoCleanUp.Days", 60);
        c.addComment("Global.AutoCleanUp.DetailsOnUnknown", "When enabled in case residence owner can't be determined we will print out some basic information about it into console");
        AutoCleanDetailsOnUnknown = c.get("Global.AutoCleanUp.DetailsOnUnknown", false);
        c.addComment("Global.AutoCleanUp.Regenerate", "Extra heavy on server and will lag it out while regeneration is ongoing",
                "Do you want to regenerate old residence area",
                "This requires world edit to be present");
        AutoCleanUpRegenerate = c.get("Global.AutoCleanUp.Regenerate", false);
        c.addComment("Global.AutoCleanUp.Worlds", "Worlds to be included in check list");
        AutoCleanUpWorlds = c.get("Global.AutoCleanUp.Worlds", Arrays.asList(defaultWorldName));

        for (int i = 0; i < AutoCleanUpWorlds.size(); i++) {
            AutoCleanUpWorlds.set(i, AutoCleanUpWorlds.get(i).toLowerCase());
        }

        c.addComment("Global.AutoCleanUp.TrasnferToUser", "When enabled we will transfer residence to defined user instead of removing it", "Defined user will be excluded from cleanup operation");
        AutoCleanTrasnferToUser = c.get("Global.AutoCleanUp.TrasnferToUser", false);

        c.addComment("Global.AutoCleanUp.UserName", "Name of the user which receives removed residence");
        AutoCleanUserName = c.get("Global.AutoCleanUp.UserName", "Server_Land");

        c.addComment("Global.AutoCleanUp.KeepFlagsOnTransfer", "When true, preserves all existing residence and player flags when transferring an inactive residence to AutoCleanUp.UserName");
        autoCleanKeepFlags = c.get("Global.AutoCleanUp.KeepFlagsOnTransfer", true);

        c.addComment("Global.AutoCleanUp.AutoRestoreOnReturn", "When true (with TrasnferToUser enabled), automatically restores ownership with original flags if the previous owner returns and logs in");
        autoCleanRestoreOnReturn = c.get("Global.AutoCleanUp.AutoRestoreOnReturn", true);

        c.addComment("Global.Optimizations.KeepFlagsOnOwnerTransfer", "When true, preserves existing residence flags by default when changing owner via /res give, /resadmin setowner, or /resadmin setallowner");
        keepFlagsOnOwnerTransfer = c.get("Global.Optimizations.KeepFlagsOnOwnerTransfer", true);

        if (Version.isCurrentEqualOrHigher(Version.v1_13_R1)) {
            LwcMatList.clear();
            c.addComment("Global.Lwc.OnDelete", "Removes lwc protection from all defined objects when removing residence");
            LwcOnDelete = c.get("Global.Lwc.OnDelete", true);
            c.addComment("Global.Lwc.OnBuy", "Removes lwc protection from all defined objects when buying residence");
            LwcOnBuy = c.get("Global.Lwc.OnBuy", true);
            c.addComment("Global.Lwc.OnUnrent", "Removes lwc protection from all defined objects when unrenting residence");
            LwcOnUnrent = c.get("Global.Lwc.OnUnrent", true);

            c.addComment("Global.Lwc.MaterialList", "List of blocks you want to remove protection from");
            for (String oneName : c.get("Global.Lwc.MaterialList", Arrays.asList("CHEST", "TRAPPED_CHEST", "furnace", "dispenser"))) {

                CMIMaterial cmat = CMIMaterial.get(oneName);

                if (!cmat.isNone())
                    LwcMatList.add(cmat.getMaterial());
                else
                    lm.consoleMessage("Incorrect Lwc material name for " + oneName);
            }
        }

        c.addComment("Global.AntiGreef.RangeGaps",
                "Distance in blocks between residences to be left out",
                "This will prevent from residences being created back to back",
                "In case owner of old residence and new one is the same this range restriction wont be taken into effect",
                "Set to 0 or an empty list if you want to disable this",
                "Use 'all' if you want to use same limitation on all worlds",
                "Use specific world name if you only want to use this limitation on this world",
                "Specific world name will override 'all' value");

        List<String> ls = new ArrayList<String>();
        if (c.getC().isInt("Global.AntiGreef.RangeGap")) {
            ls.add("all-" + c.getC().getInt("Global.AntiGreef.RangeGap"));
            c.get("Global.AntiGreef.RangeGaps", Arrays.asList("all-" + c.getC().getInt("Global.AntiGreef.RangeGap")));
        } else
            ls = c.get("Global.AntiGreef.RangeGaps", Arrays.asList("all-8"));

        for (String one : ls) {
            String[] split = one.split("-");
            if (split.length < 2)
                continue;
            try {
                String worldName = one.substring(0, one.length() - split[split.length - 1].length() - 1);
                int range = Integer.parseInt(split[split.length - 1]);
                AntiGreefRangeGaps.put(worldName.toLowerCase(), range);
            } catch (Throwable e) {
                continue;
            }
        }

        // TNT explosions below 63
        c.addComment("Global.AntiGreef.TNT.ExplodeBelow",
                "When set to true will allow tnt and minecart with tnt to explode below 62 (default) level outside of residence",
                "This will allow mining with tnt and more vanilla play");
        TNTExplodeBelow = c.get("Global.AntiGreef.TNT.ExplodeBelow", false);
        TNTExplodeBelowLevel = c.get("Global.AntiGreef.TNT.level", 62);
        // Creeper explosions below 63
        c.addComment("Global.AntiGreef.Creeper.ExplodeBelow", "When set to true will allow Creeper explode below 62 (default) level outside of residence",
                "This will give more realistic game play",
                "For this to work properly you will need to disable creeper explosion in the world in general. This can be done in flags file under global world section");
        CreeperExplodeBelow = c.get("Global.AntiGreef.Creeper.ExplodeBelow", false);
        CreeperExplodeBelowLevel = c.get("Global.AntiGreef.Creeper.level", 62);
        // Flow
        c.addComment("Global.AntiGreef.Flow.Level", "Level from which one to start lava and water flow blocking", "This don't have effect in residence area");
        FlowLevel = c.get("Global.AntiGreef.Flow.Level", 63);
        c.addComment("Global.AntiGreef.Flow.NoLavaFlow", "With this set to true, lava flow outside residence is blocked");
        NoLava = c.get("Global.AntiGreef.Flow.NoLavaFlow", false);
        c.addComment("Global.AntiGreef.Flow.NoWaterFlow", "With this set to true, water flow outside residence is blocked");
        NoWater = c.get("Global.AntiGreef.Flow.NoWaterFlow", false);
        NoFlowWorlds = c.get("Global.AntiGreef.Flow.Worlds", Arrays.asList(defaultWorldName));

        // Place
        c.addComment("Global.AntiGreef.Place.Level", "Level from which one to start block lava and water place", "This don't have effect in residence area");
        PlaceLevel = c.get("Global.AntiGreef.Place.Level", 63);
        c.addComment("Global.AntiGreef.Place.NoLavaPlace", "With this set to true, playrs cant place lava outside residence");
        NoLavaPlace = c.get("Global.AntiGreef.Place.NoLavaPlace", false);
        c.addComment("Global.AntiGreef.Place.NoWaterPlace", "With this set to true, players cant place water outside residence");
        NoWaterPlace = c.get("Global.AntiGreef.Place.NoWaterPlace", false);
        NoPlaceWorlds = c.get("Global.AntiGreef.Place.Worlds", Arrays.asList(defaultWorldName));

        // Sand fall
        c.addComment("Global.AntiGreef.BlockFall.Use", "With this set to true, falling blocks will be deleted if they will land in different area");
        useBlockFall = c.get("Global.AntiGreef.BlockFall.Use", true);
        c.addComment("Global.AntiGreef.BlockFall.Level", "Level from which one to start block block's fall",
                "This don't have effect in residence area or outside");
        BlockFallLevel = c.get("Global.AntiGreef.BlockFall.Level", 62);
        BlockFallWorlds = c.get("Global.AntiGreef.BlockFall.Worlds", Arrays.asList(defaultWorldName));

        if (Version.isCurrentEqualOrHigher(Version.v1_13_R1)) {
            // Res cleaning
            CleanBlocks.clear();
            c.addComment("Global.AntiGreef.ResCleaning.Use",
                    "With this set to true, after player removes its residence, all blocks listed below, will be replaced with air blocks",
                    "Effective way to prevent residence creating near greefing target and then remove it",
                    "ATTENTION! Bigger residence areas could want to create bigger loads on server when cleaning up areas. So don't use this if regular player have access to huge residences. 15 million blocks would be a max limit");
            UseClean = c.get("Global.AntiGreef.ResCleaning.Use", false);
            c.addComment("Global.AntiGreef.ResCleaning.Level", "Level from whichone you want to replace blocks");
            CleanLevel = c.get("Global.AntiGreef.ResCleaning.Level", 63);
            c.addComment("Global.AntiGreef.ResCleaning.Blocks", "Block list to be replaced", "By default only water and lava will be replaced");
            List<?> pls = c.get("Global.AntiGreef.ResCleaning.Blocks", Arrays.asList(CMIMaterial.WATER.toString(), CMIMaterial.LAVA.toString()));
            for (Object one : pls) {
                CMIMaterial mat = CMIMaterial.get(String.valueOf(one));
                if (mat != CMIMaterial.NONE && mat.getMaterial() != null && !mat.isAir())
                    CleanBlocks.add(mat.getMaterial());
            }

            CleanWorlds = c.get("Global.AntiGreef.ResCleaning.Worlds", Arrays.asList(defaultWorldName));
            for (int i = 0; i < CleanWorlds.size(); i++) {
                CleanWorlds.set(i, CleanWorlds.get(i).toLowerCase());
            }
        }

        c.addComment("Global.AntiGreef.Flags.Prevent", "By setting this to true flags from list will be protected from change while there is some one inside residence besides owner",
                "Protects in example from people inviting some one and changing pvp flag to true to kill them");
        PvPFlagPrevent = c.get("Global.AntiGreef.Flags.Prevent", true);
        FlagsList = c.get("Global.AntiGreef.Flags.list", Arrays.asList("pvp"));

        c.addComment("Global.DefaultGroup", "The default group to use if Permissions fails to attach or your not using Permissions.");
        defaultGroup = c.get("Global.DefaultGroup", "default");

        c.addComment("Global.UseLeaseSystem", "Enable / Disable the Lease System.");
        useLeases = c.get("Global.UseLeaseSystem", false);

        c.addComment("Global.DateFormat", "Sets date format when shown in example lease or rent expire date",
                "How to use it properly, more information can be found at http://www.tutorialspoint.com/java/java_date_time.htm");
        DateFormat = c.get("Global.DateFormat", "E yyyy.MM.dd 'at' hh:mm:ss a zzz");

        c.addComment("Global.DateFormatShort", "Sets date format when shown in example lease or rent expire date",
                "How to use it properly, more information can be found at http://www.tutorialspoint.com/java/java_date_time.htm");
        DateFormatShort = c.get("Global.DateFormatShort", "MM.dd hh:mm");

        c.addComment("Global.TimeZone", "Sets time zone for showing date, useful when server is in different country then main server player base",
                "Full list of possible time zones can be found at http://www.mkyong.com/java/java-display-list-of-timezone-with-gmt/");
        TimeZone = c.get("Global.TimeZone", Calendar.getInstance().getTimeZone().getID());

        c.addComment("Global.ResMoneyBack", "Enable / Disable money returning on residence removal.");
        ResMoneyBack = c.get("Global.ResMoneyBack", false);

        c.addComment("Global.ResBankBack", "Enable / Disable money returning from residence bank on residence removal.");
        ResBankBack = c.get("Global.ResBankBack", true);

        c.addComment("Global.LeaseCheckInterval", "The interval, in minutes, between residence lease checks (if leases are enabled).");
        leaseCheckInterval = c.get("Global.LeaseCheckInterval", 10);

        c.addComment("Global.LeaseAutoRenew", "Allows leases to automatically renew so long as the player has the money, if economy is disabled, this setting does nothing.");
        leaseAutoRenew = c.get("Global.LeaseAutoRenew", true);

        c.addComment("Global.EnablePermissions", "Whether or not to use the Permissions system in conjunction with this config.");
        c.get("Global.EnablePermissions", true);

        c.addComment("Global.EnableEconomy", "Enable / Disable Residence's Economy System (CMIEconomy, Essentials, Vault supported).");
        enableEconomy = c.get("Global.EnableEconomy", true);

        c.addComment("Global.ChargeWhen", "Defines when we should charge money. Only works if economy is enabled");
        c.addComment("Global.ChargeWhen.Creating", "Charges money on residence creation, this includes /res create and /res auto");
        chargeOnCreation = c.get("Global.ChargeWhen.Creating", true);
        c.addComment("Global.ChargeWhen.Expanding", "Charges money on residence area expansion");
        chargeOnExpansion = c.get("Global.ChargeWhen.Expanding", true);
        c.addComment("Global.ChargeWhen.AreaAdd", "Charges money on area addition");
        chargeOnAreaAdd = c.get("Global.ChargeWhen.AreaAdd", true);

        c.addComment("Global.Type", "Defaults to None which will start by looking to default economy engine throw vault API and if it fails to any supported economy engine",
                "Custom economy engines can be defined to access economy directly", "Supported variables: " + EconomyType.toStringLine());
        VaultEconomy = EconomyType.getByName(c.get("Global.Type", "Auto"));
        if (VaultEconomy == null)

        {
            lm.consoleMessage("&cCould not determine economy from " + c.get("Global.Type", "Auto"));
            lm.consoleMessage("&cTrying to find suitable economy system");
            VaultEconomy = EconomyType.Auto;
        }

        c.addComment("Global.ExtraEnterMessage", "When enabled extra message will appear in chat if residence is for rent or for sell to inform how he can rent/buy residence with basic information.");
        ExtraEnterMessage = c.get("Global.ExtraEnterMessage", true);

        c.addComment("Global.Sell.Subzone", "If set to true, this will allow to sell subzones. Its recommended to keep it false tho");
        SellSubzone = c.get("Global.Sell.Subzone", false);

        c.addComment("Global.EnableRentSystem", "Enables or disables the Rent System");
        enableRentSystem = c.get("Global.EnableRentSystem", true);

//	TownEnabled = c.get("Global.Town.Enabled", true);
//	c.addComment("Global.Town.MinRange", "Range between residences","Protects from building residence near another residence if owner not belonging to same town");
//	TownMinRange = c.get("Global.Town.MinRange", 16);

        c.addComment("Global.Rent.PreventRemoval", "Prevents residence/subzone removal if its subzone is still rented by some one");
        RentPreventRemoval = c.get("Global.Rent.PreventRemoval", true);

        c.addComment("Global.Rent.DeductFromBank", "When set to true residence rent can be renewed from residence bank");
        DeductFromBank = c.get("Global.Rent.DeductFromBank", false);
        c.addComment("Global.Rent.DeductFromBankThenPlayer",
                "When set to true residence rent can be renewed from residence bank and if there is not enough money then we will deduct rest of it from player",
                "This will override behavior of DeductFromBank");
        DeductFromBankThenPlayer = c.get("Global.Rent.DeductFromBankThenPlayer", false);

        c.addComment("Global.Rent.Inform.OnEnding", "Informs players on rent time ending");
        RentInformOnEnding = c.get("Global.Rent.Inform.OnEnding", true);
        c.addComment("Global.Rent.Inform.Before", "Time range in minutes when to start informing about ending rent");
        RentInformBefore = c.get("Global.Rent.Inform.Before", 1440);
        c.addComment("Global.Rent.Inform.Delay", "Time range in seconds for how long to wait after player logs in to inform about ending rents");
        RentInformDelay = c.get("Global.Rent.Inform.Delay", 60);

        c.addComment("Global.Rent.DefaultValues.AllowRenewing", "Default values used when putting residence for rent");
        RentAllowRenewing = c.get("Global.Rent.DefaultValues.AllowRenewing", true);
        RentStayInMarket = c.get("Global.Rent.DefaultValues.StayInMarket", true);
        RentAllowAutoPay = c.get("Global.Rent.DefaultValues.AllowAutoPay", true);
        c.addComment("Global.Rent.DefaultValues.PlayerAutoPay", "If set to true, when player is not defining auto pay on renting, then this value will be used");
        RentPlayerAutoPay = c.get("Global.Rent.DefaultValues.PlayerAutoPay", true);

        c.addComment("Global.Rent.Schematics.RestoreAfterRentEnds", "EXPERIMENTAL!!! If set to true, residence will be restored to state it was when backup flag was set to true",
                "For securoty reassons only players with aditional residence.backup permission node can set backup flag");
        RestoreAfterRentEnds = c.get("Global.Rent.Schematics.RestoreAfterRentEnds", true);
        c.addComment("Global.Rent.Schematics.SaveOnFlagChange", "When set to true, area state will be saved only when setting backup to true value",
                "When set to false, area state will be saved before each renting to have always up to date area look",
                "Keep in mind that when its set to false, there is slightly bigger server load as it has to save area each time when some one rents it");
        SchematicsSaveOnFlagChange = c.get("Global.Rent.Schematics.SaveOnFlagChange", true);

        c.addComment("Global.Bank.Enabled", "Enable or disable the Residence Bank system (/res bank and bank rent deduction)");
        bankEnabled = c.get("Global.Bank.Enabled", true);

        c.addComment("Global.Bank.Capacity", "Defines max amount residence bank can hold", "Setting to 0 will disable limitations");
        BankCapacity = c.get("Global.Bank.Capacity", 0D);

        c.addComment("Global.RentCheckInterval", "The interval, in minutes, between residence rent expiration checks (if the rent system is enabled).");
        rentCheckInterval = c.get("Global.RentCheckInterval", 10);

        GenMessageType old = c.getC().isBoolean("Global.ActionBar.General") && c.getC().getBoolean("Global.ActionBar.General") ? GenMessageType.ActionBar
                : GenMessageType.ActionBar;
        old = c.getC().isBoolean("Global.TitleBar.EnterLeave") && c.getC().getBoolean("Global.TitleBar.EnterLeave") ? GenMessageType.TitleBar : old;

        c.addComment("Global.Messages.GeneralMessages",
                "Defines where you want to send residence enter/leave/deny move and similar messages. Possible options: " + GenMessageType.getAllValuesAsString(),
                "TitleBar can have %subtitle% variable to define second line");
        GeneralMessageType = GenMessageType.getByName(c.get("Global.Messages.GeneralMessages", old.toString()));
        if (GeneralMessageType == null || Version.isCurrentEqualOrLower(Version.v1_7_R4))
            GeneralMessageType = GenMessageType.ActionBar;

        c.addComment("Global.Messages.MessageType", "Classified under Language MessageType of GeneralMessages");
        MessageType = new ArrayList<>(c.get("Global.Messages.MessageType", Arrays.asList("Flag_Deny", "Residence_FlagDeny", "General_NoPVPZone")));

        c.addComment("Global.Messages.FlagDenyMessageCooldown", "Cooldown for sending duplicate Flag deny messages, in seconds(default: 1)",
                "suppresses spam from repeated Flag deny messages");
        FlagDenyMessageCooldown = (c.get("Global.Messages.FlagDenyMessageCooldown", 1));

        if (FlagDenyMessageCooldown > 0) {
            if (Version.isCurrentEqualOrHigher(Version.v1_16_0)) {
                DenyMessageCache.reloadDenyMessageCache(FlagDenyMessageCooldown);
            } else {
                DenyMessageCache_Legacy.reloadDenyMessageCache(FlagDenyMessageCooldown);
            }
        }

        ActionBarOnSelection = c.get("Global.ActionBar.ShowOnSelection", true);

        c.addComment("Global.ResidenceChatEnable", "Enable or disable residence chat channels.");
        chatEnable = c.get("Global.ResidenceChatEnable", true);

        c.addComment("Global.ResidenceChatColor", "Color of residence chat.");
        try {
            chatColor = CMIChatColor.getColor((c.get("Global.ResidenceChatColor", "DARK_PURPLE")));
        } catch (Exception ex) {
            chatColor = CMIChatColor.DARK_PURPLE;
        }
        if (chatColor == null) {
            lm.consoleMessage("&cCan't find color by name for ResidenceChatColor");
            chatColor = CMIChatColor.DARK_PURPLE;
        }

        c.addComment("Global.ResidenceChatListening", "When enabled players with access to chat flag will be able to listen to residence chat without joining it");
        chatListening = c.get("Global.ResidenceChatListening", false);

        c.addComment("Global.ResidenceChatPrefixLength", "Max lenght of residence chat prefix including color codes");
        chatPrefixLength = c.get("Global.ResidenceChatPrefixLength", 16);

        c.addComment("Global.AdminOnlyCommands", "Whether or not to ignore the usual Permission flags and only allow OPs and groups with 'residence.admin' to change residences.");
        adminsOnly = c.get("Global.AdminOnlyCommands", false);

        c.addComment("Global.AdminOPs", "Setting this to true makes server OPs admins.");
        adminOps = c.get("Global.AdminOPs", true);

        c.addComment("Global.AdminFullAccess",
                "Setting this to true server administration wont need to use /resadmin command to access admin command if they are op or have residence.admin permission node.");
        AdminFullAccess = c.get("Global.AdminFullAccess", false);

        c.addComment("Global.MultiWorldPlugin", "This is the name of the plugin you use for multiworld, if you don't have a multiworld plugin you can safely ignore this.",
                "The only thing this does is check to make sure the multiworld plugin is enabled BEFORE Residence, to ensure properly loading residences for other worlds.");
        multiworldPlugin = c.get("Global.MultiWorldPlugin", "Multiverse-Core");

        c.addComment("Global.ResidenceFlagsInherit", "Setting this to true causes subzones to inherit flags from their parent zones.");
        flagsInherit = c.get("Global.ResidenceFlagsInherit", true);

        c.addComment("Global.PreventRentModify", "Setting this to false will allow rented residences to be modified by the renting player.");
        // Keep it at false, so that rented areas permissions can be modified with flags
        // by default
        preventBuildInRent = c.get("Global.PreventRentModify", false);

        c.addComment("Global.PreventSubZoneRemoval", "Setting this to true will prevent subzone deletion when subzone owner is not same as parent zone owner.");
        PreventSubZoneRemoval = c.get("Global.PreventSubZoneRemoval", true);

        c.addComment("Global.StopOnSaveFault", "Setting this to false will cause residence to continue to load even if a error is detected in the save file.");
        stopOnSaveError = c.get("Global.StopOnSaveFault", true);

        c.addComment("This is the residence name filter, that filters out invalid characters.  Google 'Java RegEx' or 'Java Regular Expressions' for more info on how they work.");
        namefix = c.get("Global.ResidenceNameRegex", "[^a-zA-Z0-9\\-\\_]");

        c.addComment("Max length of residence name", "Can't be higher than 256");
        nameLength = CMINumber.clamp(c.get("Global.ResidenceNameLength", 64), 1, 256);

        c.addComment("Global.ShowIntervalMessages", "Setting this to true sends a message to the console every time Residence does a rent expire check or a lease expire check.");
        showIntervalMessages = c.get("Global.ShowIntervalMessages", false);

        c.addComment("Global.ShowNoobMessage", "Setting this to true sends a tutorial message to the new player when he places chest on ground.");
        ShowNoobMessage = c.get("Global.ShowNoobMessage", true);

        c.addComment("Global.NewPlayer", "Setting this to true creates residence around players placed chest if he don't have any.",
                "Only once every server restart if he still don't have any residence");
        NewPlayerUse = c.get("Global.NewPlayer.Use", false);
        c.addComment("Global.NewPlayer.Free", "Setting this to true, residence will be created for free", "By setting to false, money will be taken from player, if he has them");
        NewPlayerFree = c.get("Global.NewPlayer.Free", true);
        c.addComment("Global.NewPlayer.CommandFree", "Setting this to true, residence will be created for free when using /res create or /res auto",
                "Only applies if player never created any residences before, including owning one");
        NewPlayerCommandFree = c.get("Global.NewPlayer.CommandFree", false);
        c.addComment("Global.NewPlayer.Range", "Range from placed chest to both sides. By setting to 5, residence will be 5+5+1 = 11 blocks wide in total");
        NewPlayerRangeX = c.get("Global.NewPlayer.Range.X", 5);
        NewPlayerRangeY = c.get("Global.NewPlayer.Range.Y", 5);
        NewPlayerRangeZ = c.get("Global.NewPlayer.Range.Z", 5);

        customContainers.clear();
        c.addComment("Global.CustomContainers", "Experimental - The following settings are lists of block IDs to be used as part of the checks for the 'container' and 'use' flags when using mods.");
        List<String> pls = c.get("Global.CustomContainers", new ArrayList<String>());
        for (String one : pls) {
            Material mat = CMIMaterial.get(one).getMaterial();
            if (mat != null)
                customContainers.add(mat);
        }

        customBothClick.clear();
        pls = c.get("Global.CustomBothClick", new ArrayList<String>());
        for (String one : pls) {
            Material mat = CMIMaterial.get(one).getMaterial();
            if (mat != null)
                customBothClick.add(mat);
        }

        customRightClick.clear();
        pls = c.get("Global.CustomRightClick", new ArrayList<String>());
        for (String one : pls) {
            Material mat = CMIMaterial.get(one).getMaterial();
            if (mat != null)
                customRightClick.add(mat);
        }

        c.addComment("Global.GUI.Enabled", "Enable or disable flag GUI");
        useFlagGUI = c.get("Global.GUI.Enabled", true);

        c.addComment("Global.GUI.setTrue", "Item id and data to use when flag is set to true");

        CMIMaterial Mat = CMIMaterial.get(c.get("Global.GUI.setTrue", "GREEN_WOOL"));
        if (Mat == null)
            Mat = CMIMaterial.GREEN_WOOL;
        guiBottonStates.put(FlagState.TRUE, Mat.newItemStack());

        c.addComment("Global.GUI.setFalse", "Item id and data to use when flag is set to false");
        Mat = CMIMaterial.get(c.get("Global.GUI.setFalse", "RED_WOOL"));
        if (Mat == null)
            Mat = CMIMaterial.RED_WOOL;
        guiBottonStates.put(FlagState.FALSE, Mat.newItemStack());

        c.addComment("Global.GUI.setRemove", "Item id and data to use when flag is set to remove");
        Mat = CMIMaterial.get(c.get("Global.GUI.setRemove", "LIGHT_GRAY_WOOL"));
        if (Mat == null)
            Mat = CMIMaterial.LIGHT_GRAY_WOOL;
        guiBottonStates.put(FlagState.NEITHER, Mat.newItemStack());

        c.addComment("Global.AutoMobRemoval", "Default = false. Enabling this, residences with flag nomobs will be cleared from monsters in regular intervals.",
                "This is quite heavy on server side, so enable only if you really need this feature");
        AutoMobRemoval = c.get("Global.AutoMobRemoval.Use", false);
        c.addComment("Global.AutoMobRemoval.Interval", "How often in seconds to check for monsters in residences. Keep it at reasonable amount");
        AutoMobRemovalInterval = c.get("Global.AutoMobRemoval.Interval", 5);
        c.addComment("Global.AutoMobRemoval.IgnoreNamedMobs", "If this true, flag nomobs ignores removing name-tag-named mobs");
        AutoMobRemovalIgnoreNamedMobs = c.get("Global.AutoMobRemoval.IgnoreNamedMobs", false);

        enforceAreaInsideArea = c.get("Global.EnforceAreaInsideArea", false);
        spoutEnable = c.get("Global.EnableSpout", false);
        enableLeaseMoneyAccount = c.get("Global.EnableLeaseMoneyAccount", true);

        c.addComment("Global.Couldroncompatibility",
                "By setting this to true, partial compatibility for kCouldron servers will be enabled. Action bar messages and selection visualizer will be disabled automatically as off incorrect compatibility");
        Couldroncompatibility = c.get("Global.Couldroncompatibility", false);
        if (Couldroncompatibility) {
            VisualizerConfig.setShow(false);
            GeneralMessageType = GenMessageType.ChatBox;
            ActionBarOnSelection = false;
        }

        plugin.getWebMapManager().loadConfig(c);

        c.addComment("Raid", "In development");

        c.addComment("Raid.Enabled", "Determines if you want to enable raid feature for your server",
                "When residence is under raid, attackers can move inside residence even if residence has move false flag");
        RaidEnabled = c.get("Raid.Enabled", false);
        c.addComment("Raid.PreTimer", "Time in seconds before raid starts", "This will allow defenders to get back to residence and prepare for attack");
        PreRaidTimer = c.get("Raid.PreTimer", 120);
        c.addComment("Raid.Timer", "Time in seconds raid should be", "During this time attackers can steal and kill defenders");
        RaidTimer = c.get("Raid.Timer", 120);
        c.addComment("Raid.Cooldown", "Time in seconds residence is immune for next raid", "Default is 79200 seconds which results into 22 hours, this might reset if you have server restart");
        RaidCooldown = c.get("Raid.Cooldown", 79200);
        c.addComment("Raid.PlayerCooldown", "Time in seconds player is immune for next raid", "In case player has more than one residence, this can prevent player from being attacked again",
                "Default is 79200 seconds which results into 22 hours, this might reset if you have server restart");
        RaidPlayerCooldown = c.get("Raid.PlayerCooldown", 79200);

        c.addComment("Raid.Allow.Attacker.blockBreak", "Allows to break blocks inside raided residence even if it has destroy false", "This only applies for attackers and for raid time");
        RaidAttackerBlockBreak = c.get("Raid.Allow.Attacker.blockBreak", true);
        c.addComment("Raid.Allow.Attacker.blockPlace", "Allows to place blocks inside raided residence even if it has place false", "This only applies for attackers and for raid time");
        RaidAttackerBlockPlace = c.get("Raid.Allow.Attacker.blockPlace", true);
        c.addComment("Raid.Allow.Defender.blockBreak", "Allows to break blocks inside raided residence even if it has destroy false", "This only applies for defenders and for raid time");
        RaidDefenderBlockBreak = c.get("Raid.Allow.Defender.blockBreak", true);
        c.addComment("Raid.Allow.Defender.blockPlace", "Allows to place blocks inside raided residence even if it has place false", "This only applies for defenders and for raid time");
        RaidDefenderBlockPlace = c.get("Raid.Allow.Defender.blockPlace", true);
        c.addComment("Raid.Allow.Defender.Teleport", "Allows to teleport into raided residence, includes /res tp and other 3rd party teleport commands",
                "This only applies for defenders and for raid time",
                "keep in mind that attackers will not have this option and will be prevented from teleporting inside raided residence");
        RaidDefenderTeleport = c.get("Raid.Allow.Defender.Teleport", false);

        c.addComment("Raid.Allow.Defender.containerUsage", "Allows to use containers, such as chests, during raid time", "This only applies for defenders and for raid time",
                "Keeping this at false might prevent from players moving their items to another residence which is not in raid",
                "Attackers will have access to any container in your residence during raid");
        RaidDefenderContainerUsage = c.get("Raid.Allow.Defender.containerUsage", false);

        c.addComment("Raid.FriendlyFire", "When set to false players in same teams (attackers or defenders) will not cause each other damage");
        RaidFriendlyFire = c.get("Raid.FriendlyFire", true);

        c.addComment("Storage", "Database storage configuration. Type can be YAML, SQLITE, MYSQL, MARIADB, or POSTGRESQL.",
                "Use '/resadmin migrate yaml2db apply' or '/resadmin migrate db2yaml' from console to convert existing data.");
        storageType = StorageType.fromString(c.get("Storage.Type", "YAML"));
        storageSqliteFile = c.get("Storage.SQLiteFile", "Save/residence.db");
        storageHost = c.get("Storage.Host", "localhost");
        storagePort = c.get("Storage.Port", 3306);
        storageDatabase = c.get("Storage.Database", "residence");
        storageUsername = c.get("Storage.Username", "root");
        storagePassword = c.get("Storage.Password", "");
        storageTablePrefix = c.get("Storage.TablePrefix", "res_");
        storageParameters = c.get("Storage.Parameters", "useSSL=false&autoReconnect=true&characterEncoding=utf8");
        storageSyncWithYamlBackup = c.get("Storage.SyncWithYamlBackup", false);

        c.addComment("CrossServer", "Cross-server residence index, global residence limit, and BungeeCord/Velocity teleportation.",
                "Requires a shared SQL database (MYSQL, MARIADB, or POSTGRESQL; SQLITE can be used for local testing).");
        crossServerEnabled = c.get("CrossServer.Enabled", false);
        crossServerName = c.get("CrossServer.ServerName", "survival-1");
        crossServerSyncInterval = Math.max(5, c.get("CrossServer.SyncIntervalSeconds", 15));
        crossServerGlobalLimit = c.get("CrossServer.GlobalResidenceLimit", true);
        crossServerTeleportTimeout = Math.max(5, c.get("CrossServer.TeleportTimeoutSeconds", 30));
        crossServerChannel = c.get("CrossServer.Channel", "BungeeCord");
        c.addComment("CrossServer.ServerDisplayNames",
                "Optional friendly display names shown in GUI and messages (supports & color codes).",
                "Keys must match each backend's CrossServer.ServerName (Velocity/BungeeCord ID).");
        crossServerDisplayNames.clear();
        if (c.getC().isConfigurationSection("CrossServer.ServerDisplayNames")) {
            ConfigurationSection sec = c.getC().getConfigurationSection("CrossServer.ServerDisplayNames");
            if (sec != null) {
                for (String key : sec.getKeys(false)) {
                    String val = c.get("CrossServer.ServerDisplayNames." + key, sec.getString(key, key));
                    if (val != null && !val.trim().isEmpty()) {
                        crossServerDisplayNames.put(key.trim().toLowerCase(), val.trim());
                    }
                }
            }
        } else if (crossServerName != null && !crossServerName.trim().isEmpty()) {
            String defVal = c.get("CrossServer.ServerDisplayNames." + crossServerName, crossServerName);
            if (defVal != null && !defVal.trim().isEmpty()) {
                crossServerDisplayNames.put(crossServerName.trim().toLowerCase(), defVal.trim());
            }
        }

        c.addComment("ResidenceGui", "Interactive Residence Browser & Management GUI (/res gui), inspired by ResidenceList.");
        residenceGuiEnabled = c.get("ResidenceGui.Enabled", true);
        c.addComment("ResidenceGui.OpenOnListCommand", "When enabled, /res list and /res listall open the Residence GUI directly for players.",
                "Use '/res list text' or '/res listall text' (or run from console) to keep the classic chat text list.");
        residenceGuiOpenOnListCommand = c.get("ResidenceGui.OpenOnListCommand", true);
        residenceGuiDefaultIcon = c.get("ResidenceGui.DefaultIcon", "OAK_SIGN");
        residenceGuiShowHiddenToOwner = c.get("ResidenceGui.ShowHiddenToOwner", true);
        residenceGuiAllowLike = c.get("ResidenceGui.AllowLike", true);
        residenceGuiAllowPin = c.get("ResidenceGui.AllowPin", true);
        residenceGuiShowCrossServer = c.get("ResidenceGui.ShowCrossServer", true);

        c.addComment("Redis",
                "選配的 Redis Pub/Sub 跨服即時匯流排（加速領地索引、額度、歸還與拍賣同步）。",
                "停用、連不上或斷線時會自動靜默退回 MariaDB 輪詢，不影響任何功能。");
        redisEnabled = c.get("Redis.Enabled", false);
        redisHost = c.get("Redis.Host", "localhost");
        redisPort = c.get("Redis.Port", 6379);
        redisPassword = c.get("Redis.Password", "");
        redisDatabase = Math.max(0, c.get("Redis.Database", 0));
        redisChannelPrefix = c.get("Redis.ChannelPrefix", "residence:");
        redisTimeoutMs = Math.max(500, c.get("Redis.TimeoutMs", 3000));

        c.addComment("Auction",
                "保管領地與玩家領地喊價拍賣系統設定（需啟用經濟系統與資料庫儲存）。");
        auctionEnabled = c.get("Auction.Enabled", true);
        auctionDefaultMinIncrement = Math.max(1D, c.get("Auction.DefaultMinIncrement", 100D));
        auctionMinStartPrice = Math.max(1D, c.get("Auction.MinStartPrice", 100D));
        auctionFeePercent = Math.max(0D, Math.min(100D, c.get("Auction.FeePercent", 10D)));
        auctionMinDurationMinutes = Math.max(1, c.get("Auction.MinDurationMinutes", 60));
        auctionMaxDurationHours = Math.max(1, c.get("Auction.MaxDurationHours", 336));
        auctionAntiSnipeSeconds = Math.max(0, c.get("Auction.AntiSnipeSeconds", 60));
        auctionAntiSnipeExtendSeconds = Math.max(0, c.get("Auction.AntiSnipeExtendSeconds", 60));
        auctionMaxAntiSnipeExtensions = Math.max(0, c.get("Auction.MaxAntiSnipeExtensions", 30));
        auctionRelistCooldownHours = Math.max(0, c.get("Auction.RelistCooldownHours", 24));
        auctionMaxActivePerPlayer = Math.max(1, c.get("Auction.MaxActivePerPlayer", 3));
        auctionAnnounceBiddersOnCancel = c.get("Auction.AnnounceBiddersOnCancel", true);
        auctionBroadcastEnabled = c.get("Auction.BroadcastEnabled", true);
        auctionStaffBypassPermission = c.get("Auction.StaffBypassPermission", "residence.auction.staff");
        auctionDiscordEnabled = c.get("Auction.Discord.Enabled", true);
        auctionDiscordChannel = c.get("Auction.Discord.Channel", "auction");

        c.addComment("Discord",
                "DiscordSRV 選配連動設定（不需在 plugin.yml 加入 softdepend，有安裝 DiscordSRV 時自動啟用）。");
        discordEnabled = c.get("Discord.Enabled", true);
        discordChannel = c.get("Discord.Channel", "residence");
        discordAdminChannel = c.get("Discord.AdminChannel", "residence-admin");
        discordDmEnabled = c.get("Discord.DirectMessage.Enabled", true);
        discordEventCreate = c.get("Discord.Events.Create", true);
        discordEventDelete = c.get("Discord.Events.Delete", true);
        discordEventOwnerChange = c.get("Discord.Events.OwnerChange", true);
        discordEventRaid = c.get("Discord.Events.Raid", true);
        discordEventLagAlert = c.get("Discord.Events.LagAlert", true);
        discordEventAdminAction = c.get("Discord.Events.AdminAction", true);
        discordRateLimitSeconds = Math.max(0, c.get("Discord.RateLimitSeconds", 3));

        c.addComment("LagScanner",
                "領地負載熱點掃描器（/res lagcheck）分級門檻。");
        lagScannerWarnScore = Math.max(10, c.get("LagScanner.WarnScore", 50));
        lagScannerCriticalScore = Math.max(lagScannerWarnScore + 10, c.get("LagScanner.CriticalScore", 120));

        c.save();
        applyGlobalFlagStates();
    }

    public static void applyGlobalFlagStates(Collection<Flags> yamlDisabledFlags, boolean bankEnabled) {
        for (Flags one : Flags.values()) {
            one.setGlobalyEnabled(true);
        }
        if (yamlDisabledFlags != null) {
            for (Flags disabled : yamlDisabledFlags) {
                if (disabled != null) {
                    disabled.setGlobalyEnabled(false);
                }
            }
        }
        if (!bankEnabled) {
            Flags.bank.setGlobalyEnabled(false);
        }
    }

    public void applyGlobalFlagStates() {
        applyGlobalFlagStates(this.yamlDisabledFlags, this.isBankEnabled());
    }

    public void loadFlags() {
        FileConfiguration flags = YamlConfiguration.loadConfiguration(new File(plugin.dataFolder, "flags.yml"));

        Set<Flags> nextDisabled = new HashSet<Flags>();
        if (flags.isList("Global.TotalFlagDisabling")) {
            List<String> globalDisable = flags.getStringList("Global.TotalFlagDisabling");
            for (String fl : globalDisable) {
                Flags flag = Flags.getFlag(fl);
                if (flag != null) {
                    nextDisabled.add(flag);
                }
            }
        }
        this.yamlDisabledFlags = nextDisabled;
        applyGlobalFlagStates();

        globalCreatorDefaults = FlagPermissions.parseFromConfigNode("CreatorDefault", flags.getConfigurationSection("Global"));
        globalRentedDefaults = FlagPermissions.parseFromConfigNode("RentedDefault", flags.getConfigurationSection("Global"));
        globalResidenceDefaults = FlagPermissions.parseFromConfigNode("ResidenceDefault", flags.getConfigurationSection("Global"));
        loadGroups();
    }

    public void loadGroups() {
        FileConfiguration groups = YamlConfiguration.loadConfiguration(new File(plugin.dataFolder, "groups.yml"));
        ConfigurationSection node = groups.getConfigurationSection("Global.GroupDefault");
        if (node != null) {
            Set<String> keys = node.getConfigurationSection(defaultGroup).getKeys(false);
            if (keys != null) {
                for (String key : keys) {
                    globalGroupDefaults.put(key, FlagPermissions.parseFromConfigNodeAsList(defaultGroup, "false"));
                }
            }
        }
    }

    public World getWorld(String name) {
        name = name.replace("_", "").replace(".", "");
        for (World one : Bukkit.getWorlds()) {
            if (one.getName().replace("_", "").replace(".", "").equalsIgnoreCase(name))
                return one;
        }
        return null;
    }

    public boolean isGlobalChatEnabled() {
        return GlobalChatEnabled;
    }

    public boolean isGlobalChatSelfModify() {
        return GlobalChatSelfModify;
    }

    public String getGlobalChatFormat() {
        return GlobalChatFormat;
    }

    public int getRentInformDelay() {
        return RentInformDelay;
    }

    public int getRentInformBefore() {
        return RentInformBefore;
    }

    public boolean isRentAllowAutoPay() {
        return RentAllowAutoPay;
    }

    public boolean isRentPlayerAutoPay() {
        return RentPlayerAutoPay;
    }

    public boolean isRentStayInMarket() {
        return RentStayInMarket;
    }

    public boolean isSellSubzone() {
        return SellSubzone;
    }

    public boolean isRentAllowRenewing() {
        return RentAllowRenewing;
    }

    public boolean isRentPreventRemoval() {
        return RentPreventRemoval;
    }

    public boolean isRentInformOnEnding() {
        return RentInformOnEnding;
    }

    public boolean isTNTExplodeBelow() {
        return TNTExplodeBelow;
    }

    public int getTNTExplodeBelowLevel() {
        return TNTExplodeBelowLevel;
    }

    public boolean isCreeperExplodeBelow() {
        return CreeperExplodeBelow;
    }

    public int getCreeperExplodeBelowLevel() {
        return CreeperExplodeBelowLevel;
    }

    @Deprecated
    public boolean useVisualizer() {
        return VisualizerConfig.isShow();
    }

    @Deprecated
    public int getVisualizerRange() {
        return VisualizerConfig.getRange();
    }

    @Deprecated
    public int getVisualizerShowFor() {
        return VisualizerConfig.getShowForMs();
    }

    public int getNewPlayerRangeX() {
        return NewPlayerRangeX;
    }

    public int getNewPlayerRangeY() {
        return NewPlayerRangeY;
    }

    public int getNewPlayerRangeZ() {
        return NewPlayerRangeZ;
    }

    @Deprecated
    public int getVisualizerRowSpacing() {
        return (int) VisualizerConfig.getRowSpacing();
    }

    @Deprecated
    public int getVisualizerCollumnSpacing() {
        return (int) VisualizerConfig.getCollumnSpacing();
    }

    @Deprecated
    public int getVisualizerSkipBy() {
        return VisualizerConfig.getSkipBy();
    }

    @Deprecated
    public int getVisualizerUpdateInterval() {
        return VisualizerConfig.getUpdateInterval();
    }

    @Deprecated
    public CMIParticle getSelectedFrame() {
        return VisualizerConfig.getBaseEffect().getFrame().getParticle();
    }

    @Deprecated
    public CMIParticle getSelectedSides() {
        return VisualizerConfig.getBaseEffect().getSides().getParticle();
    }

    @Deprecated
    public CMIParticle getOverlapFrame() {
        return VisualizerConfig.getErrorEffect().getFrame().getParticle();
    }

    @Deprecated
    public CMIParticle getOverlapSides() {
        return VisualizerConfig.getErrorEffect().getSides().getParticle();
    }

    @Deprecated
    public CMIParticle getSelectedSpigotFrame() {
        return VisualizerConfig.getBaseEffect().getFrame().getParticle();
    }

    @Deprecated
    public CMIParticle getSelectedSpigotSides() {
        return VisualizerConfig.getBaseEffect().getSides().getParticle();
    }

    @Deprecated
    public CMIParticle getOverlapSpigotFrame() {
        return VisualizerConfig.getErrorEffect().getFrame().getParticle();
    }

    @Deprecated
    public CMIParticle getOverlapSpigotSides() {
        return VisualizerConfig.getErrorEffect().getSides().getParticle();
    }

    public int getTeleportDelay() {
        return TeleportDelay;
    }

    public boolean isTeleportTitleMessage() {
        return TeleportTitleMessage;
    }

    public String getDefaultGroup() {
        return defaultGroup;
    }

    public String getResidenceNameRegex() {
        return namefix;
    }

    public int getResidenceNameLength() {
        return nameLength;
    }

    public boolean isExtraEnterMessage() {
        return ExtraEnterMessage;
    }

    public boolean enableEconomy() {
        return enableEconomy && plugin.getEconomyManager() != null;
    }

    public boolean enabledRentSystem() {
        return enableRentSystem && enableEconomy();
    }

    public boolean useLeases() {
        return useLeases;
    }

    public boolean useResMoneyBack() {
        return ResMoneyBack;
    }

    public boolean allowAdminsOnly() {
        return adminsOnly;
    }

    public boolean allowEmptyResidences() {
        return allowEmptyResidences;
    }

    public boolean isNoLava() {
        return NoLava;
    }

    public boolean isNoWater() {
        return NoWater;
    }

    public boolean isNoLavaPlace() {
        return NoLavaPlace;
    }

    public boolean isBlockFall() {
        return useBlockFall;
    }

    public boolean isNoWaterPlace() {
        return NoWaterPlace;
    }

    public Set<Material> getLwcMatList() {
        return LwcMatList;
    }

    public boolean isRemoveLwcOnUnrent() {
        return LwcOnUnrent;
    }

    public boolean isRemoveLwcOnBuy() {
        return LwcOnBuy;
    }

    public boolean isRemoveLwcOnDelete() {
        return LwcOnDelete;
    }

    public boolean isBankEnabled() {
        return bankEnabled;
    }

    public boolean isUseResidenceFileClean() {
        return AutoCleanUp;
    }

    public int getResidenceFileCleanDays() {
        return AutoCleanUpDays;
    }

    public boolean isAutoCleanUpRegenerate() {
        return AutoCleanUpRegenerate;
    }

    public boolean isAutoCleanDetailsOnUnknown() {
        return AutoCleanDetailsOnUnknown;
    }

    public boolean isUseClean() {
        return UseClean;
    }

    public boolean isPvPFlagPrevent() {
        return PvPFlagPrevent;
    }

    public boolean isBlockAnyTeleportation() {
        return BlockAnyTeleportation;
    }

    @Deprecated
    public int getInfoToolID() {
        return -1;
    }

    @Deprecated
    public CMIMaterial getInfoTool() {
        return SelectionManager.getInfoTool();
    }

    @Deprecated
    public CMIMaterial getSelectionTool() {
        return SelectionManager.getTool();
    }

    @Deprecated
    public int getSelectionTooldID() {
        return -1;
    }

    public boolean getOpsAreAdmins() {
        return adminOps;
    }

    public boolean getAdminFullAccess() {
        return AdminFullAccess;
    }

    public String getMultiworldPlugin() {
        return multiworldPlugin;
    }

    public boolean autoRenewLeases() {
        return leaseAutoRenew;
    }

    public boolean isShortInfoUse() {
        return ShortInfoUse;
    }

    public boolean isOnlyLike() {
        return OnlyLike;
    }

    public int getRentCheckInterval() {
        return rentCheckInterval;
    }

    public int getChatPrefixLength() {
        return chatPrefixLength;
    }

    public int getLeaseCheckInterval() {
        return leaseCheckInterval;
    }

    public int getAutoSaveInterval() {
        return autoSaveInt;
    }

    // backup stuff
    public boolean BackupAutoCleanUpUse() {
        return BackupAutoCleanUpUse;
    }

    public int BackupAutoCleanUpDays() {
        return BackupAutoCleanUpDays;
    }

    public boolean UseZipBackup() {
        return UseZipBackup;
    }

    public boolean BackupWorldFiles() {
        return BackupWorldFiles;
    }

    public boolean BackupforsaleFile() {
        return BackupforsaleFile;
    }

    public boolean BackupleasesFile() {
        return BackupleasesFile;
    }

    public boolean BackuppermlistsFile() {
        return BackuppermlistsFile;
    }

    public boolean BackuprentFile() {
        return BackuprentFile;
    }

    public boolean BackupflagsFile() {
        return BackupflagsFile;
    }

    public boolean BackupgroupsFile() {
        return BackupgroupsFile;
    }

    public boolean BackupconfigFile() {
        return BackupconfigFile;
    }
    // backup stuff

    public int getFlowLevel() {
        return FlowLevel;
    }

    public int getPlaceLevel() {
        return PlaceLevel;
    }

    public int getBlockFallLevel() {
        return BlockFallLevel;
    }

    public int getCleanLevel() {
        return CleanLevel;
    }

    public boolean flagsInherit() {
        return flagsInherit;
    }

    public boolean isIgnoreGroupedFlagAcess() {
        return ignoreGroupedFlagAcess;
    }

    public boolean chatEnabled() {
        return chatEnable;
    }

    public boolean useActionBarOnSelection() {
        return ActionBarOnSelection;
    }

    public CMIChatColor getChatColor() {
        return chatColor;
    }

    public int getMinMoveUpdateInterval() {
        return minMoveUpdate;
    }

    public int getVoteRangeFrom() {
        return VoteRangeFrom;
    }

    public int getHealInterval() {
        return HealInterval;
    }

    public int getFeedInterval() {
        return FeedInterval;
    }

    public int getSafeZoneInterval() {
        return SafeZoneInterval;
    }

    public int getVoteRangeTo() {
        return VoteRangeTo;
    }

    public FlagPermissions getGlobalCreatorDefaultFlags() {
        return globalCreatorDefaults;
    }

    public FlagPermissions getGlobalRentedDefaultFlags() {
        return globalRentedDefaults;
    }

    public FlagPermissions getGlobalResidenceDefaultFlags() {
        return globalResidenceDefaults;
    }

    public Map<String, FlagPermissions> getGlobalGroupDefaultFlags() {
        return globalGroupDefaults;
    }

    public String getLanguage() {
        return language;
    }

    public String getDefaultWorld() {
        return DefaultWorld;
    }

    public String getDateFormat() {
        return DateFormat;
    }

    public String getDateFormatShort() {
        return DateFormatShort;
    }

    public String getTimeZone() {
        return TimeZone;
    }

    public boolean preventRentModify() {
        return preventBuildInRent;
    }

    public boolean isPreventSubZoneRemoval() {
        return PreventSubZoneRemoval;
    }

    public boolean stopOnSaveError() {
        return stopOnSaveError;
    }

    public boolean showIntervalMessages() {
        return showIntervalMessages;
    }

    public boolean ShowNoobMessage() {
        return ShowNoobMessage;
    }

    public boolean isNewPlayerUse() {
        return NewPlayerUse;
    }

    public boolean isNewPlayerFree() {
        return NewPlayerFree;
    }

    public boolean isNewPlayerCommandFree() {
        return NewPlayerCommandFree;
    }

    public boolean enableSpout() {
        return spoutEnable;
    }

    public boolean AutoMobRemoval() {
        return AutoMobRemoval;
    }

    public int AutoMobRemovalInterval() {
        return AutoMobRemovalInterval;
    }

    public boolean enableLeaseMoneyAccount() {
        return enableLeaseMoneyAccount;
    }

    public boolean CouldronCompatibility() {
        return Couldroncompatibility;
    }

    public boolean debugEnabled() {
        return enableDebug;
    }

    @Deprecated
    public boolean isSelectionIgnoreY() {
        return SelectionManager.isIgnoreY();
    }

    @Deprecated
    public boolean isSelectionIgnoreYInSubzone() {
        return SelectionManager.isIgnoreYInSubzone();
    }

    @Deprecated
    public boolean isNoCostForYBlocks() {
        return SelectionManager.isNoCostForYBlocks();
    }

    public boolean versionCheck() {
        return versionCheck;
    }

//    public boolean isUUIDConvertion() {
//        return UUIDConvertion;
//    }
//
//    public boolean isOfflineMode() {
//        return OfflineMode;
//    }

    public Set<Material> getCustomContainers() {
        return customContainers;
    }

    public Set<Material> getCustomBothClick() {
        return customBothClick;
    }

    public Set<Material> getCustomRightClick() {
        return customRightClick;
    }

    public Set<Material> getCleanBlocks() {
        return CleanBlocks;
    }

    public List<String> getNoFlowWorlds() {
        return NoFlowWorlds;
    }

    public List<String> getAutoCleanUpWorlds() {
        return AutoCleanUpWorlds;
    }

    public List<String> getNoPlaceWorlds() {
        return NoPlaceWorlds;
    }

    public List<String> getBlockFallWorlds() {
        return BlockFallWorlds;
    }

    @Deprecated
    public List<String> getNegativePotionEffects() {
        return NegativePotionEffects;
    }

    @Deprecated
    public List<String> getNegativeLingeringPotionEffects() {
        return NegativeLingeringPotionEffects;
    }

    public List<String> getCleanWorlds() {
        return CleanWorlds;
    }

    public List<String> getProtectedFlagsList() {
        return FlagsList;
    }

    public boolean getEnforceAreaInsideArea() {
        return enforceAreaInsideArea;
    }

    public List<RandomTeleport> getRandomTeleport() {
        return RTeleport;
    }

    public int getrtCooldown() {
        return rtCooldown;
    }

    public Location getKickLocation() {
        return KickLocation;
    }

    public Location getFlyLandLocation() {
        return FlyLandLocation;
    }

    public int getrtMaxTries() {
        return rtMaxTries;
    }

    public boolean useFlagGUI() {
        return useFlagGUI;
    }

    @Deprecated
    public boolean BounceAnimation() {
        return VisualizerConfig.isBounceAnimation();
    }

    @Deprecated
    public int getVisualizerFrameCap() {
        return VisualizerConfig.getFrameCap();
    }

    @Deprecated
    public int getVisualizerSidesCap() {
        return VisualizerConfig.getSidesCap();
    }

    public Double getWalkSpeed1() {
        return WalkSpeed1;
    }

    public Double getWalkSpeed2() {
        return WalkSpeed2;
    }

    public int getItemPickUpDelay() {
        return ItemPickUpDelay;
    }

    public boolean isConsoleLogsShowFlagChanges() {
        return ConsoleLogsShowFlagChanges;
    }

    public EconomyType getEconomyType() {
        return VaultEconomy;
    }

    public boolean isCanTeleportIncludeOwner() {
        return CanTeleportIncludeOwner;
    }

    public GenMessageType getGeneralMessageType() {
        return GeneralMessageType;
    }

    public List<String> getMessageType() {
        return MessageType;
    }

    public int getFlagDenyMessageCooldown() {
        return FlagDenyMessageCooldown;
    }

    @Deprecated
    public boolean isEnterAnimation() {
        return VisualizerConfig.isEnterAnimation();
    }

    public boolean isDeductFromBank() {
        return DeductFromBank;
    }

    public boolean isDeductFromBankThenPlayer() {
        return DeductFromBankThenPlayer;
    }

    public ItemStack getGuiBottonStates(FlagState state) {
        return guiBottonStates.get(state);
    }

    @Deprecated
    public int getSelectionNetherHeight() {
        return SelectionManager.getNetherHeight();
    }

    public boolean isInfoExcludeDFlags() {
        return InfoExcludeDFlags;
    }

    public boolean isChatListening() {
        return chatListening;
    }

    public boolean isLoadEveryWorld() {
        return LoadEveryWorld;
    }

    public boolean isARCCheckCollision() {
        return ARCCheckCollision;
    }

    public String ARCIncrementFormat() {
        return ARCIncrementFormat;
    }

    public int getARCSizePercentage() {
        return ARCSizePercentage;
    }

    public int getARCSizeMin() {
        return ARCSizeMin;
    }

    public int getARCSizeMax() {
        return ARCSizeMax;
    }

    public boolean isARCSizeEnabled() {
        return ARCSizeEnabled;
    }

    public boolean isARCOldMethod() {
        return ARCOldMethod;
    }

    public boolean isChargeOnCreation() {
        return chargeOnCreation;
    }

    public boolean isChargeOnExpansion() {
        return chargeOnExpansion;
    }

    public boolean isChargeOnAreaAdd() {
        return chargeOnAreaAdd;
    }

    public int getAntiGreefRangeGaps(String worldName) {
        if (AntiGreefRangeGaps.isEmpty() || worldName == null)
            return 0;
        Integer specific = AntiGreefRangeGaps.get(worldName.toLowerCase());
        if (specific != null)
            return specific;
        Integer all = AntiGreefRangeGaps.get("all");
        if (all != null)
            return all;
        return 0;
    }

    public boolean isARCRatioInform() {
        return ARCRatioInform;
    }

    public int getARCRatioValue() {
        return ARCRatioValue;
    }

    public boolean isARCRatioConfirmation() {
        return ARCRatioConfirmation;
    }

    @Deprecated
    public boolean isWorldEditIntegration() {
        return SelectionManager.isWorldEditIntegration();
    }

    public int getSignsMaxPerResidence() {
        return SignsMaxPerResidence;
    }

    public boolean isResBankBack() {
        return ResBankBack;
    }

    public boolean isAutoCleanTrasnferToUser() {
        return AutoCleanTrasnferToUser;
    }

    public String getAutoCleanUserName() {
        return AutoCleanUserName;
    }

    public boolean isAutoCleanKeepFlags() {
        return autoCleanKeepFlags;
    }

    public boolean isAutoCleanRestoreOnReturn() {
        return autoCleanRestoreOnReturn;
    }

    public boolean isKeepFlagsOnOwnerTransfer() {
        return keepFlagsOnOwnerTransfer;
    }

    public boolean isDisableResidenceCreation() {
        return DisableResidenceCreation;
    }

    public List<String> getTeleportBlockedWorlds() {
        return TeleportBlockedWorlds;
    }

    public boolean getHopperCrossResidenceCheck() {
        return HopperCrossResidenceCheck;
    }

    public boolean getAutoMobRemovalIgnoreNamedMobs() {
        return AutoMobRemovalIgnoreNamedMobs;
    }

    private StorageType storageType = StorageType.YAML;
    private String storageSqliteFile = "Save/residence.db";
    private String storageHost = "localhost";
    private int storagePort = 3306;
    private String storageDatabase = "residence";
    private String storageUsername = "root";
    private String storagePassword = "";
    private String storageTablePrefix = "res_";
    private String storageParameters = "useSSL=false&autoReconnect=true&characterEncoding=utf8";
    private boolean storageSyncWithYamlBackup = false;

    private boolean crossServerEnabled = false;
    private String crossServerName = "survival-1";
    private int crossServerSyncInterval = 15;
    private boolean crossServerGlobalLimit = true;
    private int crossServerTeleportTimeout = 30;
    private String crossServerChannel = "BungeeCord";
    private final Map<String, String> crossServerDisplayNames = new HashMap<>();

    private boolean residenceGuiEnabled = true;
    private boolean residenceGuiOpenOnListCommand = true;
    private String residenceGuiDefaultIcon = "OAK_SIGN";
    private boolean residenceGuiShowHiddenToOwner = true;
    private boolean residenceGuiAllowLike = true;
    private boolean residenceGuiAllowPin = true;
    private boolean residenceGuiShowCrossServer = true;

    public StorageType getStorageType() {
        return storageType;
    }

    public String getStorageSqliteFile() {
        return storageSqliteFile;
    }

    public String getStorageHost() {
        return storageHost;
    }

    public int getStoragePort() {
        return storagePort;
    }

    public String getStorageDatabase() {
        return storageDatabase;
    }

    public String getStorageUsername() {
        return storageUsername;
    }

    public String getStoragePassword() {
        return storagePassword;
    }

    public String getStorageTablePrefix() {
        return storageTablePrefix;
    }

    public String getStorageParameters() {
        return storageParameters;
    }

    public boolean isStorageSyncWithYamlBackup() {
        return storageSyncWithYamlBackup;
    }

    public boolean isCrossServerEnabled() {
        return crossServerEnabled;
    }

    public String getCrossServerName() {
        return crossServerName;
    }

    public int getCrossServerSyncInterval() {
        return crossServerSyncInterval;
    }

    public boolean isCrossServerGlobalLimit() {
        return crossServerGlobalLimit;
    }

    public int getCrossServerTeleportTimeout() {
        return crossServerTeleportTimeout;
    }

    public String getCrossServerChannel() {
        return crossServerChannel;
    }

    public String getCrossServerDisplayName(String serverName) {
        if (serverName == null || serverName.trim().isEmpty())
            return "";
        String custom = crossServerDisplayNames.get(serverName.trim().toLowerCase());
        return (custom != null && !custom.isEmpty()) ? custom : serverName;
    }

    public boolean matchesCrossServerName(String query, String serverName) {
        if (query == null || serverName == null)
            return false;
        if (query.equalsIgnoreCase(serverName))
            return true;
        String plainDisplay = CMIChatColor.stripColor(CMIChatColor.translate(getCrossServerDisplayName(serverName)));
        return plainDisplay != null && plainDisplay.equalsIgnoreCase(query);
    }

    public boolean isResidenceGuiEnabled() {
        return residenceGuiEnabled;
    }

    public boolean isResidenceGuiOpenOnListCommand() {
        return residenceGuiOpenOnListCommand;
    }

    public String getResidenceGuiDefaultIcon() {
        return residenceGuiDefaultIcon;
    }

    public boolean isResidenceGuiShowHiddenToOwner() {
        return residenceGuiShowHiddenToOwner;
    }

    public boolean isResidenceGuiAllowLike() {
        return residenceGuiAllowLike;
    }

    public boolean isResidenceGuiAllowPin() {
        return residenceGuiAllowPin;
    }

    public boolean isResidenceGuiShowCrossServer() {
        return residenceGuiShowCrossServer;
    }

    // Redis 跨服即時匯流排設定欄位
    private boolean redisEnabled = false;
    private String redisHost = "localhost";
    private int redisPort = 6379;
    private String redisPassword = "";
    private int redisDatabase = 0;
    private String redisChannelPrefix = "residence:";
    private int redisTimeoutMs = 3000;

    // 領地拍賣系統設定欄位
    private boolean auctionEnabled = true;
    private double auctionDefaultMinIncrement = 100D;
    private double auctionMinStartPrice = 100D;
    private double auctionFeePercent = 10D;
    private int auctionMinDurationMinutes = 60;
    private int auctionMaxDurationHours = 336;
    private int auctionAntiSnipeSeconds = 60;
    private int auctionAntiSnipeExtendSeconds = 60;
    private int auctionMaxAntiSnipeExtensions = 30;
    private int auctionRelistCooldownHours = 24;
    private int auctionMaxActivePerPlayer = 3;
    private boolean auctionAnnounceBiddersOnCancel = true;
    private boolean auctionBroadcastEnabled = true;
    private String auctionStaffBypassPermission = "residence.auction.staff";
    private boolean auctionDiscordEnabled = true;
    private String auctionDiscordChannel = "auction";

    public boolean isRedisEnabled() {
        return redisEnabled;
    }

    public String getRedisHost() {
        return redisHost;
    }

    public int getRedisPort() {
        return redisPort;
    }

    public String getRedisPassword() {
        return redisPassword;
    }

    public int getRedisDatabase() {
        return redisDatabase;
    }

    public String getRedisChannelPrefix() {
        return redisChannelPrefix;
    }

    public int getRedisTimeoutMs() {
        return redisTimeoutMs;
    }

    public boolean isAuctionEnabled() {
        return auctionEnabled;
    }

    public double getAuctionDefaultMinIncrement() {
        return auctionDefaultMinIncrement;
    }

    public double getAuctionMinStartPrice() {
        return auctionMinStartPrice;
    }

    public double getAuctionFeePercent() {
        return auctionFeePercent;
    }

    public int getAuctionMinDurationMinutes() {
        return auctionMinDurationMinutes;
    }

    public int getAuctionMaxDurationHours() {
        return auctionMaxDurationHours;
    }

    public boolean isDiscordEnabled() {
        return discordEnabled;
    }

    public void setDiscordEnabled(boolean discordEnabled) {
        this.discordEnabled = discordEnabled;
    }

    public String getDiscordChannel() {
        return discordChannel;
    }

    public String getDiscordAdminChannel() {
        return discordAdminChannel;
    }

    public boolean isDiscordDmEnabled() {
        return discordDmEnabled;
    }

    public void setDiscordDmEnabled(boolean discordDmEnabled) {
        this.discordDmEnabled = discordDmEnabled;
    }

    public boolean isDiscordEventCreate() {
        return discordEventCreate;
    }

    public boolean isDiscordEventDelete() {
        return discordEventDelete;
    }

    public boolean isDiscordEventOwnerChange() {
        return discordEventOwnerChange;
    }

    public boolean isDiscordEventRaid() {
        return discordEventRaid;
    }

    public boolean isDiscordEventLagAlert() {
        return discordEventLagAlert;
    }

    public boolean isDiscordEventAdminAction() {
        return discordEventAdminAction;
    }

    public int getDiscordRateLimitSeconds() {
        return discordRateLimitSeconds;
    }

    public int getLagScannerWarnScore() {
        return lagScannerWarnScore;
    }

    public int getLagScannerCriticalScore() {
        return lagScannerCriticalScore;
    }

    public int getAuctionAntiSnipeSeconds() {
        return auctionAntiSnipeSeconds;
    }

    public int getAuctionAntiSnipeExtendSeconds() {
        return auctionAntiSnipeExtendSeconds;
    }

    public int getAuctionMaxAntiSnipeExtensions() {
        return auctionMaxAntiSnipeExtensions;
    }

    public int getAuctionRelistCooldownHours() {
        return auctionRelistCooldownHours;
    }

    public int getAuctionMaxActivePerPlayer() {
        return auctionMaxActivePerPlayer;
    }

    public boolean isAuctionAnnounceBiddersOnCancel() {
        return auctionAnnounceBiddersOnCancel;
    }

    public boolean isAuctionBroadcastEnabled() {
        return auctionBroadcastEnabled;
    }

    public String getAuctionStaffBypassPermission() {
        return auctionStaffBypassPermission;
    }

    public boolean isAuctionDiscordEnabled() {
        return auctionDiscordEnabled;
    }

    public String getAuctionDiscordChannel() {
        return auctionDiscordChannel;
    }

    public com.bekvon.bukkit.residence.auction.core.AuctionPolicy getAuctionPolicy() {
        return new com.bekvon.bukkit.residence.auction.core.AuctionPolicy(
                Math.round(auctionDefaultMinIncrement),
                Math.round(auctionMinStartPrice),
                (int) Math.round(auctionFeePercent),
                auctionMinDurationMinutes,
                auctionMaxDurationHours,
                auctionAntiSnipeSeconds,
                auctionAntiSnipeExtendSeconds,
                auctionMaxAntiSnipeExtensions,
                auctionRelistCooldownHours,
                auctionMaxActivePerPlayer);
    }

//    public int getTownMinRange() {
//	return TownMinRange;
//    }
//
//    public boolean isTownEnabled() {
//	return TownEnabled;
//    }
}