package com.bekvon.bukkit.residence.discord;

import java.awt.Color;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import com.bekvon.bukkit.residence.ConfigManager;
import com.bekvon.bukkit.residence.Residence;
import com.bekvon.bukkit.residence.compat.CMIChatColor;
import com.bekvon.bukkit.residence.compat.Schedulers.CMIScheduler;
import com.bekvon.bukkit.residence.event.ResidenceCreationEvent;
import com.bekvon.bukkit.residence.event.ResidenceDeleteEvent;
import com.bekvon.bukkit.residence.event.ResidenceOwnerChangeEvent;
import com.bekvon.bukkit.residence.event.ResidenceRaidEndEvent;
import com.bekvon.bukkit.residence.event.ResidenceRaidStartEvent;
import com.bekvon.bukkit.residence.protection.ClaimedResidence;
import com.bekvon.bukkit.residence.utils.ResidenceLagScanner.LagReport;
import com.bekvon.bukkit.residence.utils.ResidenceLagScanner.ResidenceHeatEntry;

/**
 * 純反射 DiscordSRV 整合管理器（零編譯依賴、不將 DiscordSRV 加入 plugin.yml softdepend）。
 * 支援領地生命周期通知、管理員警報、Lag 熱點推播與綁定玩家私訊（DM）。
 */
public final class ResidenceDiscordManager implements Listener {

    public enum EventType {
        CREATE("建立領地", "create"),
        DELETE("刪除領地", "delete"),
        OWNER_CHANGE("領主轉移", "ownerchange"),
        RAID("突襲攻防", "raid"),
        LAG_ALERT("負載熱點警報", "lagalert"),
        ADMIN_ACTION("管理員鎖定／稽核", "adminaction");

        private final String displayName;
        private final String key;

        EventType(String displayName, String key) {
            this.displayName = displayName;
            this.key = key;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getKey() {
            return key;
        }

        public static EventType fromKey(String input) {
            if (input == null)
                return null;
            for (EventType t : values()) {
                if (t.key.equalsIgnoreCase(input) || t.name().equalsIgnoreCase(input))
                    return t;
            }
            return null;
        }
    }

    public static final class DispatchRecord {
        private final long timestampMs;
        private final String target;
        private final String title;
        private final boolean delivered;
        private final String note;

        public DispatchRecord(long timestampMs, String target, String title, boolean delivered, String note) {
            this.timestampMs = timestampMs;
            this.target = target;
            this.title = title;
            this.delivered = delivered;
            this.note = note;
        }

        public long getTimestampMs() {
            return timestampMs;
        }

        public String getTarget() {
            return target;
        }

        public String getTitle() {
            return title;
        }

        public boolean isDelivered() {
            return delivered;
        }

        public String getNote() {
            return note;
        }
    }

    private final Residence plugin;
    private final Map<EventType, Boolean> runtimeToggles = new EnumMap<>(EventType.class);
    private final Map<String, Long> rateLimitMap = new ConcurrentHashMap<>();
    private final Deque<DispatchRecord> recentDispatches = new ArrayDeque<>(24);
    private final AtomicInteger sentCount = new AtomicInteger(0);
    private final AtomicInteger failedCount = new AtomicInteger(0);
    private volatile Boolean runtimeEnabledOverride = null;
    private volatile Boolean runtimeDmOverride = null;

    public ResidenceDiscordManager(Residence plugin) {
        this.plugin = plugin;
    }

    public boolean isDiscordSrvInstalled() {
        try {
            return Bukkit.getPluginManager().isPluginEnabled("DiscordSRV");
        } catch (Throwable ignored) {
            return false;
        }
    }

    public boolean isEnabled() {
        if (runtimeEnabledOverride != null)
            return runtimeEnabledOverride;
        return plugin != null && plugin.getConfigManager() != null && plugin.getConfigManager().isDiscordEnabled();
    }

    public void setEnabled(boolean enabled) {
        this.runtimeEnabledOverride = enabled;
    }

    public boolean isDmEnabled() {
        if (runtimeDmOverride != null)
            return runtimeDmOverride;
        return plugin != null && plugin.getConfigManager() != null && plugin.getConfigManager().isDiscordDmEnabled();
    }

    public void setDmEnabled(boolean enabled) {
        this.runtimeDmOverride = enabled;
    }

