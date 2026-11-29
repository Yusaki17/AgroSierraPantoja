package pe.edu.upeu.agrosierrapantoja.dominio.error;

public class SinPermiso extends RuntimeException {
    public SinPermiso(String mensaje) { super(mensaje); }
}
