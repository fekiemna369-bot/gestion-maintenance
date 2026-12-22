package tn.enetcom.maintenance.optimisation.model;

/** Représentation simplifiée d'un technicien admissible, fournie par l'adaptateur M3. */
public final class TechnicienCandidat {
    private final int id;
    private final String prenom;

    public TechnicienCandidat(int id, String prenom) {
        if (id <= 0) throw new IllegalArgumentException("L'identifiant du technicien doit être positif.");
        if (prenom == null || prenom.isBlank()) {
            throw new IllegalArgumentException("Le prénom du technicien est obligatoire.");
        }
        this.id = id;
        this.prenom = prenom.trim();
    }

    public int getId() { return id; }
    public String getPrenom() { return prenom; }
}
