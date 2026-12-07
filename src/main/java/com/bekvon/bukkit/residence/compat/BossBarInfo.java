package com.bekvon.bukkit.residence.compat;

import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;

import com.bekvon.bukkit.residence.compat.Schedulers.CMITask;

public class BossBarInfo {
    private final Player player;
    private final String name;
    private String titleOfBar = "";
    private BarColor color = BarColor.GREEN;
    private BarStyle style = BarStyle.SOLID;
    private double percentage = 1.0;
    private double adjustPerc = 0.0;
    private int keepForTicks = -1;
    private int autoIntervalTicks = 20;
    private BossBar bukkitBar;
    private CMITask autoTask;
    private CMITask expiryTask;

    public BossBarInfo(Player player, String name) {
        this.player = player;
        this.name = name == null ? "default" : name;
    }

    public Player getPlayer() {
        return player;
    }

    public String getNameOfBar() {
        return name;
    }

    public BossBarInfo setTitleOfBar(String title) {
        this.titleOfBar = title == null ? "" : CMIChatColor.translate(title);
        if (bukkitBar != null) {
            bukkitBar.setTitle(this.titleOfBar);
        }
        return this;
    }

    public String getTitleOfBar() {
        return titleOfBar;
    }

    public BossBarInfo setColor(BarColor color) {
        if (color != null) {
            this.color = color;
            if (bukkitBar != null) {
                bukkitBar.setColor(color);
            }
        }
        return this;
    }

    public BarColor getColor() {
        return color;
    }

    public BossBarInfo setStyle(BarStyle style) {
        if (style != null) {
            this.style = style;
            if (bukkitBar != null) {
                bukkitBar.setStyle(style);
            }
        }
        return this;
    }

    public BarStyle getStyle() {
        return style;
    }

    public BossBarInfo setPercentage(double max, double current) {
        double p = max <= 0 ? 0.0 : (current / max);
        return setPercentage(p);
    }

    public BossBarInfo setPercentage(double percentage) {
        this.percentage = Math.max(0.0, Math.min(1.0, percentage));
        if (bukkitBar != null) {
            bukkitBar.setProgress(this.percentage);
        }
        return this;
    }

    public double getPercentage() {
        return percentage;
    }

    public BossBarInfo setAdjustPerc(double adjustPerc) {
        this.adjustPerc = adjustPerc;
        return this;
    }

    public double getAdjustPerc() {
        return adjustPerc;
    }

    public BossBarInfo setKeepForTicks(int ticks) {
        this.keepForTicks = ticks;
        return this;
    }

    public int getKeepForTicks() {
        return keepForTicks;
    }

    public BossBarInfo setAuto(int intervalTicks) {
        this.autoIntervalTicks = Math.max(1, intervalTicks);
        return this;
    }

    public int getAutoIntervalTicks() {
        return autoIntervalTicks;
    }

    void attachBukkitBar(BossBar bar) {
        this.bukkitBar = bar;
    }

    BossBar getBukkitBar() {
        return bukkitBar;
    }

    void setAutoTask(CMITask task) {
        cancelAutoScheduler();
        this.autoTask = task;
    }

    void setExpiryTask(CMITask task) {
        if (this.expiryTask != null) {
            this.expiryTask.cancel();
        }
        this.expiryTask = task;
    }

    public void updateCycle() {
    }

    public void cancelAutoScheduler() {
        if (autoTask != null) {
            autoTask.cancel();
            autoTask = null;
        }
        if (expiryTask != null) {
            expiryTask.cancel();
            expiryTask = null;
        }
    }

    public void remove() {
        cancelAutoScheduler();
        if (bukkitBar != null) {
            bukkitBar.removeAll();
            bukkitBar.setVisible(false);
            bukkitBar = null;
        }
    }
}
