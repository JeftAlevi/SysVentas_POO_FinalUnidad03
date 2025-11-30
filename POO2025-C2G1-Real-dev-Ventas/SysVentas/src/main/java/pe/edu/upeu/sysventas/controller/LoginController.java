package pe.edu.upeu.sysventas.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Controller;
import pe.edu.upeu.sysventas.components.StageManager;
import pe.edu.upeu.sysventas.components.Toast;
import pe.edu.upeu.sysventas.dto.SessionManager;
import pe.edu.upeu.sysventas.model.Usuario;
import pe.edu.upeu.sysventas.service.IUsuarioService;

import java.io.IOException;

@Controller
public class LoginController {
    @Autowired
    private ApplicationContext context;
    @Autowired
    IUsuarioService us;
    @FXML
    TextField txtUsuario;
    @FXML
    PasswordField txtClave;
    @FXML
    Button btnIngresar;


    @FXML
    public void cerrar(ActionEvent event) {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.close();
        Platform.exit();
        System.exit(0);
    }

    @FXML
    public void login(ActionEvent event) throws IOException {
        // Obtenemos la referencia de la ventana actual para anclar la alerta
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();

        try {
            // 1. Intentar autenticar
            Usuario usu = us.loginUsuario(txtUsuario.getText(), new String(txtClave.getText()));

            if (usu != null) {
                // --- CASO DE ÉXITO: MOSTRAR BIENVENIDA Y CARGAR GUI ---

                // Mensaje de Bienvenida (Usamos Toast para que no bloquee)
                Toast.showToast(stage, "¡Bienvenido(a), " + usu.getUser() + "!", 2000, 300, 50);

                // Cargar datos de sesión
                SessionManager.getInstance().setUserId(usu.getIdUsuario());
                SessionManager.getInstance().setUserName(usu.getUser());
                SessionManager.getInstance().setUserPerfil(usu.getIdPerfil().getNombre());

                // Cargar la Ventana Principal (maingui.fxml)
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/maingui.fxml"));
                loader.setControllerFactory(context::getBean);
                Parent mainRoot = loader.load();

                // Configurar escena
                Screen screen = Screen.getPrimary();
                Rectangle2D bounds = screen.getBounds();
                Scene mainScene = new Scene(mainRoot, bounds.getWidth(), bounds.getHeight() - 30);
                mainScene.getStylesheets().add(getClass().getResource("/css/styles.css").toExternalForm());

                // Mostrar Stage
                Stage currentStage = (Stage) ((Node) event.getSource()).getScene().getWindow();
                currentStage.getIcons().add(new Image(getClass().getResource("/img/store.png").toExternalForm()));
                currentStage.setScene(mainScene);
                currentStage.setTitle("SysVentas Nutriales S.A.C.");
                currentStage.setX(bounds.getMinX());
                currentStage.setY(bounds.getMinY());
                currentStage.setResizable(true);
                // currentStage.setMaximized(true); // Opcional
                StageManager.setPrimaryStage(currentStage);
                currentStage.setWidth(bounds.getWidth());
                currentStage.setHeight(bounds.getHeight());
                currentStage.show();

            } else {
                // --- CASO DE FALLO: MOSTRAR ALERTA MODAL (BLOQUEANTE) ---
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Acceso Denegado");
                alert.setHeaderText("Credenciales Inválidas");
                alert.setContentText("El usuario o la contraseña son incorrectos. Intente de nuevo.");
                alert.showAndWait(); // Bloquea la ventana hasta que el usuario la cierre

                txtClave.requestFocus(); // Enfocar el campo de contraseña
            }
        } catch (Exception e) {
            System.err.println("Error fatal en el login: " + e.getMessage());
            e.printStackTrace();
            // Si hay un error de conexión, usamos un Toast genérico
            Toast.showToast(stage, "Error de sistema. Intente más tarde.", 2000, 300, 50);
        }
    }
}
