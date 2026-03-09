package app.scolaris.academic.model;

public class Classe {
    private int id;
    private int anneeScolaireId;
    private String libelle;
    private String niveau;

    public Classe() {}

    public Classe(String libelle, String niveau) {
        this.libelle = libelle;
        this.niveau = niveau;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getAnneeScolaireId() { return anneeScolaireId; }
    public void setAnneeScolaireId(int anneeScolaireId) { this.anneeScolaireId = anneeScolaireId; }
    public String getLibelle() { return libelle; }
    public void setLibelle(String libelle) { this.libelle = libelle; }
    public String getNiveau() { return niveau; }
    public void setNiveau(String niveau) { this.niveau = niveau; }

    @Override
    public String toString() { return libelle + " (" + niveau + ")"; }
}
