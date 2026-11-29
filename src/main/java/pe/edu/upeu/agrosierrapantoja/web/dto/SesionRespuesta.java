package pe.edu.upeu.agrosierrapantoja.web.dto;

import java.util.Set;

public record SesionRespuesta(String token, String usuario, String rol, Set<String> privilegios) {}
