package pe.edu.upeu.agrosierrapantoja.dominio;

import jakarta.persistence.*;

@Entity
@Table(name = "lotes")
public class Lote {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String codigo;
    @Column(nullable = false)
    private String nombre;
    @Column(nullable = false)
    private double hectareas;
    @Column(nullable = false)
    private String cultivo;
    @Column(nullable = false)
    private String valle;
    @Column(nullable = false)
    private boolean campaniaCerrada;
    @Column(nullable = false)
    private double dosisMaximaPorHectarea;

    protected Lote() {}
    public Lote(String codigo, String nombre, double hectareas, String cultivo, String valle,
                boolean campaniaCerrada, double dosisMaximaPorHectarea) {
        this.codigo = codigo;
        this.nombre = nombre;
        this.hectareas = hectareas;
        this.cultivo = cultivo;
        this.valle = valle;
        this.campaniaCerrada = campaniaCerrada;
        this.dosisMaximaPorHectarea = dosisMaximaPorHectarea;
    }
    public Long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public double getHectareas() { return hectareas; }
    public String getCultivo() { return cultivo; }
    public String getValle() { return valle; }
    public boolean isCampaniaCerrada() { return campaniaCerrada; }
    public double getDosisMaximaPorHectarea() { return dosisMaximaPorHectarea; }
}
