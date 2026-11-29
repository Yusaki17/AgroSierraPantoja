package pe.edu.upeu.agrosierrapantoja.dominio.error;

public class ConflictoNegocio extends RuntimeException {
    public ConflictoNegocio(String mensaje) { super(mensaje); }
}
