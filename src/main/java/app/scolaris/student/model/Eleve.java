package app.scolaris.student.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class Eleve {
    public enum Statut { ACTIF, ARCHIVE, DIPLOME }
    public enum Genre { M, F, Autre }

    private int id;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caractères")
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(min = 2, max = 100, message = "Le prénom doit contenir entre 2 et 100 caractères")
    private String prenom;

    @NotNull(message = "La date de naissance est obligatoire")
    @Past(message = "La date de naissance doit être dans le passé")
    private LocalDate dateNaissance;

    @NotNull(message = "Le genre est obligatoire")
    private Genre genre;

    @Size(max = 100, message = "Le nom du tuteur ne doit pas dépasser 100 caractères")
    private String tuteurNom;

    @Size(max = 50, message = "Le contact du tuteur ne doit pas dépasser 50 caractères")
    private String tuteurContact;

    @NotNull(message = "Le statut est obligatoire")
    private Statut statut;

    public Eleve() {
        this.statut = Statut.ACTIF;
        this.genre = Genre.M;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }
    public Genre getGenre() { return genre; }
    public void setGenre(Genre genre) { this.genre = genre; }
    public String getTuteurNom() { return tuteurNom; }
    public void setTuteurNom(String tuteurNom) { this.tuteurNom = tuteurNom; }
    public String getTuteurContact() { return tuteurContact; }
    public void setTuteurContact(String tuteurContact) { this.tuteurContact = tuteurContact; }
    public Statut getStatut() { return statut; }
    public void setStatut(Statut statut) { this.statut = statut; }

    @Override
    public String toString() { return prenom + " " + nom; }
}
