package com.bekvon.bukkit.residence.selectionVisuals;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.selection.VisualizerConfig;

import com.bekvon.bukkit.residence.compat.CMIBlockWorldArea;
import com.bekvon.bukkit.residence.compat.CMIDebug;
import com.bekvon.bukkit.residence.compat.Version;

public class CuboidDisplayManager implements Listener {

    private static final double REMOVE_DISTANCE = 64.0;
    private static final double REMOVE_DISTANCE_SQUARED = REMOVE_DISTANCE * REMOVE_DISTANCE;
    private static double RECALCULATE_DISTANCE = VisualizerConfig.getUpdateRateByTravel();
    private static double RECALCULATE_DISTANCE_SQUARED = RECALCULATE_DISTANCE * RECALCULATE_DISTANCE;

    private static final Map<UUID, PlayerData> players = new HashMap<>();

    public static void register() {

        if (Version.isCurrentEqualOrLower(Version.v1_19_4))
            return;

        Bukkit.getPluginManager().registerEvents(new CuboidDisplayManager(), Residence.getInstance());
    }

    public static void updateVariables() {
        RECALCULATE_DISTANCE = VisualizerConfig.getUpdateRateByTravel();
        RECALCULATE_DISTANCE_SQUARED = RECALCULATE_DISTANCE * RECALCULATE_DISTANCE;
    }

    public static void add(Player player, List<CMIBlockWorldArea> areas, CuboidDisplayType type) {
        add(player, areas, type, type.getHideInSeconds(), type.getRange(), type.getGridSize());
    }

    public static void add(Player player, List<CMIBlockWorldArea> areas, CuboidDisplayType type, double hideInSeconds, int range, double gridSize) {

        PlayerData data = getPlayerData(player);

        List<CuboidDisplay> ls = getAreas(player, areas, type);

        for (CuboidDisplay display : ls) {

            display.removeAfter(hideInSeconds);
            display.setRange(range);
            display.setGridSize(gridSize);
            display.recalculate(false);
            if (!data.displays.contains(display)) {
                display.show();
                data.displays.add(display);
            }
        }
    }

    private static boolean sameArea(CMIBlockWorldArea first, CMIBlockWorldArea second) {
        if (first == second)
            return true;
        if (first == null || second == null)
            return false;
        return first.getWorld() != null && second.getWorld() != null
                && first.getWorld().getUUID() != null && first.getWorld().getUUID().equals(second.getWorld().getUUID())
                && first.isAreaWithinArea(second) && second.isAreaWithinArea(first);
    }

    public static void add(Player player, CMIBlockWorldArea area, CuboidDisplayType type, double hideInSeconds) {

        PlayerData data = getPlayerData(player);

        for (CuboidDisplay display : data.displays) {
            if (display.getType() == type && sameArea(display.getArea(), area))
                return;
        }
        CuboidDisplay display = new CuboidDisplay(player, area);
        display.setType(type);
        display.setEdgeMaterial(type.getEdgeMaterial());
        display.setSideMaterial(type.getSideMaterial());
        display.removeAfter(hideInSeconds);
        display.recalculate(false);
        display.show();

        data.displays.add(display);
    }

    public static void remove(Player player, CMIBlockWorldArea area) {
        PlayerData data = players.get(player.getUniqueId());

        if (data == null)
            return;

        Iterator<CuboidDisplay> iterator = data.displays.iterator();

        while (iterator.hasNext()) {
            CuboidDisplay display = iterator.next();

            if (display.getArea() != area)
                continue;

            display.clear();
            iterator.remove();
            break;
        }

        removeEmptyPlayer(player);
    }

    public static void removeAll(Player player) {
        if (player == null)
            return;
        removeAll(player.getUniqueId());
    }

    public static void removeAll(UUID uuid) {
        PlayerData data = players.remove(uuid);

        if (data == null)
            return;

        for (CuboidDisplay display : data.displays)
            display.clear();

        data.displays.clear();
    }

    public static void removeAllPlayerDisplays() {
        for (PlayerData data : players.values()) {
            for (CuboidDisplay display : data.displays) {
                display.clear();
            }
            data.displays.clear();
        }
        players.clear();
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!VisualizerConfig.isUseModernVersion()) {
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();

        if (to == null)
            return;

        if (from.getX() == to.getX() && from.getY() == to.getY() && from.getZ() == to.getZ()) {
            return;
        }

        if (players.isEmpty())
            return;

        Player player = event.getPlayer();
        PlayerData data = players.get(player.getUniqueId());

        if (data == null)
            return;

        if (from.getWorld() != to.getWorld())
            return;

        if (data.lastUpdateLocation != null && distanceSquared(data.lastUpdateLocation, to) < RECALCULATE_DISTANCE_SQUARED) {
            return;
        }

        data.lastUpdateLocation = to.clone();

        updatePlayer(player);
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        if (!VisualizerConfig.isUseModernVersion()) {
            return;
        }
        Player player = event.getPlayer();
        PlayerData data = players.get(player.getUniqueId());

        if (data == null)
            return;

        Location destination = event.getTo();

        if (destination == null)
            return;

        data.lastUpdateLocation = destination.clone();

        if (event.getFrom().getWorld() != destination.getWorld()) {
            clearDisplays(data);
            return;
        }

        updatePlayer(player);
    }

    @EventHandler
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        if (!VisualizerConfig.isUseModernVersion()) {
            return;
        }
        Player player = event.getPlayer();
        PlayerData data = players.get(player.getUniqueId());

        if (data == null)
            return;

