package com.bekvon.bukkit.residence.compat;

public class PageInfo {
    private int totalEntries;
    private int totalPages;
    private int start;
    private int end;
    private int currentPage;
    private int currentEntry = -1;
    private int perPage;

    public PageInfo(int perPage, int totalEntries, int currentPage) {
        this.perPage = Math.max(1, perPage);
        this.totalEntries = Math.max(0, totalEntries);
        this.totalPages = Math.max(1, (int) Math.ceil((double) this.totalEntries / (double) this.perPage));
        this.currentPage = Math.max(1, Math.min(currentPage, this.totalPages));
        this.start = (this.currentPage - 1) * this.perPage;
        this.end = Math.min(this.totalEntries - 1, this.start + this.perPage - 1);
    }

    public int getPositionForOutput() {
        return currentEntry + 1;
    }

    public int getPositionForOutput(int entry) {
        return entry + 1;
    }

    public boolean isEntryOk() {
        currentEntry++;
        return currentEntry >= start && currentEntry <= end;
    }

    public boolean isContinue() {
        currentEntry++;
        return currentEntry < start;
    }

    public boolean isBreak() {
        return currentEntry > end;
    }

    public boolean isInRange(int index) {
        return index >= start && index <= end;
    }

    public boolean isPageOk() {
        return currentPage >= 1 && currentPage <= totalPages;
    }

    public int getStart() {
        return start;
    }

    public int getEnd() {
        return end;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public int getTotalEntries() {
        return totalEntries;
    }

    public int size() {
        return Math.max(0, end - start);
    }

    public Boolean pageChange(int page) {
        return null;
    }

    public void autoPagination(org.bukkit.command.CommandSender sender, String cmd) {
        autoPagination(sender, cmd, "");
    }

    public void autoPagination(org.bukkit.command.CommandSender sender, String cmd, String pagePrefix) {
        if (sender == null || cmd == null || totalPages <= 1)
            return;
        String prefix = pagePrefix == null ? "" : pagePrefix;
        RawMessage rm = new RawMessage();
        if (currentPage > 1) {
            final int prev = currentPage - 1;
            rm.addText("&e« &6" + prev + " ")
                    .addHover("&7上一頁");
            if (prefix.isEmpty()) {
                rm.addCommand(new RawMessageCommand() {
                    @Override
                    public void run(org.bukkit.command.CommandSender s) {
                        if (pageChange(prev) == null) {
                            org.bukkit.Bukkit.dispatchCommand(s, cmd + " " + prev);
                        }
                    }
                });
            } else {
                rm.addCommand(cmd + " " + prefix + prev);
            }
        }
        rm.addText("&7(" + currentPage + "/" + totalPages + ")");
        if (currentPage < totalPages) {
            final int next = currentPage + 1;
            rm.addText(" &6" + next + " &e»")
                    .addHover("&7下一頁");
            if (prefix.isEmpty()) {
                rm.addCommand(new RawMessageCommand() {
                    @Override
                    public void run(org.bukkit.command.CommandSender s) {
                        if (pageChange(next) == null) {
                            org.bukkit.Bukkit.dispatchCommand(s, cmd + " " + next);
                        }
                    }
                });
            } else {
                rm.addCommand(cmd + " " + prefix + next);
            }
        }
        rm.show(sender);
    }
}
