package pe.edu.upeu.sysventas.controller;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.awt.Desktop;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import pe.edu.upeu.sysventas.components.Toast;
import pe.edu.upeu.sysventas.dto.SessionManager;
import pe.edu.upeu.sysventas.model.Soporte;
import pe.edu.upeu.sysventas.service.ISoporteService;
import pe.edu.upeu.sysventas.service.IUsuarioService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

@Controller
public class SoporteController {

    // Componentes de la interfaz (FXML)
    @FXML private TextField txtDni, txtNombre, txtCelular, txtEquipo, txtMarca, txtSerie;
    @FXML private TextArea txtProblema, txtDiagnostico;
    @FXML private TextField txtCosto, txtAdelanto;
    @FXML private ComboBox<String> cbxEstado;
    @FXML private TextField txtBuscar;

    // Tabla y Columnas
    @FXML private TableView<Soporte> tablaSoporte;
    @FXML private TableColumn<Soporte, String> colCliente, colEquipo, colFalla, colEstado, colFecha;

    @FXML private AnchorPane miContenedor;

    // Servicios
    @Autowired private ISoporteService soporteService;
    @Autowired private IUsuarioService usuarioService;

    private ObservableList<Soporte> listaSoporte;
    private FilteredList<Soporte> filtroSoporte;

