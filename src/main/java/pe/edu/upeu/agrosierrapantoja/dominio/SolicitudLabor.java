package pe.edu.upeu.agrosierrapantoja.dominio;

import jakarta.persistence.*;

@Entity
@Table(name = "solicitud_labor", uniqueConstraints = @UniqueConstraint(
        name = "uk_solicitud_labor", columnNames = {"usuario_id", "clave"}))
public class SolicitudLabor {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, updatable = false)
    private Long usuarioId;
    @Column(nullable = false, updatable = false, length = 100)
    private String clave;
    @Column(nullable = false, updatable = false, length = 64)
    private String huella;
    @Column(nullable = false, updatable = false)
    private Long laborId;

    protected SolicitudLabor() {}
    public SolicitudLabor(Long usuarioId, String clave, String huella, Long laborId) {
        this.usuarioId = usuarioId;
        this.clave = clave;
        this.huella = huella;
        this.laborId = laborId;
    }
    public String getHuella() { return huella; }
    public Long getLaborId() { return laborId; }
}
