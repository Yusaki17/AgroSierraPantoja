package pe.edu.upeu.agrosierrapantoja.dominio.error;

import java.util.Map;

public class ParametrosInvalidos extends RuntimeException {
    private final Map<String, String> campos;
    public ParametrosInvalidos(Map<String, String> campos) {
        super("Parámetros inválidos");
        this.campos = Map.copyOf(campos);
    }
    public Map<String, String> getCampos() { return campos; }
}
