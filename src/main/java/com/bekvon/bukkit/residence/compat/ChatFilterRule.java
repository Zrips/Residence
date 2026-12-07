package com.bekvon.bukkit.residence.compat;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatFilterRule {
    private Pattern pattern;

    public ChatFilterRule setPattern(String regex) {
        if (regex != null && !regex.isEmpty()) {
            this.pattern = Pattern.compile(regex);
        } else {
            this.pattern = null;
        }
        return this;
    }

    public ChatFilterRule setPattern(List<String> regexList) {
        if (regexList == null || regexList.isEmpty()) {
            this.pattern = null;
            return this;
        }
        StringBuilder sb = new StringBuilder();
        for (String r : regexList) {
            if (r == null || r.isEmpty())
                continue;
            if (sb.length() > 0)
                sb.append('|');
            sb.append("(?:").append(r).append(')');
        }
        this.pattern = sb.length() == 0 ? null : Pattern.compile(sb.toString());
        return this;
    }

    public Matcher getMatcher(String input) {
        if (pattern == null || input == null)
            return null;
        return pattern.matcher(input);
    }
}
