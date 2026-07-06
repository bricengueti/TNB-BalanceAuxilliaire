package TNB.BalanceAuxilliaire.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "import_fichier")
public class ImportFichier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "date_import", nullable = false)
    private LocalDateTime dateImport;

    @Column(name = "nom_fichier", nullable = false)
    private String nomFichier;

    @Column(name = "nom_feuille", nullable = false)
    private String nomFeuille;

    @Column(name = "societe")
    private String societe;

    @Column(name = "devise")
    private String devise;

    @Column(name = "legislation")
    private String legislation;

    @Column(name = "date_ouverture")
    private LocalDate dateOuverture;

    @Column(name = "date_debut_mouvement")
    private LocalDate dateDebutMouvement;

    @Column(name = "date_fin_mouvement")
    private LocalDate dateFinMouvement;

    @Column(name = "date_solde_final")
    private LocalDate dateSoldeFinal;

    @Column(name = "nombre_lignes")
    private Integer nombreLignes;

    @Column(name = "nombre_anomalies")
    private Integer nombreAnomalies;

    @OneToMany(mappedBy = "importFichier", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<LigneBalance> lignes;

    @OneToMany(mappedBy = "importFichier", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<Anomalie> anomalies;

    public ImportFichier() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDateTime getDateImport() { return dateImport; }
    public void setDateImport(LocalDateTime dateImport) { this.dateImport = dateImport; }
    public String getNomFichier() { return nomFichier; }
    public void setNomFichier(String nomFichier) { this.nomFichier = nomFichier; }
    public String getNomFeuille() { return nomFeuille; }
    public void setNomFeuille(String nomFeuille) { this.nomFeuille = nomFeuille; }
    public String getSociete() { return societe; }
    public void setSociete(String societe) { this.societe = societe; }
    public String getDevise() { return devise; }
    public void setDevise(String devise) { this.devise = devise; }
    public String getLegislation() { return legislation; }
    public void setLegislation(String legislation) { this.legislation = legislation; }
    public LocalDate getDateOuverture() { return dateOuverture; }
    public void setDateOuverture(LocalDate dateOuverture) { this.dateOuverture = dateOuverture; }
    public LocalDate getDateDebutMouvement() { return dateDebutMouvement; }
    public void setDateDebutMouvement(LocalDate dateDebutMouvement) { this.dateDebutMouvement = dateDebutMouvement; }
    public LocalDate getDateFinMouvement() { return dateFinMouvement; }
    public void setDateFinMouvement(LocalDate dateFinMouvement) { this.dateFinMouvement = dateFinMouvement; }
    public LocalDate getDateSoldeFinal() { return dateSoldeFinal; }
    public void setDateSoldeFinal(LocalDate dateSoldeFinal) { this.dateSoldeFinal = dateSoldeFinal; }
    public Integer getNombreLignes() { return nombreLignes; }
    public void setNombreLignes(Integer nombreLignes) { this.nombreLignes = nombreLignes; }
    public Integer getNombreAnomalies() { return nombreAnomalies; }
    public void setNombreAnomalies(Integer nombreAnomalies) { this.nombreAnomalies = nombreAnomalies; }
}