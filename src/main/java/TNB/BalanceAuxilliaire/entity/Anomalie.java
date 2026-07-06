package TNB.BalanceAuxilliaire.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "anomalie")
public class Anomalie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ligne_balance_id", nullable = false)
    private LigneBalance ligneBalance;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 30)
    private TypeAnomalie type;

    @Column(name = "valeur_detectee")
    private String valeurDetectee;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "import_id", nullable = false)
    private ImportFichier importFichier;

    public Anomalie() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LigneBalance getLigneBalance() {
        return ligneBalance;
    }

    public void setLigneBalance(LigneBalance ligneBalance) {
        this.ligneBalance = ligneBalance;
    }

    public TypeAnomalie getType() {
        return type;
    }

    public void setType(TypeAnomalie type) {
        this.type = type;
    }

    public String getValeurDetectee() {
        return valeurDetectee;
    }

    public void setValeurDetectee(String valeurDetectee) {
        this.valeurDetectee = valeurDetectee;
    }

    public ImportFichier getImportFichier() {
        return importFichier;
    }

    public void setImportFichier(ImportFichier importFichier) {
        this.importFichier = importFichier;
    }
}