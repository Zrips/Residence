package com.bekvon.bukkit.residence.compat;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

public class CMIEffect {

    private CMIParticle particle;
    private Color color = Color.fromRGB(0, 255, 0);
    private float size = 1.0f;

    public CMIEffect(CMIParticle particle) {
        this.particle = particle == null ? CMIParticle.DUST : particle;
    }

    public CMIParticle getParticle() {
        return particle;
    }

    public void setColorFrom(Color color) {
        if (color != null) {
            this.color = color;
        }
    }

    public Color getColor() {
        return color;
    }

    public void show(Player player, Location loc) {
        if (player == null || loc == null || loc.getWorld() == null)
            return;
        Particle p = particle.getParticle();
        if (p == Particle.DUST) {
            player.spawnParticle(p, loc, 1, 0, 0, 0, 0, new Particle.DustOptions(color, size));
        } else {
            player.spawnParticle(p, loc, 1, 0, 0, 0, 0);
        }
    }

    public static CMIEffect deserialize(String input) {
        if (input == null || input.trim().isEmpty())
            return new CMIEffect(CMIParticle.DUST);
        String[] parts = input.split(";");
        CMIEffect effect = new CMIEffect(CMIParticle.get(parts[0]));
        if (parts.length > 1) {
            String[] rgb = parts[1].split(",");
            if (rgb.length >= 3) {
                try {
                    int r = CMINumber.clamp(Integer.parseInt(rgb[0].trim()), 0, 255);
                    int g = CMINumber.clamp(Integer.parseInt(rgb[1].trim()), 0, 255);
                    int b = CMINumber.clamp(Integer.parseInt(rgb[2].trim()), 0, 255);
                    effect.setColorFrom(Color.fromRGB(r, g, b));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return effect;
    }
}
