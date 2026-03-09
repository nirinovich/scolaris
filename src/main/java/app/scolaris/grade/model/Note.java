package app.scolaris.grade.model;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Note {
    private int id;

    @Min(value = 1, message = "L'inscription est obligatoire")
    private int inscriptionId;

    @Min(value = 1, message = "La matière est obligatoire")
    private int matiereId;

    @Min(value = 1, message = "La période est obligatoire")
    private int periodeId;

    @NotNull(message = "La note est obligatoire")
    @DecimalMin(value = "0.00", message = "La note ne peut pas être négative")
    @DecimalMax(value = "20.00", message = "La note ne peut pas dépasser 20")
    private BigDecimal valeur;

    @Min(value = 1, message = "L'auteur est obligatoire")
    private int auteurId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Transient display fields
    private String eleveNom;
    private String matiereNom;

    public Note() {}

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getInscriptionId() { return inscriptionId; }
    public void setInscriptionId(int inscriptionId) { this.inscriptionId = inscriptionId; }

    public int getMatiereId() { return matiereId; }
    public void setMatiereId(int matiereId) { this.matiereId = matiereId; }

    public int getPeriodeId() { return periodeId; }
    public void setPeriodeId(int periodeId) { this.periodeId = periodeId; }

    public BigDecimal getValeur() { return valeur; }
    public void setValeur(BigDecimal valeur) { this.valeur = valeur; }

    public int getAuteurId() { return auteurId; }
    public void setAuteurId(int auteurId) { this.auteurId = auteurId; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getEleveNom() { return eleveNom; }
    public void setEleveNom(String eleveNom) { this.eleveNom = eleveNom; }

    public String getMatiereNom() { return matiereNom; }
    public void setMatiereNom(String matiereNom) { this.matiereNom = matiereNom; }
}