        data.lastUpdateLocation = player.getLocation().clone();

        clearDisplays(data);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        if (!VisualizerConfig.isUseModernVersion()) {
            return;
        }
        removeAll(event.getPlayer());
    }

    public static void show(Player player, List<CMIBlockWorldArea> areas, List<CMIBlockWorldArea> errorAreas) {
        show(player, getAreas(player, areas, errorAreas));
    }

    private static List<CuboidDisplay> getAreas(Player player, List<CMIBlockWorldArea> areas, List<CMIBlockWorldArea> errorAreas) {
        return getAreas(player, areas, errorAreas, null);
    }

    private static List<CuboidDisplay> getAreas(Player player, List<CMIBlockWorldArea> areas, List<CMIBlockWorldArea> errorAreas, CuboidDisplayType type) {

        List<CuboidDisplay> cd = new ArrayList<>();

        cd.addAll(getAreas(player, areas, type == null ? CuboidDisplayType.SELECTION : type));
        cd.addAll(getAreas(player, errorAreas, type == null ? CuboidDisplayType.ERROR : type));

        return cd;
    }

    private static List<CuboidDisplay> getAreas(Player player, List<CMIBlockWorldArea> areas, CuboidDisplayType type) {

        List<CuboidDisplay> cd = new ArrayList<>();

        if (areas == null || areas.isEmpty())
            return cd;

        PlayerData playerData = getPlayerData(player);
        List<CuboidDisplay> existing = new ArrayList<>(playerData.displays);
        List<CMIBlockWorldArea> remaining = new ArrayList<>(areas);
        type = type == null ? CuboidDisplayType.SELECTION : type;

        for (CuboidDisplay one : existing) {
            if (one.getType() != type || !remaining.removeIf(area -> sameArea(one.getArea(), area)))
                continue;

            one.recalculate(true);
            one.removeAfter(type.getHideInSeconds());
            cd.add(one);
        }

        for (CMIBlockWorldArea area : remaining) {
            CuboidDisplay display = new CuboidDisplay(player, area);

            display.setType(type);

            display.setEdgeMaterial(type.getEdgeMaterial());
            display.setSideMaterial(type.getSideMaterial());

            display.removeAfter(type.getHideInSeconds());
            display.setLineThickness(type.getLineThickness());
            display.setGridSize(type.getGridSize());
            display.setRange(type.getRange());
            cd.add(display);
        }

        return cd;
    }

    public static void show(Player player, List<CuboidDisplay> cd) {
        PlayerData data = getPlayerData(player);

        if (cd.isEmpty())
            return;

        for (CuboidDisplay display : data.displays) {
            if (cd.contains(display))
                continue;

            display.clear();
        }

        data.displays.clear();
        data.lastUpdateLocation = player.getLocation().clone();

        for (CuboidDisplay area : cd) {
            area.show();
            data.displays.add(area);
        }

        updatePlayer(player);
    }

    private static void updatePlayer(Player player) {

        PlayerData data = players.get(player.getUniqueId());

        if (data == null)
            return;

        Location location = player.getLocation();

        Iterator<CuboidDisplay> iterator = data.displays.iterator();

        while (iterator.hasNext()) {

            CuboidDisplay display = iterator.next();

            if (display.getWorld() != location.getWorld()) {
                display.clear();
                iterator.remove();
                continue;
            }

            if (distanceSquaredToCuboid(location, display.getArea()) > REMOVE_DISTANCE_SQUARED) {

                display.clear();
                iterator.remove();
                continue;
            }

            display.recalculate(false);
        }

        removeEmptyPlayer(player);
    }

    private static double distanceSquaredToCuboid(Location location, CMIBlockWorldArea area) {

        double x = location.getX();
        double y = location.getY();
        double z = location.getZ();

        double minX = area.getLowPoint().getX();
        double minY = area.getLowPoint().getY();
        double minZ = area.getLowPoint().getZ();

        double maxX = area.getHighPoint().getX();
        double maxY = area.getHighPoint().getY();
        double maxZ = area.getHighPoint().getZ();

        double dx = 0;

        if (x < minX)
            dx = minX - x;
        else if (x > maxX)
            dx = x - maxX;

        double dy = 0;

        if (y < minY)
            dy = minY - y;
        else if (y > maxY)
            dy = y - maxY;

        double dz = 0;

        if (z < minZ)
            dz = minZ - z;
        else if (z > maxZ)
            dz = z - maxZ;

        return dx * dx + dy * dy + dz * dz;
    }

    private void clearDisplays(PlayerData data) {
        for (CuboidDisplay display : data.displays)
            display.clear();
    }

    private static PlayerData getPlayerData(Player player) {
        return players.computeIfAbsent(player.getUniqueId(), k -> new PlayerData(player.getLocation()));
    }

    private static void removeEmptyPlayer(Player player) {
        PlayerData data = players.get(player.getUniqueId());

        if (data != null && data.displays.isEmpty())
            players.remove(player.getUniqueId());
    }

    private double distanceSquared(Location a, Location b) {
        if (a.getWorld() != b.getWorld())
            return Double.MAX_VALUE;

        double dx = a.getX() - b.getX();
        double dy = a.getY() - b.getY();
        double dz = a.getZ() - b.getZ();

        return dx * dx + dy * dy + dz * dz;
    }

    private static class PlayerData {

        private Location lastUpdateLocation;

        private final Set<CuboidDisplay> displays = new HashSet<>();

        public PlayerData(Location location) {
            this.lastUpdateLocation = location.clone();
        }
    }
}
