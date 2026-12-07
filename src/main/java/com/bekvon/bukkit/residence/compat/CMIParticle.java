package com.bekvon.bukkit.residence.compat;

import org.bukkit.Particle;

public class CMIParticle {

    public static final CMIParticle DUST = new CMIParticle(Particle.DUST);

    private final Particle particle;

    public CMIParticle(Particle particle) {
        this.particle = particle == null ? Particle.DUST : particle;
    }

    public Particle getParticle() {
        return particle;
    }

    public static CMIParticle get(String name) {
        if (name == null || name.isEmpty())
            return DUST;
        String clean = name.trim().toUpperCase().replace(' ', '_');
        if (clean.equals("REDSTONE"))
            return DUST;
        if (clean.equals("VILLAGER_HAPPY"))
            return new CMIParticle(Particle.HAPPY_VILLAGER);
        try {
            return new CMIParticle(Particle.valueOf(clean));
        } catch (IllegalArgumentException ex) {
            return DUST;
        }
    }
}
