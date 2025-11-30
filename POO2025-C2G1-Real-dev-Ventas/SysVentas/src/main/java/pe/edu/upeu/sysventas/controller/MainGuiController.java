package pe.edu.upeu.sysventas.controller;

import javafx.scene.chart.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.layout.HBox;
import pe.edu.upeu.sysventas.model.Producto;
import pe.edu.upeu.sysventas.service.ProductoIService;
import pe.edu.upeu.sysventas.service.IVentaService;
import java.util.Map;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Controller;
import pe.edu.upeu.sysventas.dto.MenuMenuItenTO;
import pe.edu.upeu.sysventas.dto.SessionManager;
import pe.edu.upeu.sysventas.service.IMenuMenuItemDao;
import pe.edu.upeu.sysventas.utils.UtilsX;

import java.io.IOException;
import java.util.List;
import java.util.Properties;
import java.util.prefs.Preferences;

@Controller
public class MainGuiController {

    @Autowired
    private ProductoIService productoService;
    @Autowired
    private IVentaService ventaService;
    @Autowired
    private ApplicationContext context;
    UtilsX util = new UtilsX();
    Preferences userPrefs = Preferences.userRoot();
    Properties myresources = new Properties();

    @Autowired
    IMenuMenuItemDao mmiDao;

    @FXML
    private TabPane tabPaneFx;
    @FXML
    private FlowPane panelInicio;
    @FXML
    private HBox panelDashboard; // <--- ESTO FALTABA VINCULAR
    @FXML
    private VBox bottomBox;
    @FXML
    private BorderPane bp;
    @FXML
    private Label lblUsuario;

    List<MenuMenuItenTO> lista;
    private Parent parent;
    Stage stage;

    @FXML
    public void initialize() {
        Platform.runLater(() -> {
            stage = (Stage) tabPaneFx.getScene().getWindow();
            if (lblUsuario != null) {
                lblUsuario.setText("Hola, " + SessionManager.getInstance().getUserName());
            }
        });

        graficarMenus();
        dibujarDashboard(); // Dibuja la primera vez

        // --- NUEVO: DETECTOR DE CAMBIO DE PESTAÑA ---
        tabPaneFx.getSelectionModel().selectedItemProperty().addListener((observable, oldTab, newTab) -> {
            // Si la nueva pestaña seleccionada es "Inicio | Dashboard"...
            if (newTab != null && newTab.getText().contains("Inicio")) {
                System.out.println("🔄 Actualizando Dashboard...");
                dibujarDashboard(); // ... ¡REDIBUJA LOS GRÁFICOS!
            }
        });
        // ---------------------------------------------
    }

    // --- NUEVO MÉTODO PARA LOS GRÁFICOS ---
    private void dibujarDashboard() {
        if (panelDashboard == null) return;
        panelDashboard.getChildren().clear();

        try {
            List<Producto> productos = productoService.findAll();

            // 1. GRÁFICO CIRCULAR: STOCK TOTAL POR MARCA
            // Antes contábamos modelos, ahora SUMAMOS el campo 'stock'
            Map<String, Double> stockPorMarca = productos.stream()
                    .collect(Collectors.groupingBy(
                            p -> p.getMarca().getNombre(),
                            Collectors.summingDouble(Producto::getStock) // <--- EL CAMBIO CLAVE
                    ));

            ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
            for (Map.Entry<String, Double> entry : stockPorMarca.entrySet()) {
                pieData.add(new PieChart.Data(entry.getKey(), entry.getValue()));
            }

            PieChart pieChart = new PieChart(pieData);
            pieChart.setTitle("Volumen de Stock por Marca");
            pieChart.setLabelsVisible(true);
            pieChart.setLegendSide(javafx.geometry.Side.RIGHT);
            pieChart.setPrefSize(500, 350);
            pieChart.setStyle("-fx-background-color: white; -fx-background-radius: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 10, 0, 0, 0);");

            // 2. GRÁFICO DE BARRAS: STOCK TOTAL POR CATEGORÍA
            CategoryAxis xAxis = new CategoryAxis();
            xAxis.setLabel("Categoría");
            NumberAxis yAxis = new NumberAxis();
            yAxis.setLabel("Unidades Disponibles"); // Etiqueta más clara

            BarChart<String, Number> barChart = new BarChart<>(xAxis, yAxis);
            barChart.setTitle("Inventario Físico Real");
            barChart.setLegendVisible(false);

            XYChart.Series<String, Number> series = new XYChart.Series<>();

            // Sumamos el stock real por categoría
            Map<String, Double> stockPorCat = productos.stream()
                    .collect(Collectors.groupingBy(
                            p -> p.getCategoria().getNombre(),
                            Collectors.summingDouble(Producto::getStock) // <--- EL CAMBIO CLAVE
                    ));

            for (Map.Entry<String, Double> entry : stockPorCat.entrySet()) {
                // Agregamos tooltip o etiqueta al nodo (opcional, visual)
                XYChart.Data<String, Number> data = new XYChart.Data<>(entry.getKey(), entry.getValue());
                series.getData().add(data);
            }

            barChart.getData().add(series);
            barChart.setPrefSize(500, 350);
            barChart.setStyle("-fx-background-color: white; -fx-background-radius: 15; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 10, 0, 0, 0);");

            // Agregar al panel
            panelDashboard.getChildren().addAll(pieChart, barChart);

        } catch (Exception e) {
            System.err.println("Error dibujando dashboard: " + e.getMessage());
        }
    }

