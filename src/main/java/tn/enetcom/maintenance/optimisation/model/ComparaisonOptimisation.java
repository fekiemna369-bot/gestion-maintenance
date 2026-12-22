package tn.enetcom.maintenance.optimisation.model;

/** Regroupe les deux résultats de planification pour les comparer. */
public final class ComparaisonOptimisation {
    private final ResultatOptimisation glouton;
    private final ResultatOptimisation fifo;

    public ComparaisonOptimisation(ResultatOptimisation glouton, ResultatOptimisation fifo) {
        this.glouton = glouton;
        this.fifo = fifo;
    }

    public ResultatOptimisation getGlouton() { return glouton; }
    public ResultatOptimisation getFifo() { return fifo; }
}
