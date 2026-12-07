package com.bekvon.bukkit.residence.utils;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Bukkit;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.BossBarInfo;
import com.bekvon.bukkit.residence.compat.BossBarManager;
import com.bekvon.bukkit.residence.compat.CMIActionBar;
import com.bekvon.bukkit.residence.containers.Flags;
import com.bekvon.bukkit.residence.event.ResidenceChangedEvent;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.protection.FlagPermissions.FlagCombo;
import com.bekvon.bukkit.residence.protection.ResidencePermissions;

/**
 * 即時領地 HUD 狀態列管理員：支援 ActionBar 與 BossBar 雙模式，事件驅動零輪詢。
 */
public final class ResidenceHudManager implements Listener {

    public static final String HUD_BAR_NAME = "res_hud";

    public enum HudMode {
        OFF("關閉"),
        ACTIONBAR("ActionBar 快捷列"),
        BOSSBAR("BossBar 頂部狀態條");

        private final String displayName;

        HudMode(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public HudMode next() {
            HudMode[] vals = values();
            return vals[(ordinal() + 1) % vals.length];
        }
    }

    private final Residence plugin;
    private final Map<UUID, HudMode> modes = new ConcurrentHashMap<>();

    public ResidenceHudManager(Residence plugin) {
        this.plugin = plugin;
    }

    public HudMode getMode(UUID uuid) {
        if (uuid == null)
            return HudMode.OFF;
        return modes.getOrDefault(uuid, HudMode.OFF);
    }

    public void setMode(Player player, HudMode mode) {
        if (player == null)
            return;
        HudMode effective = mode == null ? HudMode.OFF : mode;
        if (effective == HudMode.OFF) {
            modes.remove(player.getUniqueId());
            BossBarManager.getInstance().removeBossBar(player, HUD_BAR_NAME);
            return;
        }
        modes.put(player.getUniqueId(), effective);
        if (effective != HudMode.BOSSBAR) {
            BossBarManager.getInstance().removeBossBar(player, HUD_BAR_NAME);
        }
        ClaimedResidence current = plugin.getResidenceManager().getByLoc(player.getLocation());
        render(player, current);
    }

    public HudMode cycleMode(Player player) {
        HudMode next = getMode(player != null ? player.getUniqueId() : null).next();
        setMode(player, next);
        return next;
    }

    public void clearAll() {
        for (UUID uuid : modes.keySet()) {
            Player p = Bukkit.getPlayer(uuid);
            if (p != null) {
                BossBarManager.getInstance().removeBossBar(p, HUD_BAR_NAME);
            }
        }
        modes.clear();
    }

    public void render(Player player, ClaimedResidence res) {
        if (player == null || !player.isOnline())
            return;
        if (plugin != null && plugin.isEnabled()) {
            com.bekvon.bukkit.residence.compat.Schedulers.CMIScheduler.runAtEntity(plugin, player, () -> {
                if (!player.isOnline())
                    return;
                HudMode mode = getMode(player.getUniqueId());
                if (mode == HudMode.OFF) {
                    BossBarManager.getInstance().removeBossBar(player, HUD_BAR_NAME);
                    return;
                }
                ClaimedResidence liveRes = res != null ? res : plugin.getResidenceManager().getByLoc(player.getLocation());
                renderNow(player, mode, liveRes);
            });
            return;
        }
        HudMode mode = getMode(player.getUniqueId());
        if (mode != HudMode.OFF) {
            renderNow(player, mode, res);
        }
    }

    private void renderNow(Player player, HudMode mode, ClaimedResidence res) {
        String text = formatHudText(player, res);
        if (mode == HudMode.ACTIONBAR) {
            CMIActionBar.send(player, text);
            return;
        }
        if (mode == HudMode.BOSSBAR) {
            BarColor color = resolveBarColor(player, res);
            BossBarInfo info = new BossBarInfo(player, HUD_BAR_NAME)
                    .setTitleOfBar(text)
                    .setColor(color)
                    .setStyle(BarStyle.SOLID)
                    .setPercentage(1.0);
            BossBarManager.getInstance().addBossBar(player, info);
        }
    }

    public static BarColor resolveBarColor(Player player, ClaimedResidence res) {
        if (res == null)
            return BarColor.GREEN;
        if (res.getPermissions().has(Flags.pvp, FlagCombo.OnlyTrue))
            return BarColor.RED;
        if (player != null && (res.isOwner(player) || res.getPermissions().playerHas(player, Flags.build, false)))
            return BarColor.GREEN;
        return BarColor.YELLOW;
    }

    public static String formatHudText(Player player, ClaimedResidence res) {
        if (res == null) {
            return "&a🌿 荒野（未圈地） &8| &7可自由建造與探索";
        }
        String breadcrumb = res.getName().replace(".", " &7› &e");
        String owner = res.getOwner();
        ResidencePermissions perms = res.getPermissions();
        boolean isOwner = player != null && res.isOwner(player);
        boolean canBuild = isOwner || (player != null && perms.playerHas(player, Flags.build, false));
        boolean canContainer = isOwner || (player != null && perms.playerHas(player, Flags.container, false));
        boolean pvpOn = perms.has(Flags.pvp, FlagCombo.OnlyTrue);

        return formatHudLine(breadcrumb, owner, isOwner, canBuild, canContainer, pvpOn);
    }

    public static String formatHudLine(String breadcrumb, String owner, boolean isOwner,
            boolean canBuild, boolean canContainer, boolean pvpOn) {
        String role = isOwner ? "&6★領主" : (canBuild ? "&a✔成員" : "&7訪客");
        String buildBadge = canBuild ? "&a✔建築" : "&c✖建築";
        String containerBadge = canContainer ? "&a✔容器" : "&c✖容器";
        String pvpBadge = pvpOn ? "&c⚔PvP開" : "&a🛡PvP關";
        return "&e🏡 " + breadcrumb + " &8| &7" + owner + " " + role
                + " &8| " + buildBadge + " " + containerBadge + " " + pvpBadge;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onResidenceChanged(ResidenceChangedEvent event) {
        Player player = event.getPlayer();
        if (player == null || getMode(player.getUniqueId()) == HudMode.OFF)
            return;
        render(player, event.getTo());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        modes.remove(event.getPlayer().getUniqueId());
    }
}