    // --- TU CÓDIGO ORIGINAL DE MENÚS (INTACTO) ---
    class MenuButtonListener {
        Map<String, String[]> menuConfig;

        MenuButtonListener() {
            menuConfig = mmiDao.accesosAutorizados(lista);
        }

        public void handle(ActionEvent e) {
            String id = ((Control) e.getSource()).getId();
            if (menuConfig.containsKey(id)) {
                String[] cfg = menuConfig.get(id);
                if (cfg[2].equals("S")) {
                    redireccionar(cfg[0]);
                } else {
                    abrirTabConFXML(cfg[0], cfg[1]);
                }
            }
        }

        private void abrirTabConFXML(String fxmlPath, String tituloTab) {
            try {
                for (Tab tab : tabPaneFx.getTabs()) {
                    if (tab.getText().equals(tituloTab)) {
                        tabPaneFx.getSelectionModel().select(tab);
                        return;
                    }
                }
                FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
                loader.setControllerFactory(context::getBean);
                Parent root = loader.load();
                ScrollPane scrollPane = new ScrollPane(root);
                scrollPane.setFitToWidth(true);
                scrollPane.setFitToHeight(true);
                Tab newTab = new Tab(tituloTab, scrollPane);
                tabPaneFx.getTabs().add(newTab);
                tabPaneFx.getSelectionModel().select(newTab);
            } catch (IOException e) {
                throw new RuntimeException("Error al cargar FXML: " + fxmlPath, e);
            }
        }

        private void redireccionar(String fxmlPath) {
            tabPaneFx.getTabs().clear();
            try {
                FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource(fxmlPath));
                fxmlLoader.setControllerFactory(context::getBean);
                parent = fxmlLoader.load();
                Scene scene = new Scene(parent);
                stage.sizeToScene();
                stage.setScene(scene);
                stage.centerOnScreen();
                stage.show();
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        }
    }

    private List<MenuMenuItenTO> listaAccesos() {
        myresources = util.detectLanguage(userPrefs.get("IDIOMAX", "es"));
        return mmiDao.listaAccesos(SessionManager.getInstance().getUserPerfil(), myresources);
    }

