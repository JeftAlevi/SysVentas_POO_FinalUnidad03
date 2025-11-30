package pe.edu.upeu.sysventas.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
@Entity
@Table(name = "upeu_soporte")
public class Soporte {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_soporte")
    private Long idSoporte;

    @Column(name = "dniruc", nullable = false, length = 20)
    private String dniruc;

    @Column(name = "nombre_cliente", length = 100)
    private String nombreCliente;

    @Column(name = "celular", length = 20)
    private String celular;

    @Column(name = "equipo_tipo", length = 50)
    private String equipoTipo; // Laptop, PC, Impresora

    @Column(name = "marca_modelo", length = 100)
    private String marcaModelo;

    @Column(name = "serie_equipo", length = 50)
    private String serieEquipo;

    @Column(name = "problema_reportado")
    private String problemaReportado;

    @Column(name = "diagnostico_tecnico")
    private String diagnosticoTecnico;

    @Column(name = "costo_servicio")
    private Double costoServicio;

    @Column(name = "adelanto")
    private Double adelanto;

    @Column(name = "fecha_ingreso")
    private String fechaIngreso;

    @Column(name = "fecha_entrega")
    private String fechaEntrega;

    @Column(name = "estado", length = 20)
    private String estado; // Pendiente, Reparado, Entregado

    @ManyToOne
    @JoinColumn(name = "id_usuario", referencedColumnName = "id_usuario")
    private Usuario usuario; // Quien recepcionó el equipo
}