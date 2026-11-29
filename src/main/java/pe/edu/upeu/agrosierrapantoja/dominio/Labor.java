package pe.edu.upeu.agrosierrapantoja.dominio;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "labores")
public class Labor {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lote_id", nullable = false, updatable = false)
    private Lote lote;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoLabor tipo;
    @Column(nullable = false)
    private LocalDate fecha;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "responsable_id", nullable = false, updatable = false)
    private Usuario responsable;
    @Column(nullable = false)
    private double cantidad;
    @Column(nullable = false, length = 2000)
    private String observacion;
    @Column(nullable = false, updatable = false)
    private Instant registradaEn;

    protected Labor() {}
    public Labor(Lote lote, TipoLabor tipo, LocalDate fecha, Usuario responsable,
                 double cantidad, String observacion, Instant registradaEn) {
        this.lote = lote;
        this.tipo = tipo;
        this.fecha = fecha;
        this.responsable = responsable;
        this.cantidad = cantidad;
        this.observacion = observacion;
        this.registradaEn = registradaEn;
    }
    public void corregir(TipoLabor tipo, LocalDate fecha, double cantidad, String observacion) {
        this.tipo = tipo;
        this.fecha = fecha;
        this.cantidad = cantidad;
        this.observacion = observacion;
    }

    public Long getId() { return id; }
    public Lote getLote() { return lote; }
    public TipoLabor getTipo() { return tipo; }
    public LocalDate getFecha() { return fecha; }
    public Usuario getResponsable() { return responsable; }
    public double getCantidad() { return cantidad; }
    public String getObservacion() { return observacion; }
    public Instant getRegistradaEn() { return registradaEn; }
}