    private void graficarMenus() {
        System.out.println("====== INICIO DIAGNÓSTICO ======");
        System.out.println("Usuario: " + SessionManager.getInstance().getUserName());
        System.out.println("Perfil ID: " + SessionManager.getInstance().getUserPerfil());

        lista = listaAccesos();
        System.out.println("Botones encontrados en BD: " + lista.size());

        for (MenuMenuItenTO item : lista) {
            System.out.println(" -> BOTÓN: " + item.getMenuitemnombre() + " (ID: " + item.getIdNombreObj() + ")");
        }
        System.out.println("================================");

        if (panelInicio != null) panelInicio.getChildren().clear();
        if (bottomBox != null) bottomBox.getChildren().clear();

        MenuButtonListener d = new MenuButtonListener();

        // Lista de ítems manuales para evitar duplicación de los originales de la BD
        java.util.Set<String> itemsManuales = java.util.Set.of(
                "ADMINISTRAR PRODUCTO", "REG. CLIENTE", "REG. VENTA", "REPORTE", "SOPORTE TÉCNICO", "VER STOCK"
        );

        // 1. BOTONES DESDE BASE DE DATOS (Solo para los que no están hardcodeados)
        for (MenuMenuItenTO mmix : lista) {
            String nombreItem = mmix.getMenuitemnombre();
            boolean esSalir = nombreItem.equalsIgnoreCase("Salir") || nombreItem.equalsIgnoreCase("Cerrar Sesión");

            // Si el ítem ya está en nuestra lista manual, lo saltamos (evita zombies)
            if (itemsManuales.contains(nombreItem.toUpperCase())) {
                continue;
            }

            if (esSalir) {
                // Botón Salir
                Button btnSalir = new Button("Cerrar Sesión");
                btnSalir.setId("mi" + mmix.getIdNombreObj());
                btnSalir.setMaxWidth(Double.MAX_VALUE);
                btnSalir.getStyleClass().add("logout-button");
                btnSalir.setOnAction(d::handle);
                if (bottomBox != null) bottomBox.getChildren().add(btnSalir);

            } else if (!nombreItem.equals("")) {
                // Dibujar cualquier otro ítem que no sea esencial
                Button card = new Button(nombreItem);
                card.setId("mi" + mmix.getIdNombreObj());
                card.getStyleClass().add("card-button");
                card.setOnAction(d::handle);

                // Estilos básicos para ítems no esenciales
                card.setStyle("-fx-background-color: #cbd5e1;");

                if (panelInicio != null) panelInicio.getChildren().add(card);
            }
        }

        // --- 2. BLOQUE DE BOTONES MANUALES (HARDCODED) ---
        // Usamos una función lambda reutilizable para simplificar la apertura de tabs
        java.util.function.Consumer<java.util.AbstractMap.SimpleEntry<String, String>> openTabAction = entry -> {
            try {
                String fxmlPath = entry.getValue();
                String tituloTab = entry.getKey();
                for (Tab tab : tabPaneFx.getTabs()) {
                    if (tab.getText().equals(tituloTab)) {
                        tabPaneFx.getSelectionModel().select(tab);
                        return;
                    }
                }
                FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
                loader.setControllerFactory(context::getBean);
                Parent root = loader.load();
                ScrollPane scrollPane = new ScrollPane(root);
                scrollPane.setFitToWidth(true);
                scrollPane.setFitToHeight(true);
                Tab newTab = new Tab(tituloTab, scrollPane);
                tabPaneFx.getTabs().add(newTab);
                tabPaneFx.getSelectionModel().select(newTab);
            } catch (Exception ex) {
                System.err.println("Error abriendo módulo: " + entry.getKey() + " | " + ex.getMessage());
                ex.printStackTrace();
            }
        };

        if (panelInicio != null) {

            // Administrar Producto
            Button btnAdminProd = new Button("Administrar Producto");
            btnAdminProd.setId("btnAdminProd");
            btnAdminProd.getStyleClass().add("card-button");
            btnAdminProd.setStyle("-fx-background-color: #F8FAFC; -fx-text-fill: #1e293b; -fx-border-color: #CBD5E1; -fx-border-width: 1px;");
            btnAdminProd.setOnAction(e -> openTabAction.accept(new java.util.AbstractMap.SimpleEntry<>("Gestión Productos", "/view/main_producto.fxml")));
            panelInicio.getChildren().add(btnAdminProd);

            // Reg. Cliente (Azul Vivo)
            Button btnClienteManual = new Button("Reg. Cliente");
            btnClienteManual.setId("btnClienteManual");
            btnClienteManual.getStyleClass().add("card-button");
            btnClienteManual.setStyle("-fx-background-color: #60A5FA; -fx-text-fill: white;");
            btnClienteManual.setOnAction(e -> openTabAction.accept(new java.util.AbstractMap.SimpleEntry<>("Registro de Clientes", "/view/main_cliente.fxml")));
            panelInicio.getChildren().add(btnClienteManual);

            // Reg. Venta (Verde)
            Button btnVentaManual = new Button("Reg. Venta");
            btnVentaManual.setId("btnVentaManual");
            btnVentaManual.getStyleClass().add("card-button");
            btnVentaManual.setStyle("-fx-background-color: #10B981; -fx-text-fill: white;");
            btnVentaManual.setOnAction(e -> openTabAction.accept(new java.util.AbstractMap.SimpleEntry<>("Punto de Venta", "/view/main_venta.fxml")));
            panelInicio.getChildren().add(btnVentaManual);

            // Reporte (Oscuro)
            Button btnReporteManual = new Button("Reporte");
            btnReporteManual.setId("btnReporteManual");
            btnReporteManual.getStyleClass().add("card-button");
            btnReporteManual.setStyle("-fx-background-color: #334155; -fx-text-fill: white;");
            btnReporteManual.setOnAction(e -> openTabAction.accept(new java.util.AbstractMap.SimpleEntry<>("Gestión Reportes", "/view/main_reporte.fxml")));
            panelInicio.getChildren().add(btnReporteManual);

            // Soporte Técnico (Naranja)
            Button btnSoporteManual = new Button("Soporte Técnico");
            btnSoporteManual.setId("btnSoporteManual");
            btnSoporteManual.getStyleClass().add("card-button");
            btnSoporteManual.setStyle("-fx-background-color: #F59E0B; -fx-text-fill: white;");
            btnSoporteManual.setOnAction(e -> openTabAction.accept(new java.util.AbstractMap.SimpleEntry<>("Soporte Técnico", "/view/soporte.fxml")));
            panelInicio.getChildren().add(btnSoporteManual);

            // Ver Stock (Morado)
            Button btnStockManual = new Button("Ver Stock");
            btnStockManual.setId("btnStockManual");
            btnStockManual.getStyleClass().add("card-button");
            btnStockManual.setStyle("-fx-background-color: #8B5CF6; -fx-text-fill: white;");
            btnStockManual.setOnAction(e -> openTabAction.accept(new java.util.AbstractMap.SimpleEntry<>("Inventario Valorizado", "/view/stock.fxml")));
            panelInicio.getChildren().add(btnStockManual);
        }
    }
}