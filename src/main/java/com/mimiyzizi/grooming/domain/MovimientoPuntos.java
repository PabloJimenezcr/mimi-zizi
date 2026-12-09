package com.mimiyzizi.grooming.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(
    name = "movimientos_puntos",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_movimientos_clave_evento",
            columnNames = "clave_evento"
        )
    },
    indexes = {
        @Index(
            name = "idx_movimientos_cliente_fecha",
            columnList = "id_usuario, fecha_movimiento"
        ),
        @Index(
            name = "idx_movimientos_cita",
            columnList = "id_cita"
        )
    }
)
public class MovimientoPuntos {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_movimiento")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cita", nullable = false)
    private Cita cita;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 20)
    private TipoMovimientoPuntos tipo;

    @Column(name = "fecha_movimiento", nullable = false)
    private LocalDateTime fechaMovimiento;

    @Column(name = "cantidad", nullable = false)
    private Integer cantidad;

    @Column(name = "motivo", nullable = false, length = 255)
    private String motivo;

    @Column(name = "valor_colones", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorColones = BigDecimal.ZERO;

    @Column(name = "clave_evento", nullable = false, unique = true, length = 100)
    private String claveEvento;

    @PrePersist
    protected void antesDeGuardar() {
        if (fechaMovimiento == null) {
            fechaMovimiento = LocalDateTime.now(
                ZoneId.of("America/Costa_Rica")
            );
        }
    }

    public Long getId() {
        return id;
    }

    public Usuario getCliente() {
        return cliente;
    }

    public void setCliente(Usuario cliente) {
        this.cliente = cliente;
    }

    public Cita getCita() {
        return cita;
    }

    public void setCita(Cita cita) {
        this.cita = cita;
    }

    public TipoMovimientoPuntos getTipo() {
        return tipo;
    }

    public void setTipo(TipoMovimientoPuntos tipo) {
        this.tipo = tipo;
    }

    public LocalDateTime getFechaMovimiento() {
        return fechaMovimiento;
    }

    public void setFechaMovimiento(LocalDateTime fechaMovimiento) {
        this.fechaMovimiento = fechaMovimiento;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public BigDecimal getValorColones() {
        return valorColones;
    }

    public void setValorColones(BigDecimal valorColones) {
        this.valorColones = valorColones;
    }

    public String getClaveEvento() {
        return claveEvento;
    }

    public void setClaveEvento(String claveEvento) {
        this.claveEvento = claveEvento;
    }
}