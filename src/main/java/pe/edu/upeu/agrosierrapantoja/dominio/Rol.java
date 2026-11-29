package pe.edu.upeu.agrosierrapantoja.dominio;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "roles")
public class Rol {
    @Id
    private String nombre;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "rol_privilegios", joinColumns = @JoinColumn(name = "rol"))
    @Column(name = "privilegio", nullable = false)
    private Set<String> privilegios = new HashSet<>();

    @Column(nullable = false)
    private boolean edicionLaboresGlobal;

    protected Rol() {}
    public boolean isEdicionLaboresGlobal() { return edicionLaboresGlobal; }
    public String getNombre() { return nombre; }
    public Set<String> getPrivilegios() { return Set.copyOf(privilegios); }
}
