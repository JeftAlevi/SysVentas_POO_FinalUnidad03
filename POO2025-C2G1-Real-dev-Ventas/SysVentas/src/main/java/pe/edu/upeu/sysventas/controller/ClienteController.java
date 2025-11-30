package pe.edu.upeu.sysventas.controller;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane; // Importar AnchorPane
import javafx.stage.Stage; // Importar Stage
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import pe.edu.upeu.sysventas.components.Toast;
import pe.edu.upeu.sysventas.enums.TipoDocumento;
import pe.edu.upeu.sysventas.model.Cliente;
import pe.edu.upeu.sysventas.service.IClienteService;

import java.util.Arrays;

@Controller
public class ClienteController {

    @FXML private TextField txtDniRuc, txtNombres, txtRepLegal;
    @FXML private ComboBox<TipoDocumento> cbxTipoDoc;
    @FXML private TableView<Cliente> tablaClientes;
    @FXML private TableColumn<Cliente, String> colDniRuc, colNombres, colRepLegal, colTipoDoc;

    // --- CAMPO AGREGADO PARA REFERENCIA DE VENTANA ---
    @FXML private AnchorPane miContenedor;
    private Stage stage;
    // -------------------------------------------------

    @Autowired private IClienteService clienteService;

    private ObservableList<Cliente> listaClientes;

    @FXML
    public void initialize() {
        // 1. Obtener la referencia de la ventana (Stage)
        Platform.runLater(() -> {
            // miContenedor debe tener el fx:id en el FXML
            if (miContenedor != null && miContenedor.getScene() != null) {
                stage = (Stage) miContenedor.getScene().getWindow();
            }
        });

        // 2. Inicializar ComboBox
        cbxTipoDoc.getItems().addAll(Arrays.asList(TipoDocumento.values()));
        cbxTipoDoc.getSelectionModel().selectFirst();

        // 3. Configurar columnas
        colDniRuc.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getDniruc()));
        colNombres.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getNombres()));
        colRepLegal.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getRepLegal()));
        colTipoDoc.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getTipoDocumento().name()));

        listarClientes();
    }

    private void listarClientes() {
        tablaClientes.getItems().clear();
        listaClientes = FXCollections.observableArrayList(clienteService.findAll());
        tablaClientes.setItems(listaClientes);
    }

    @FXML
    public void guardarCliente() {
        // Validación básica
        if (txtDniRuc.getText().length() < 8 || txtNombres.getText().isEmpty()) {
            // CORRECCIÓN: Usamos 'stage' en lugar de 'null'
            Toast.showToast(stage, "Rellene DNI/RUC y Nombres correctamente.", 2000, 300, 50);
            return;
        }

        try {
            Cliente c = Cliente.builder()
                    .dniruc(txtDniRuc.getText())
                    .nombres(txtNombres.getText())
                    .repLegal(txtRepLegal.getText())
                    .tipoDocumento(cbxTipoDoc.getValue())
                    .build();

            clienteService.save(c);
            // CORRECCIÓN: Usamos 'stage' en lugar de 'null'
            Toast.showToast(stage, "Cliente registrado con éxito.", 2000, 300, 50);
            limpiarForm();
            listarClientes();

        } catch (Exception e) {
            System.err.println("Error al guardar cliente: " + e.getMessage());
            // CORRECCIÓN: Usamos 'stage' en lugar de 'null'
            Toast.showToast(stage, "Error al guardar cliente. Verifique si el RUC/DNI ya existe.", 2000, 300, 50);
        }
    }

    @FXML
    public void nuevo() {
        limpiarForm();
    }

    private void limpiarForm() {
        txtDniRuc.clear();
        txtNombres.clear();
        txtRepLegal.clear();
        cbxTipoDoc.getSelectionModel().selectFirst();
        tablaClientes.getSelectionModel().clearSelection();
    }
}