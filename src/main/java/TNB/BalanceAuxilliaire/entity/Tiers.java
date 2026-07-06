package TNB.BalanceAuxilliaire.entity;

import jakarta.persistence.*;

/**
 * Correspondance fichier source : colonne A (matricule),
 * colonne C lue uniquement sur la ligne de total (libelle).
 */
@Entity
@Table(name = "tiers")
public class Tiers {

    @Id
    @Column(name = "matricule", length = 50)
    private String matricule;

    @Column(name = "libelle")
    private String libelle;

    public Tiers() {
    }

    public Tiers(String matricule, String libelle) {
        this.matricule = matricule;
        this.libelle = libelle;
    }

    public String getMatricule() {
        return matricule;
    }

    public void setMatricule(String matricule) {
        this.matricule = matricule;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }
}