    @FXML
    public void initialize() {
        // 1. Inicializar el ComboBox de Estados
        cbxEstado.getItems().addAll("RECIBIDO", "EN REVISION", "REPARADO", "ENTREGADO", "CANCELADO");
        cbxEstado.getSelectionModel().selectFirst();

        // 2. Configurar Columnas
        colCliente.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getNombreCliente()));
        colEquipo.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getEquipoTipo() + " " + cellData.getValue().getMarcaModelo()));
        colFalla.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getProblemaReportado()));
        colEstado.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getEstado()));
        colFecha.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getFechaIngreso()));

        // --- COLORES EN TABLA ---
        colEstado.setCellFactory(column -> new TableCell<Soporte, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (item == null || empty) {
                    setText(null); setStyle("");
                } else {
                    setText(item);
                    if (item.equals("ENTREGADO")) setStyle("-fx-text-fill: white; -fx-background-color: #10B981; -fx-alignment: CENTER; -fx-font-weight: bold;");
                    else if (item.equals("REPARADO")) setStyle("-fx-text-fill: white; -fx-background-color: #3B82F6; -fx-alignment: CENTER; -fx-font-weight: bold;");
                    else if (item.equals("CANCELADO")) setStyle("-fx-text-fill: white; -fx-background-color: #EF4444; -fx-alignment: CENTER;");
                    else setStyle("-fx-text-fill: black; -fx-alignment: CENTER;");
                }
            }
        });

        // 3. Cargar datos
        cargarDatosTabla();

        // 4. Buscador
        if(txtBuscar != null) {
            txtBuscar.textProperty().addListener((observable, oldValue, newValue) -> {
                filtroSoporte.setPredicate(soporte -> {
                    if (newValue == null || newValue.isEmpty()) return true;
                    String lower = newValue.toLowerCase();
                    if (soporte.getNombreCliente() != null && soporte.getNombreCliente().toLowerCase().contains(lower)) return true;
                    if (soporte.getDniruc() != null && soporte.getDniruc().contains(lower)) return true;
                    return false;
                });
            });
        }

        // 5. Cargar al dar clic
        tablaSoporte.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != null) cargarFormulario(newSelection);
        });

        // --- RESTRICCIONES DE ENTRADA (Solo Números) ---
        txtDni.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.matches("\\d*")) txtDni.setText(newVal.replaceAll("[^\\d]", ""));
            if (txtDni.getText().length() > 11) txtDni.setText(oldVal);
        });
        txtCelular.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.matches("\\d*")) txtCelular.setText(newVal.replaceAll("[^\\d]", ""));
        });
        txtCosto.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.matches("\\d*(\\.\\d*)?")) txtCosto.setText(oldVal);
        });
        txtAdelanto.textProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal.matches("\\d*(\\.\\d*)?")) txtAdelanto.setText(oldVal);
        });
    }

    private void cargarDatosTabla() {
        listaSoporte = FXCollections.observableArrayList(soporteService.findAll());
        filtroSoporte = new FilteredList<>(listaSoporte, p -> true);
        tablaSoporte.setItems(filtroSoporte);
    }

    @FXML
    public void registrarSoporte() {
        // --- 1. VALIDACIÓN DE CAMPOS ---
        if (!validarCampos(txtDni, txtNombre, txtEquipo, txtMarca)) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Campos Incompletos");
            alert.setHeaderText(null);
            alert.setContentText("Por favor, llene los campos obligatorios marcados en rojo.");
            alert.showAndWait();
            return;
        }

        try {
            Soporte s = new Soporte();
            s.setDniruc(txtDni.getText());
            s.setNombreCliente(txtNombre.getText());
            s.setCelular(txtCelular.getText());
            s.setEquipoTipo(txtEquipo.getText());
            s.setMarcaModelo(txtMarca.getText());
            s.setSerieEquipo(txtSerie.getText());
            s.setProblemaReportado(txtProblema.getText());
            s.setDiagnosticoTecnico(txtDiagnostico.getText());

            s.setCostoServicio(txtCosto.getText().isEmpty() ? 0.0 : Double.parseDouble(txtCosto.getText()));
            s.setAdelanto(txtAdelanto.getText().isEmpty() ? 0.0 : Double.parseDouble(txtAdelanto.getText()));
            s.setEstado(cbxEstado.getValue());

            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            s.setFechaIngreso(LocalDateTime.now().format(dtf));

            s.setUsuario(usuarioService.findById(SessionManager.getInstance().getUserId()));

            soporteService.save(s);
            imprimirTicketRecepcion(s);

            Toast.showToast((Stage) miContenedor.getScene().getWindow(), "Equipo registrado correctamente", 2000, 500, 500);
            limpiarForm();
            cargarDatosTabla();

        } catch (Exception e) {
            System.out.println("Error al guardar: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Método para validar visualmente
    private boolean validarCampos(TextField... campos) {
        boolean valido = true;
        for (TextField campo : campos) {
            campo.getStyleClass().remove("text-field-error");
            if (campo.getText() == null || campo.getText().trim().isEmpty()) {
                campo.getStyleClass().add("text-field-error");
                valido = false;
            }
        }
        return valido;
    }

    @FXML
    public void nuevo() {
        // --- PREGUNTAR ANTES DE LIMPIAR ---
        if(!txtNombre.getText().isEmpty() || !txtEquipo.getText().isEmpty()){
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Limpiar Formulario");
            alert.setHeaderText("¿Desea limpiar los datos actuales?");
            Optional<ButtonType> result = alert.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK){
                limpiarForm();
                tablaSoporte.getSelectionModel().clearSelection();
            }
        } else {
            limpiarForm();
        }
    }

    public void imprimirTicketRecepcion(Soporte s) {
        try {
            // Guarda en ESCRITORIO
            String userHome = System.getProperty("user.home");
            String rutaArchivo = userHome + "/Desktop/Ticket_Soporte_" + s.getIdSoporte() + ".txt";
            File file = new File(rutaArchivo);
            FileWriter fileWriter = new FileWriter(file);
            PrintWriter pw = new PrintWriter(fileWriter);

            pw.println("********************************");
            pw.println("      NUTRIALES S.A.C.");
            pw.println("********************************");
            pw.println("FECHA:   " + s.getFechaIngreso());
            pw.println("CLIENTE: " + s.getNombreCliente());
            pw.println("DNI:     " + s.getDniruc());
            pw.println("--------------------------------");
            pw.println("EQUIPO:  " + s.getEquipoTipo());
            pw.println("MODELO:  " + s.getMarcaModelo());
            pw.println("FALLA:   " + s.getProblemaReportado());
            pw.println("--------------------------------");
            pw.println("ADELANTO: S/ " + s.getAdelanto());
            pw.println("********************************");
            pw.close();

            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(file);

        } catch (Exception e) {
            System.out.println("Error ticket: " + e.getMessage());
        }
    }

    private void cargarFormulario(Soporte s) {
        txtDni.setText(s.getDniruc());
        txtNombre.setText(s.getNombreCliente());
        txtCelular.setText(s.getCelular());
        txtEquipo.setText(s.getEquipoTipo());
        txtMarca.setText(s.getMarcaModelo());
        txtSerie.setText(s.getSerieEquipo());
        txtProblema.setText(s.getProblemaReportado());
        txtDiagnostico.setText(s.getDiagnosticoTecnico());
        txtCosto.setText(String.valueOf(s.getCostoServicio()));
        txtAdelanto.setText(String.valueOf(s.getAdelanto()));
        cbxEstado.setValue(s.getEstado());
    }

    private void limpiarForm() {
        txtDni.clear(); txtNombre.clear(); txtCelular.clear();
        txtEquipo.clear(); txtMarca.clear(); txtSerie.clear();
        txtProblema.clear(); txtDiagnostico.clear();
        txtCosto.clear(); txtAdelanto.clear();
        cbxEstado.getSelectionModel().selectFirst();
        // Quitar bordes rojos si quedaron
        txtDni.getStyleClass().remove("text-field-error");
        txtNombre.getStyleClass().remove("text-field-error");
        txtEquipo.getStyleClass().remove("text-field-error");
        txtMarca.getStyleClass().remove("text-field-error");
    }
}