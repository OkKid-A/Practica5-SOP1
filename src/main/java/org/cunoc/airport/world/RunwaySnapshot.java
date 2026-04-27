package org.cunoc.airport.world;

// Objeto que guarda el estado de una pista tras un evento
public record RunwaySnapshot(
        RunwayId id,
        Integer stage1PlaneId,
        Integer rightOwner,
        Integer generalOwner,
        Integer leftOwner
) {
    public String compact() {
        return "[" + stageInfo() +
                ", R=" + fmt(rightOwner) +
                ", G=" + fmt(generalOwner) +
                ", L=" + fmt(leftOwner) + "]";
    }

    // Determina en que etapa se encuentra la pista
    private String stageInfo() {
        if (stage1PlaneId != null) {
            return "Etapa1=" + stage1PlaneId;
        }

        Integer owner = firstNonNull(rightOwner, generalOwner, leftOwner);
        if (owner != null) {
            return "Etapa2=" + owner;
        }

        return "Etapa=LIBRE";
    }

    private static Integer firstNonNull(Integer a, Integer b, Integer c) {
        if (a != null) return a;
        if (b != null) return b;
        return c;
    }

    private static String fmt(Integer planeId) {
        return planeId == null ? "LIBRE" : planeId.toString();
    }
}

