package modele;

import java.io.Serializable;

public class Salle implements Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String nom;
    private String type;
    private int capacite;
    private boolean disponible;

    public Salle() {
    }

    public Salle(String nom, String type, int capacite, boolean disponible) {
        this.nom = nom;
        this.type = type;
        this.capacite = capacite;
        this.disponible = disponible;
    }

    public Salle(int id, String nom, String type, int capacite, boolean disponible) {
        this(nom, type, capacite, disponible);
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public int getCapacite() {
        return capacite;
    }

    public void setCapacite(int capacite) {
        this.capacite = capacite;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }

    @Override
    public String toString() {
        if (disponible) {
            return nom;
        }
        return nom + " (indisponible)";
    }
}
