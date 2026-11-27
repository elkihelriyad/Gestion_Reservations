package reseau;

import java.io.Serializable;

public class Request implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final String AUTHENTIFIER = "AUTHENTIFIER";
    public static final String LISTER_SALLES = "LISTER_SALLES";
    public static final String AJOUTER_SALLE = "AJOUTER_SALLE";
    public static final String MODIFIER_SALLE = "MODIFIER_SALLE";
    public static final String SUPPRIMER_SALLE = "SUPPRIMER_SALLE";
    public static final String LISTER_RESERVATIONS = "LISTER_RESERVATIONS";
    public static final String AJOUTER_RESERVATION = "AJOUTER_RESERVATION";
    public static final String MODIFIER_RESERVATION = "MODIFIER_RESERVATION";
    public static final String ANNULER_RESERVATION = "ANNULER_RESERVATION";
    public static final String SUPPRIMER_RESERVATION = "SUPPRIMER_RESERVATION";

    private String action;
    private Object donnees;

    public Request(String action, Object donnees) {
        this.action = action;
        this.donnees = donnees;
    }

    public String getAction() {
        return action;
    }

    public Object getDonnees() {
        return donnees;
    }
}
