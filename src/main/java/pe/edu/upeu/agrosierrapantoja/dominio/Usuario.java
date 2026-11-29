package pe.edu.upeu.agrosierrapantoja.dominio;

import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String usuario;
    @Column(nullable = false)
    private String contrasena;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "rol", nullable = false)
    private Rol rol;

    protected Usuario() {}
    public Usuario(String usuario, String contrasena, Rol rol) {
        this.usuario = usuario;
        this.contrasena = contrasena;
        this.rol = rol;
    }
    public Long getId() { return id; }
    public String getUsuario() { return usuario; }
    public String getContrasena() { return contrasena; }
    public Rol getRol() { return rol; }
}
