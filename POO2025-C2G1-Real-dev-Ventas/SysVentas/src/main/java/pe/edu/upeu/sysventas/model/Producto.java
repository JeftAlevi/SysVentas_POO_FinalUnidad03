package pe.edu.upeu.sysventas.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
@Entity
@Table(name = "upeu_producto")
public class Producto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto")
    private Long idProducto;

    @NotNull(message = "El nombre no puede estar vacío")
    @Size(min = 2, max = 120, message = "El nombre debe tener entre 2 y 120 caracteres")
    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre; // Ej: "IdeaPad Gaming 3", "MacBook Air M1"

    // --- NUEVOS CAMPOS PARA LAPTOPS ---
    @Column(name = "procesador", length = 100)
    private String procesador; // Ej: "Intel Core i7 12700H"

    @Column(name = "ram", length = 50)
    private String ram; // Ej: "16GB DDR5"

    @Column(name = "disco", length = 50)
    private String disco; // Ej: "512GB SSD NVMe"

    @Column(name = "pantalla", length = 50)
    private String pantalla; // Ej: "15.6 FHD 144Hz"
    // ----------------------------------

    @Positive(message = "El Precio Unitario debe ser positivo")
    @Column(name = "pu", nullable = false)
    private Double pu;

    @PositiveOrZero(message = "El Precio Unitario Anterior debe ser positivo o cero")
    @Column(name = "puold", nullable = false)
    private Double puOld;

    @PositiveOrZero(message = "La utilidad debe ser positiva")
    @Column(name = "utilidad", nullable = false)
    private Double utilidad;

    @Positive(message = "El Stock debe ser positivo o cero")
    @Column(name = "stock", nullable = false)
    private Double stock;

    @PositiveOrZero(message = "El Stock Anterior debe ser positivo o cero")
    @Column(name = "stockold", nullable = false)
    private Double stockOld;

    @NotNull(message = "Categoria no puede estar vacío") // Ej: Gamer, Ultrabook, Oficina
    @ManyToOne
    @JoinColumn(name = "id_categoria", referencedColumnName = "id_categoria",
            nullable = false, foreignKey = @ForeignKey(name = "FK_CATEGORIA_PRODUCTO") )
    private Categoria categoria;

    @NotNull(message = "Marca no puede estar vacío") // Ej: Lenovo, Asus, HP
    @ManyToOne
    @JoinColumn(name = "id_marca", referencedColumnName = "id_marca",
            nullable = false, foreignKey = @ForeignKey(name = "FK_MARCA_PRODUCTO"))
    private Marca marca;

    @NotNull(message = "Unidad Medida no puede estar vacío") // Ej: Unidad, Caja
    @ManyToOne
    @JoinColumn(name = "id_unidad", referencedColumnName = "id_unidad",
            nullable = false, foreignKey = @ForeignKey(name = "FK_UNIDADMEDIDA_PRODUCTO"))
    private UnidadMedida unidadMedida;
}