    public boolean isEventEnabled(EventType type) {
        if (type == null)
            return false;
        Boolean override = runtimeToggles.get(type);
        if (override != null)
            return override;
        if (plugin == null || plugin.getConfigManager() == null)
            return true;
        ConfigManager cfg = plugin.getConfigManager();
        switch (type) {
        case CREATE:
            return cfg.isDiscordEventCreate();
        case DELETE:
            return cfg.isDiscordEventDelete();
        case OWNER_CHANGE:
            return cfg.isDiscordEventOwnerChange();
        case RAID:
            return cfg.isDiscordEventRaid();
        case LAG_ALERT:
            return cfg.isDiscordEventLagAlert();
        case ADMIN_ACTION:
            return cfg.isDiscordEventAdminAction();
        default:
            return true;
        }
    }

    public boolean toggleEvent(EventType type) {
        boolean next = !isEventEnabled(type);
        runtimeToggles.put(type, next);
        return next;
    }

    public int getSentCount() {
        return sentCount.get();
    }

    public int getFailedCount() {
        return failedCount.get();
    }

    public List<DispatchRecord> getRecentDispatches() {
        synchronized (recentDispatches) {
            return new ArrayList<>(recentDispatches);
        }
    }

    private void recordDispatch(String target, String title, boolean delivered, String note) {
        if (delivered) {
            sentCount.incrementAndGet();
        } else {
            failedCount.incrementAndGet();
        }
        synchronized (recentDispatches) {
            if (recentDispatches.size() >= 20) {
                recentDispatches.removeFirst();
            }
            recentDispatches.addLast(new DispatchRecord(System.currentTimeMillis(), target, title, delivered, note));
        }
    }

