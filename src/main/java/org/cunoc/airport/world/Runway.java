package org.cunoc.airport.world;

import java.util.EnumMap;
import java.util.Map;

// Objeto que representa las tres secciones dentro de una misma pista
public final class Runway {
    private final RunwayId id;
    private final Object monitor = new Object();
    private final Map<RunwaySection, Integer> sectionOwner = new EnumMap<>(RunwaySection.class);
    private Integer stage1PlaneId;

    public Runway(RunwayId id) {
        this.id = id;
        for (RunwaySection s : RunwaySection.values()) {
            sectionOwner.put(s, null);
        }
    }

    public RunwayId id() {
        return id;
    }

    public Object monitor() {
        return monitor;
    }

    public Integer stage1PlaneIdUnsafe() {
        return stage1PlaneId;
    }

    public Integer ownerUnsafe(RunwaySection section) {
        return sectionOwner.get(section);
    }

    void setStage1PlaneIdUnsafe(Integer id) {
        this.stage1PlaneId = id;
    }

    void setOwnerUnsafe(RunwaySection section, Integer owner) {
        sectionOwner.put(section, owner);
    }

}

