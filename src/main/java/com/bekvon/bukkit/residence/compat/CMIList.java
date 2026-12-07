package com.bekvon.bukkit.residence.compat;

import java.util.List;
import java.util.Locale;

public final class CMIList {
    private CMIList() {
    }

    public static void toLowerCase(List<String> list) {
        if (list == null)
            return;
        for (int i = 0; i < list.size(); i++) {
            String s = list.get(i);
            if (s != null) {
                list.set(i, s.toLowerCase(Locale.ROOT));
            }
        }
    }
}
