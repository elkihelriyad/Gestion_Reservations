package reseau;

import java.io.Serializable;

public class Response implements Serializable {

    private static final long serialVersionUID = 1L;

    private boolean succes;
    private String message;
    private Object donnees;

    public Response(boolean succes, String message, Object donnees) {
        this.succes = succes;
        this.message = message;
        this.donnees = donnees;
    }

    public boolean isSucces() {
        return succes;
    }

    public String getMessage() {
        return message;
    }

    public Object getDonnees() {
        return donnees;
    }
}
