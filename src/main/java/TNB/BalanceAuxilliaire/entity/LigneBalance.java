package TNB.BalanceAuxilliaire.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Correspondance fichier source : une ligne du fichier = une ligne de
 * detail (Tiers + Collectif renseignes, colonnes F a K) ou une ligne de
 * total (Tiers renseigne, Collectif absent, colonnes F a K = cumul).
 *
 * BigDecimal est utilise pour les montants (et non double/float) afin
 * d'eviter le type d'anomalie deja observee dans le fichier reel
 * (residu d'arrondi flottant, ex. 524141.000000002 sur le tiers
 * CM000594) : un float/double en Java reproduirait ce probleme,
 * BigDecimal le rend impossible par construction.
 */
@Entity
@Table(name = "ligne_balance")
public class LigneBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "matricule", nullable = false)
    private Tiers tiers;

    // Nullable : absent sur une ligne de total
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compte_collectif")
    private Collectif collectif;


    @Column(name = "solde_ouverture_debit", precision = 18, scale = 2)
    private BigDecimal soldeOuvertureDebit = BigDecimal.ZERO;

    @Column(name = "solde_ouverture_credit", precision = 18, scale = 2)
    private BigDecimal soldeOuvertureCredit = BigDecimal.ZERO;

    @Column(name = "mouvement_debit", precision = 18, scale = 2)
    private BigDecimal mouvementDebit = BigDecimal.ZERO;

    @Column(name = "mouvement_credit", precision = 18, scale = 2)
    private BigDecimal mouvementCredit = BigDecimal.ZERO;

    @Column(name = "solde_final_debit", precision = 18, scale = 2)
    private BigDecimal soldeFinalDebit = BigDecimal.ZERO;

    @Column(name = "solde_final_credit", precision = 18, scale = 2)
    private BigDecimal soldeFinalCredit = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "import_id", nullable = false)
    private ImportFichier importFichier;

    public LigneBalance() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Tiers getTiers() {
        return tiers;
    }

    public void setTiers(Tiers tiers) {
        this.tiers = tiers;
    }

    public Collectif getCollectif() {
        return collectif;
    }

    public void setCollectif(Collectif collectif) {
        this.collectif = collectif;
    }


    public BigDecimal getSoldeOuvertureDebit() {
        return soldeOuvertureDebit;
    }

    public void setSoldeOuvertureDebit(BigDecimal soldeOuvertureDebit) {
        this.soldeOuvertureDebit = soldeOuvertureDebit;
    }

    public BigDecimal getSoldeOuvertureCredit() {
        return soldeOuvertureCredit;
    }

    public void setSoldeOuvertureCredit(BigDecimal soldeOuvertureCredit) {
        this.soldeOuvertureCredit = soldeOuvertureCredit;
    }

    public BigDecimal getMouvementDebit() {
        return mouvementDebit;
    }

    public void setMouvementDebit(BigDecimal mouvementDebit) {
        this.mouvementDebit = mouvementDebit;
    }

    public BigDecimal getMouvementCredit() {
        return mouvementCredit;
    }

    public void setMouvementCredit(BigDecimal mouvementCredit) {
        this.mouvementCredit = mouvementCredit;
    }

    public BigDecimal getSoldeFinalDebit() {
        return soldeFinalDebit;
    }

    public void setSoldeFinalDebit(BigDecimal soldeFinalDebit) {
        this.soldeFinalDebit = soldeFinalDebit;
    }

    public BigDecimal getSoldeFinalCredit() {
        return soldeFinalCredit;
    }

    public void setSoldeFinalCredit(BigDecimal soldeFinalCredit) {
        this.soldeFinalCredit = soldeFinalCredit;
    }

    public ImportFichier getImportFichier() {
        return importFichier;
    }

    public void setImportFichier(ImportFichier importFichier) {
        this.importFichier = importFichier;
    }
}