    // ==================== 事件監聽 ====================

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onResidenceCreated(ResidenceCreationEvent event) {
        if (!isEnabled() || !isEventEnabled(EventType.CREATE))
            return;
        ClaimedResidence res = event.getResidence();
        Player player = event.getPlayer();
        if (res == null)
            return;
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("領地名稱", res.getName());
        fields.put("建立者", player != null ? player.getName() : res.getOwner());
        fields.put("世界", String.valueOf(res.getWorld()));
        fields.put("體積", res.getTotalSize() + " 格");
        sendChannelEmbedAsync(getDefaultChannel(), "🏡 新領地建立", "玩家已圈定新領地 **" + res.getName() + "**",
                new Color(0x2ECC71), fields);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onResidenceDeleted(ResidenceDeleteEvent event) {
        if (!isEnabled() || !isEventEnabled(EventType.DELETE))
            return;
        ClaimedResidence res = event.getResidence();
        Player player = event.getPlayer();
        if (res == null)
            return;
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("領地名稱", res.getName());
        fields.put("原領主", String.valueOf(res.getOwner()));
        fields.put("操作者", player != null ? player.getName() : "系統");
        fields.put("刪除原因", String.valueOf(event.getCause()));
        sendChannelEmbedAsync(getDefaultChannel(), "🗑 領地已移除", "領地 **" + res.getName() + "** 已被移除",
                new Color(0xE74C3C), fields);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onOwnerChanged(ResidenceOwnerChangeEvent event) {
        if (!isEnabled() || !isEventEnabled(EventType.OWNER_CHANGE))
            return;
        ClaimedResidence res = event.getResidence();
        if (res == null)
            return;
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("領地名稱", res.getName());
        fields.put("新領主", String.valueOf(event.getNewOwner()));
        sendChannelEmbedAsync(getDefaultChannel(), "🔑 領地權轉移", "領地 **" + res.getName() + "** 已轉移給 **" + event.getNewOwner() + "**",
                new Color(0xF1C40F), fields);
        if (event.getNewOwnerUuid() != null) {
            sendPlayerDmAsync(event.getNewOwnerUuid(), "🔑 你已成為領地主",
                    "領地 **" + res.getName() + "** 已正式轉移至你的名下。", new Color(0xF1C40F), fields);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRaidStart(ResidenceRaidStartEvent event) {
        if (!isEnabled() || !isEventEnabled(EventType.RAID))
            return;
        ClaimedResidence res = event.getRes();
        if (res == null)
            return;
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("領地名稱", res.getName());
        fields.put("領主", String.valueOf(res.getOwner()));
        fields.put("進攻人數", String.valueOf(event.getAttackers() != null ? event.getAttackers().size() : 0));
        sendChannelEmbedAsync(getAdminChannel(), "⚔ 領地突襲開戰", "領地 **" + res.getName() + "** 正在遭受突襲！",
                new Color(0xE67E22), fields);
        if (res.getOwnerUUID() != null) {
            sendPlayerDmAsync(res.getOwnerUUID(), "⚠ 你的領地正在被突襲！",
                    "領地 **" + res.getName() + "** 突襲戰已經開始，請儘速上線防禦。", new Color(0xE74C3C), fields);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRaidEnd(ResidenceRaidEndEvent event) {
        if (!isEnabled() || !isEventEnabled(EventType.RAID))
            return;
        ClaimedResidence res = event.getRes();
        if (res == null)
            return;
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("領地名稱", res.getName());
        fields.put("領主", String.valueOf(res.getOwner()));
        sendChannelEmbedAsync(getAdminChannel(), "🛡 領地突襲結束", "領地 **" + res.getName() + "** 突襲已結束。",
                new Color(0x3498DB), fields);
    }

    public void sendAdminAlert(String title, String description, Map<String, String> fields) {
        if (!isEnabled() || !isEventEnabled(EventType.ADMIN_ACTION))
            return;
        sendChannelEmbedAsync(getAdminChannel(), title, description, new Color(0x9B59B6), fields);
    }

    public void sendLagAlert(LagReport report) {
        if (report == null || !isEnabled() || !isEventEnabled(EventType.LAG_ALERT))
            return;
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("TPS (1m)", String.format("%.2f", report.getTps1m()));
        fields.put("MSPT", String.format("%.1f ms", report.getMspt()));
        fields.put("已載入區塊", String.valueOf(report.getLoadedChunks()));
        List<ResidenceHeatEntry> top = report.getEntries();
        if (!top.isEmpty()) {
            ResidenceHeatEntry hot = top.get(0);
            fields.put("最熱領地", hot.getResName() + " (Score " + hot.getHeatScore() + ")");
            fields.put("實體／漏斗", "漏斗 " + hot.getHoppers() + " / 村民 " + hot.getVillagers() + " / 掉落物 " + hot.getDroppedItems());
        }
        sendChannelEmbedAsync(getAdminChannel(), "🔥 領地負載熱點警報",
                "掃描耗時 " + report.getScanDurationMs() + "ms，發現 " + top.size() + " 個活躍領地熱點。",
                new Color(0xE74C3C), fields);
    }

    public String sendTestMessage(CommandSender actor, String overrideChannel) {
        String target = (overrideChannel != null && !overrideChannel.trim().isEmpty())
                ? overrideChannel.trim()
                : getDefaultChannel();
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("操作者", actor != null ? actor.getName() : "Console");
        fields.put("核心模式", "Standalone (無 CMILib)");
        fields.put("DiscordSRV 偵測", isDiscordSrvInstalled() ? "已安裝" : "未安裝（僅本地模擬紀錄）");
        sendChannelEmbedAsync(target, "🔔 Residence Discord 測試通知",
                "這是一則來自 Residence 管理控制台的測試 Embed 訊息。", new Color(0x1ABC9C), fields);
        return isDiscordSrvInstalled()
                ? "已非同步發送測試 Embed 至 Discord 頻道 '" + target + "'。"
                : "目前伺服器未安裝 DiscordSRV，已寫入本地派送測試紀錄。";
    }

    private String getDefaultChannel() {
        if (plugin != null && plugin.getConfigManager() != null) {
            return plugin.getConfigManager().getDiscordChannel();
        }
        return "residence";
    }

    private String getAdminChannel() {
        if (plugin != null && plugin.getConfigManager() != null) {
            return plugin.getConfigManager().getDiscordAdminChannel();
        }
        return "residence-admin";
    }

    public void sendChannelEmbedAsync(String channelKey, String title, String description, Color color, Map<String, String> fields) {
        if (channelKey == null || channelKey.trim().isEmpty())
            return;
        String cleanChannel = channelKey.trim();
        String cleanTitle = stripColors(title);
        String cleanDesc = stripColors(description);

        int limitSec = plugin != null && plugin.getConfigManager() != null
                ? plugin.getConfigManager().getDiscordRateLimitSeconds()
                : 3;
        if (limitSec > 0) {
            String rlKey = cleanChannel + "|" + cleanTitle;
            long now = System.currentTimeMillis();
            Long prev = rateLimitMap.put(rlKey, now);
            if (prev != null && (now - prev) < limitSec * 1000L) {
                recordDispatch("#" + cleanChannel, cleanTitle, false, "Rate-limited");
                return;
            }
        }

        if (!isDiscordSrvInstalled()) {
            recordDispatch("#" + cleanChannel, cleanTitle, false, "DiscordSRV 未安裝");
            return;
        }
        if (plugin == null || !plugin.isEnabled())
            return;

        String serverName = plugin.getConfigManager().getCrossServerDisplayName(plugin.getStorageServerName());
        CMIScheduler.runTaskAsynchronously(plugin, () -> {
            try {
                Class<?> srvClass = Class.forName("github.scarsz.discordsrv.DiscordSRV");
                Object srv = srvClass.getMethod("getPlugin").invoke(null);
                if (srv == null) {
                    recordDispatch("#" + cleanChannel, cleanTitle, false, "DiscordSRV.getPlugin() == null");
                    return;
                }
                Object channel = resolveChannel(srv, srvClass, cleanChannel);
                if (channel == null) {
                    recordDispatch("#" + cleanChannel, cleanTitle, false, "找不到頻道");
                    return;
                }
                Object embed = buildEmbed(cleanTitle, cleanDesc, color, fields, stripColors(serverName));
                if (embed != null && trySendEmbed(channel, embed)) {
                    recordDispatch("#" + cleanChannel, cleanTitle, true, "已送出 Embed");
                    return;
                }
                StringBuilder plain = new StringBuilder("**").append(cleanTitle).append("**");
                if (cleanDesc != null && !cleanDesc.isEmpty()) {
                    plain.append("\n").append(cleanDesc);
                }
                Method sendMessage = channel.getClass().getMethod("sendMessage", CharSequence.class);
                Object action = sendMessage.invoke(channel, plain.toString());
                if (action != null) {
                    action.getClass().getMethod("queue").invoke(action);
                }
                recordDispatch("#" + cleanChannel, cleanTitle, true, "已送出純文字");
            } catch (Throwable ex) {
                recordDispatch("#" + cleanChannel, cleanTitle, false, ex.getClass().getSimpleName());
                plugin.getLogger().log(Level.FINE, "[Discord] 發送失敗: " + ex.getMessage());
            }
        });
    }

    public void sendPlayerDmAsync(UUID playerUuid, String title, String description, Color color, Map<String, String> fields) {
        if (playerUuid == null || !isEnabled() || !isDmEnabled())
            return;
        String cleanTitle = stripColors(title);
        String cleanDesc = stripColors(description);
        if (!isDiscordSrvInstalled()) {
            recordDispatch("DM:" + playerUuid.toString().substring(0, 8), cleanTitle, false, "DiscordSRV 未安裝");
            return;
        }
        if (plugin == null || !plugin.isEnabled())
            return;

        CMIScheduler.runTaskAsynchronously(plugin, () -> {
            try {
                Class<?> srvClass = Class.forName("github.scarsz.discordsrv.DiscordSRV");
                Object srv = srvClass.getMethod("getPlugin").invoke(null);
                if (srv == null)
                    return;
                Object linkMgr = srvClass.getMethod("getAccountLinkManager").invoke(srv);
                if (linkMgr == null)
                    return;
                String discordId = (String) linkMgr.getClass().getMethod("getDiscordId", UUID.class).invoke(linkMgr, playerUuid);
                if (discordId == null || discordId.isEmpty()) {
                    recordDispatch("DM:" + playerUuid.toString().substring(0, 8), cleanTitle, false, "尚未綁定 Discord");
                    return;
                }
                Object jda = srvClass.getMethod("getJda").invoke(srv);
                if (jda == null)
                    return;
                Object embed = buildEmbed(cleanTitle, cleanDesc, color, fields, "私人通知");
                Object restAction = jda.getClass().getMethod("retrieveUserById", String.class).invoke(jda, discordId);
                Class<?> consumerClass = Class.forName("java.util.function.Consumer");
                Object userConsumer = Proxy.newProxyInstance(consumerClass.getClassLoader(), new Class<?>[] { consumerClass },
                        (proxy, method, args) -> {
                            if ("accept".equals(method.getName()) && args != null && args.length == 1 && args[0] != null) {
                                Object user = args[0];
                                Object pcAction = user.getClass().getMethod("openPrivateChannel").invoke(user);
                                Object pcConsumer = Proxy.newProxyInstance(consumerClass.getClassLoader(), new Class<?>[] { consumerClass },
                                        (p2, m2, a2) -> {
                                            if ("accept".equals(m2.getName()) && a2 != null && a2.length == 1 && a2[0] != null) {
                                                if (embed != null) {
                                                    trySendEmbed(a2[0], embed);
                                                }
                                                recordDispatch("DM:" + discordId, cleanTitle, true, "已送出私訊");
                                            }
                                            return null;
                                        });
                                pcAction.getClass().getMethod("queue", consumerClass).invoke(pcAction, pcConsumer);
                            }
                            return null;
                        });
                restAction.getClass().getMethod("queue", consumerClass).invoke(restAction, userConsumer);
            } catch (Throwable ex) {
                recordDispatch("DM:" + playerUuid.toString().substring(0, 8), cleanTitle, false, ex.getClass().getSimpleName());
            }
        });
    }

    private Object resolveChannel(Object srv, Class<?> srvClass, String channelKey) {
        try {
            Object ch = srvClass.getMethod("getDestinationTextChannelForGameChannelName", String.class).invoke(srv, channelKey);
            if (ch != null)
                return ch;
        } catch (Throwable ignored) {
        }
        try {
            if (channelKey.matches("\\d{15,22}")) {
                Object jda = srvClass.getMethod("getJda").invoke(srv);
                if (jda != null) {
                    Object ch = jda.getClass().getMethod("getTextChannelById", String.class).invoke(jda, channelKey);
                    if (ch != null)
                        return ch;
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            return srvClass.getMethod("getMainTextChannel").invoke(srv);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Object buildEmbed(String title, String description, Color color, Map<String, String> fields, String footerText) {
        String[] embedBuilderClasses = {
                "github.scarsz.discordsrv.dependencies.jda.api.EmbedBuilder",
                "net.dv8tion.jda.api.EmbedBuilder"
        };
        for (String clsName : embedBuilderClasses) {
            try {
                Class<?> ebClass = Class.forName(clsName);
                Object eb = ebClass.getDeclaredConstructor().newInstance();
                if (title != null && !title.isEmpty()) {
                    ebClass.getMethod("setTitle", String.class).invoke(eb, title);
                }
                if (description != null && !description.isEmpty()) {
                    ebClass.getMethod("setDescription", CharSequence.class).invoke(eb, description);
                }
                if (color != null) {
                    ebClass.getMethod("setColor", Color.class).invoke(eb, color);
                }
                if (fields != null) {
                    Method addField = ebClass.getMethod("addField", String.class, String.class, boolean.class);
                    for (Map.Entry<String, String> e : fields.entrySet()) {
                        addField.invoke(eb, stripColors(e.getKey()), stripColors(e.getValue()), true);
                    }
                }
                if (footerText != null && !footerText.isEmpty()) {
                    ebClass.getMethod("setFooter", String.class).invoke(eb, "分流：" + footerText);
                }
                ebClass.getMethod("setTimestamp", java.time.temporal.TemporalAccessor.class).invoke(eb, Instant.now());
                return ebClass.getMethod("build").invoke(eb);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private boolean trySendEmbed(Object channel, Object embed) {
        for (Method m : channel.getClass().getMethods()) {
            if ("sendMessageEmbeds".equals(m.getName()) && m.getParameterCount() == 1) {
                Class<?> paramType = m.getParameterTypes()[0];
                try {
                    Object arg = paramType.isArray()
                            ? java.lang.reflect.Array.newInstance(paramType.getComponentType(), 1)
                            : java.util.Collections.singletonList(embed);
                    if (paramType.isArray()) {
                        java.lang.reflect.Array.set(arg, 0, embed);
                    }
                    Object action = m.invoke(channel, arg);
                    if (action != null) {
                        action.getClass().getMethod("queue").invoke(action);
                    }
                    return true;
                } catch (Throwable ignored) {
                }
            }
        }
        for (Method m : channel.getClass().getMethods()) {
            if ("sendMessage".equals(m.getName()) && m.getParameterCount() == 1
                    && !CharSequence.class.isAssignableFrom(m.getParameterTypes()[0])) {
                try {
                    Object action = m.invoke(channel, embed);
                    if (action != null) {
                        action.getClass().getMethod("queue").invoke(action);
                    }
                    return true;
                } catch (Throwable ignored) {
                }
            }
        }
        return false;
    }

    private static String stripColors(String input) {
        if (input == null)
            return "";
        return CMIChatColor.stripColor(input);
    }
}
