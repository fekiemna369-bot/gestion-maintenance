package tn.enetcom.maintenance.optimisation.model;

import java.math.BigDecimal;

/** Proposition d'affectation d'une demande à un technicien. */
public final class PropositionAffectation {
    private final int demandeId;
    private final int technicienId;
    private final String prenomTechnicien;
    private final BigDecimal dureeHeures;
    private final BigDecimal scoreDemande;

    public PropositionAffectation(int demandeId, int technicienId, String prenomTechnicien,
                                  BigDecimal dureeHeures, BigDecimal scoreDemande) {
        this.demandeId = demandeId;
        this.technicienId = technicienId;
        this.prenomTechnicien = prenomTechnicien;
        this.dureeHeures = dureeHeures;
        this.scoreDemande = scoreDemande;
    }

    public int getDemandeId() { return demandeId; }
    public int getTechnicienId() { return technicienId; }
    public String getPrenomTechnicien() { return prenomTechnicien; }
    public BigDecimal getDureeHeures() { return dureeHeures; }
    public BigDecimal getScoreDemande() { return scoreDemande; }
}
