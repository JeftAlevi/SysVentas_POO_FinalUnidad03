package pe.edu.upeu.sysventas.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import pe.edu.upeu.sysventas.model.Producto;
import pe.edu.upeu.sysventas.service.ProductoIService;

import java.util.List;

@Controller
public class StockController {

    @FXML private TableView<Producto> tablaStock;
    @FXML private TableColumn<Producto, String> colProducto, colMarca, colCat, colStock, colPrecio, colTotal;
    @FXML private TextField txtBuscar;
    @FXML private Label lblTotalInventario; // Para mostrar el dinero total

    @Autowired private ProductoIService productoService;

    private ObservableList<Producto> listaProductos;
    private FilteredList<Producto> filtroProductos;

    @FXML
    public void initialize() {
        configurarTabla();
        cargarDatos();
    }

    private void configurarTabla() {
        colProducto.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getNombre()));
        colMarca.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getMarca().getNombre()));
        colCat.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().getCategoria().getNombre()));

        // Stock
        colStock.setCellValueFactory(data -> new SimpleStringProperty(String.valueOf(data.getValue().getStock())));

        // Precio Unitario
        colPrecio.setCellValueFactory(data -> new SimpleStringProperty("S/ " + data.getValue().getPu()));

        // Valor Total (Stock * Precio)
        colTotal.setCellValueFactory(data -> {
            double total = data.getValue().getStock() * data.getValue().getPu();
            return new SimpleStringProperty("S/ " + String.format("%.2f", total));
        });

        // --- COLORES DE ALERTA ---
        tablaStock.setRowFactory(tv -> new TableRow<Producto>() {
            @Override
            protected void updateItem(Producto item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setStyle("");
                } else {
                    if (item.getStock() <= 5) {
                        // ROJO (Crítico)
                        setStyle("-fx-background-color: #FECACA; -fx-text-background-color: #7F1D1D;");
                    } else if (item.getStock() <= 10) {
                        // AMARILLO (Advertencia)
                        setStyle("-fx-background-color: #FEF3C7; -fx-text-background-color: #78350F;");
                    } else {
                        // NORMAL
                        setStyle("");
                    }
                }
            }
        });
    }

    private void cargarDatos() {
        List<Producto> productos = productoService.findAll();
        listaProductos = FXCollections.observableArrayList(productos);
        filtroProductos = new FilteredList<>(listaProductos, p -> true);
        tablaStock.setItems(filtroProductos);

        // Calcular Valor Total del Inventario
        double valorTotal = productos.stream()
                .mapToDouble(p -> p.getStock() * p.getPu())
                .sum();
        lblTotalInventario.setText("S/ " + String.format("%.2f", valorTotal));

        // Buscador
        txtBuscar.textProperty().addListener((obs, oldVal, newVal) -> {
            filtroProductos.setPredicate(p -> {
                if (newVal == null || newVal.isEmpty()) return true;
                String lower = newVal.toLowerCase();
                return p.getNombre().toLowerCase().contains(lower)
                        || p.getMarca().getNombre().toLowerCase().contains(lower);
            });
        });
    }

    @FXML
    public void refrescar() {
        cargarDatos();
    }
}