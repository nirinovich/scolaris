package app.scolaris.academic.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class Matiere {
    private int id;
    private int classeId;

    @NotBlank(message = "Le nom de la matière est obligatoire")
    @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caractères")
    private String nom;

    @DecimalMin(value = "0.1", message = "Le coefficient doit être supérieur à 0")
    private double coefficient;

    private int enseignantId;

    // Transient display fields
    private String classeLibelle;
    private String enseignantNom;

    public Matiere() {}

    public Matiere(String nom, double coefficient) {
        this.nom = nom;
        this.coefficient = coefficient;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getClasseId() { return classeId; }
    public void setClasseId(int classeId) { this.classeId = classeId; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public double getCoefficient() { return coefficient; }
    public void setCoefficient(double coefficient) { this.coefficient = coefficient; }

    public int getEnseignantId() { return enseignantId; }
    public void setEnseignantId(int enseignantId) { this.enseignantId = enseignantId; }

    public String getClasseLibelle() { return classeLibelle; }
    public void setClasseLibelle(String classeLibelle) { this.classeLibelle = classeLibelle; }

    public String getEnseignantNom() { return enseignantNom; }
    public void setEnseignantNom(String enseignantNom) { this.enseignantNom = enseignantNom; }

    @Override
    public String toString() {
        return nom + " (coeff. " + coefficient + ")";
    }
}
