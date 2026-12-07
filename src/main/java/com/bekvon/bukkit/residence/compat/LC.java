package com.bekvon.bukkit.residence.compat;

public enum LC {
    info_Click("&e點擊執行"),
    info_IncorrectLocation("&c無效的座標"),
    info_ListSpliter("&e, "),
    info_Spliter("&7 - "),
    info_nothingToShow("&7無可顯示項目"),
    modify_disabled("&c已停用"),
    modify_enabled("&a已啟用");

    private final String text;

    LC(String text) {
        this.text = text;
    }

    public String getLocale(Object... vars) {
        String out = text;
        if (vars != null) {
            for (int i = 0; i < vars.length; i++) {
                out = out.replace("[" + (i + 1) + "]", String.valueOf(vars[i]));
                out = out.replace("%" + (i + 1), String.valueOf(vars[i]));
            }
        }
        return CMIChatColor.translate(out);
    }

    public String getPt() {
        return CMIChatColor.translate(text);
    }

    public void sendMessage(org.bukkit.command.CommandSender sender, Object... vars) {
        if (sender != null) {
            sender.sendMessage(getLocale(vars));
        }
    }
}
