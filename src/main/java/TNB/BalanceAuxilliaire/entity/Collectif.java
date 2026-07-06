package TNB.BalanceAuxilliaire.entity;

import jakarta.persistence.*;

/**
 * Correspondance fichier source : colonne D (compte collectif),
 * colonne C lue sur les lignes de detail (libelle du collectif).
 * 16 comptes recenses dans le fichier de reference (ex. 41110000
 * Clients Hors Groupe, 47110000 Debiteurs divers...).
 */
@Entity
@Table(name = "collectif")
public class Collectif {

    @Id
    @Column(name = "compte", length = 20)
    private String compte;

    @Column(name = "libelle", nullable = false)
    private String libelle;

    public Collectif() {
    }

    public Collectif(String compte, String libelle) {
        this.compte = compte;
        this.libelle = libelle;
    }

    public String getCompte() {
        return compte;
    }

    public void setCompte(String compte) {
        this.compte = compte;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }
}