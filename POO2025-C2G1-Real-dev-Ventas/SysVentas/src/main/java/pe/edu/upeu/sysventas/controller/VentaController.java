package pe.edu.upeu.sysventas.controller;

import com.github.anastaciocintra.escpos.EscPos;
import com.github.anastaciocintra.escpos.EscPosConst;
import com.github.anastaciocintra.escpos.Style;
import com.github.anastaciocintra.escpos.barcode.QRCode;
import com.github.anastaciocintra.output.PrinterOutputStream;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import net.sf.jasperreports.engine.JasperPrint;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import pe.edu.upeu.sysventas.components.*;
import pe.edu.upeu.sysventas.dto.ModeloDataAutocomplet;
import pe.edu.upeu.sysventas.dto.PersonaDto;
import pe.edu.upeu.sysventas.dto.SessionManager;
import pe.edu.upeu.sysventas.enums.TipoDocumento;
import pe.edu.upeu.sysventas.exception.ModelNotFoundException;
import pe.edu.upeu.sysventas.model.Cliente;
import pe.edu.upeu.sysventas.model.VentCarrito;
import pe.edu.upeu.sysventas.model.Venta;
import pe.edu.upeu.sysventas.model.VentaDetalle;
import pe.edu.upeu.sysventas.service.*;
import pe.edu.upeu.sysventas.utils.ConsultaDNI;
import pe.edu.upeu.sysventas.utils.PrinterManager;

import javax.print.PrintService;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;

@Controller
public class VentaController {
    @FXML TextField autocompCliente, dniRuc, razonSocial, txtDireccion,
            autocompProducto, nombreProducto, codigoPro, stockPro, cantidadPro, punitPro, preTPro,
            txtBaseImp, txtIgv, txtDescuento, txtImporteT;
    @FXML TableView<VentCarrito> tableView;
    @FXML Button btnRegCliente, btnRegCarrito, btnRegVenta;
    @FXML AnchorPane miContenedor;

    Stage stage;
    AutoCompleteTextField actfC;
    ModeloDataAutocomplet lastCliente;
    AutoCompleteTextField actf;
    ModeloDataAutocomplet lastProducto;

    @Autowired IClienteService cs;
    @Autowired ProductoIService ps;
    @Autowired ConsultaDNI cDni;
    @Autowired IVentCarritoService daoC;
    @Autowired IUsuarioService daoU;
    @Autowired IVentaService daoV;

    // daoVD YA NO SE USA AQUÍ, SE GUARDA EN CASCADA

    private JasperPrint jasperPrint;

    private final SortedSet<ModeloDataAutocomplet> entries=new TreeSet<>((o1, o2) -> o1.toString().compareToIgnoreCase(o2.toString()));
    private final SortedSet<ModeloDataAutocomplet> entriesC=new TreeSet<>((o1, o2) -> o1.toString().compareToIgnoreCase(o2.toString()));

    // --- CORRECCIÓN CRÍTICA EN REGISTRAR VENTA ---
    @FXML
    public void registrarVenta(){
        try {
            // 1. Crear Cabecera
            Venta to = Venta.builder()
                    .cliente(cs.findById(dniRuc.getText()))
                    .precioBase(Double.parseDouble(txtBaseImp.getText()))
                    .igv(Double.parseDouble(txtIgv.getText()))
                    .precioTotal(Double.parseDouble(txtImporteT.getText()))
                    .usuario(daoU.findById(SessionManager.getInstance().getUserId()))
                    .serie("V")
                    .tipoDoc("Factura")
                    .fechaGener(LocalDateTime.now())
                    .numDoc("00")
                    .build();

            // 2. Preparar Detalles
            List<VentCarrito> carritoList = daoC.listaCarritoCliente(dniRuc.getText());
            List<VentaDetalle> detalles = new ArrayList<>();

            if(carritoList != null) {
                for(VentCarrito car : carritoList) {
                    VentaDetalle vd = VentaDetalle.builder()
                            .venta(to) // Enlace Padre-Hijo
                            .producto(ps.findById(car.getProducto().getIdProducto())) // Refrescar objeto
                            .cantidad(car.getCantidad())
                            .descuento(0.0)
                            .pu(car.getPunitario())
                            .subtotal(car.getPtotal())
                            .build();
                    detalles.add(vd);
                }
            }

            // 3. Asignar lista a la Venta (ESTO ES LO QUE FALTABA)
            to.setVentaDetalles(detalles);

            // 4. Guardar TODO (Activa el descuento de stock)
            Venta ventaGuardada = daoV.save(to);

            // 5. Limpieza y Reportes
            daoC.deleteCarAll(dniRuc.getText());
            listar();

            // Imprimir
            jasperPrint = daoV.runReport(ventaGuardada.getIdVenta());
            Platform.runLater(()->{
                ReportAlert reportAlert = new ReportAlert(jasperPrint);
                reportAlert.show();
                print(ventaGuardada.getIdVenta()); // Imprimir Ticket Térmico
            });

        } catch (Exception e) {
            System.err.println("Error en venta: " + e.getMessage());
            e.printStackTrace();
            Toast.showToast((Stage) miContenedor.getScene().getWindow(), "Error: " + e.getMessage(), 3000, 500, 500);
        }
    }

    // ... (Métodos auxiliares sin cambios: initialize, listar, etc.) ...

    @FXML
    public void initialize(){
        Platform.runLater(()->{ stage=(Stage) miContenedor.getScene().getWindow(); });
        listarCliente();
        autoCompletarCliente();
        listarProducto();
        actf=new AutoCompleteTextField<>(entries, autocompProducto);
        autocompProducto.setOnKeyReleased(e->{
            lastProducto=(ModeloDataAutocomplet) actf.getLastSelectedObject();
            if(lastProducto!=null){
                nombreProducto.setText(lastProducto.getNameDysplay());
                codigoPro.setText(lastProducto.getIdx());
                String[] dato=lastProducto.getOtherData().split(":");
                punitPro.setText(dato[0]);
                stockPro.setText(dato[1]);
            }
        });
        personalizarTabla();
        btnRegCliente.setDisable(true);
        btnRegCarrito.setDisable(true);
    }

    public void listarProducto(){ entries.addAll(ps.listAutoCompletProducto()); }
    public void listarCliente(){ entriesC.clear(); entriesC.addAll(cs.listAutoCompletCliente()); }

    public void autoCompletarCliente(){
        actfC=new AutoCompleteTextField<>(entriesC, autocompCliente);
        autocompCliente.setOnKeyReleased(e->{
            lastCliente=(ModeloDataAutocomplet) actfC.getLastSelectedObject();
            if(lastCliente!=null){
                dniRuc.setText(lastCliente.getIdx());
                razonSocial.setText(lastCliente.getNameDysplay());
                listar();
            }else{
                btnRegCliente.setDisable(true);
                limpiarFormCliente();
            }
        });
    }

    public void limpiarFormCliente(){
        razonSocial.clear(); dniRuc.clear(); txtDireccion.clear();
    }

    public void listar(){
        tableView.getItems().clear();
        List<VentCarrito> lista=daoC.listaCarritoCliente(dniRuc.getText());
        double impoTotal=0;
        for(VentCarrito dato:lista){
            impoTotal+=Double.parseDouble(String.valueOf(dato.getPtotal()));
        }
        txtImporteT.setText(String.valueOf(impoTotal));
        double pv=impoTotal/1.18;
        txtBaseImp.setText(String.valueOf(Math.round(pv*100.0/100.0)));
        txtIgv.setText(String.valueOf(Math.round((pv*0.18)*100.0)/100.0));
        tableView.getItems().addAll(lista);
    }

    @FXML
    public void buscarClienteCdni(){
        limpiarFormCliente();
        PersonaDto p=cDni.consultarDNI(autocompCliente.getText());
        if(p!=null){
            razonSocial.setText(p.getNombre()+" "+p.getApellidoPaterno()+" "+p.getApellidoMaterno());
            dniRuc.setText(p.getDni());
            btnRegCliente.setDisable(false);
        }
    }

    public void deleteReg(VentCarrito obj){
        daoC.deleteById(obj.getIdCarrito());
        listar();
    }

    public void personalizarTabla(){
        TableViewHelper<VentCarrito> tableViewHelper=new TableViewHelper<>();
        LinkedHashMap<String, ColumnInfo> columns=new LinkedHashMap<>();
        columns.put("ID", new ColumnInfo("producto.idProducto", 60.0));
        columns.put("Producto", new ColumnInfo("nombreProducto", 200.0));
        columns.put("Cant.", new ColumnInfo("cantidad", 60.0));
        columns.put("P.Unit", new ColumnInfo("punitario", 80.0));
        columns.put("Total", new ColumnInfo("ptotal", 80.0));

        Consumer<VentCarrito> updateAction=(VentCarrito vc) -> { System.out.println("Update: "+vc); };
        Consumer<VentCarrito> deleteAction=(VentCarrito vc) -> { deleteReg(vc); };

        tableViewHelper.addColumnsInOrderWithSize(tableView, columns, updateAction, deleteAction);
    }

    @FXML
    public void guardarCliente(){
        try {
            Cliente c=Cliente.builder()
                    .dniruc(dniRuc.getText())
                    .nombres(razonSocial.getText())
                    .repLegal(razonSocial.getText())
                    .tipoDocumento(TipoDocumento.DNI).build();
            cs.save(c);
            listarCliente();
        } catch (Exception e) {}
    }

    @FXML
    public void calcularPT(){
        if(!cantidadPro.getText().isEmpty()){
            double dato=Double.parseDouble(cantidadPro.getText())*Double.parseDouble(punitPro.getText());
            preTPro.setText(String.valueOf(Math.round(dato*100.0)/100.0));
            btnRegCarrito.setDisable(false);
        }
    }

    @FXML
    public void registrarCarrito(){
        try {
            VentCarrito vc=VentCarrito.builder()
                    .dniruc(dniRuc.getText())
                    .producto(ps.findById(Long.parseLong(codigoPro.getText())))
                    .nombreProducto(nombreProducto.getText())
                    .cantidad(Double.parseDouble(cantidadPro.getText()))
                    .punitario(Double.parseDouble(punitPro.getText()))
                    .ptotal(Double.parseDouble(preTPro.getText()))
                    .estado(1)
                    .usuario(daoU.findById(SessionManager.getInstance().getUserId())).build();
            daoC.save(vc);
            listar();
        } catch (Exception e) {}
    }

    public void print(Long idv) {
        // Obtenemos la venta COMPLETA (con detalles)
        Venta vt = daoV.findById(idv);
        try {
            // Usamos tu PrinterManager inteligente
            PrintService printService = PrinterManager.getPrintService();
            if(printService == null) {
                System.out.println("No hay impresora configurada.");
                return;
            }

            PrinterOutputStream printerOutputStream = new PrinterOutputStream(printService);
            EscPos escpos = new EscPos(printerOutputStream);

            // Estilos
            Style titleStyle = new Style().setJustification(EscPosConst.Justification.Center).setBold(true).setFontSize(Style.FontSize._2, Style.FontSize._2);
            Style normal = new Style().setJustification(EscPosConst.Justification.Left_Default);
            Style center = new Style().setJustification(EscPosConst.Justification.Center);

            // Cabecera
            escpos.writeLF(titleStyle, "BOLETA DE VENTA");
            escpos.writeLF(center, "Nutriales S.A.C.");
            escpos.writeLF(center, "RUC: 20123456789");
            escpos.writeLF(center, "--------------------------------");
            escpos.writeLF(normal, "Cliente: " + vt.getCliente().getNombres());
            escpos.writeLF(normal, "DNI: " + vt.getCliente().getDniruc());
            escpos.writeLF(normal, "Fecha: " + vt.getFechaGener());
            escpos.writeLF(normal, "--------------------------------");
            escpos.writeLF(normal, "Cant  Detalle (Proc/Ram)   Importe");

            // Detalles
            int x = 1;
            // IMPORTANTE: Asegúrate de que vt.getVentaDetalles() traiga datos (Fetch EAGER en modelo)
            if (vt.getVentaDetalles() != null) {
                for (VentaDetalle vd : vt.getVentaDetalles()) {
                    String nombreCompleto = vd.getProducto().getNombre();

                    // Info extra de Laptop
                    if(vd.getProducto().getProcesador() != null) {
                        nombreCompleto += " (" + vd.getProducto().getProcesador() + "/" + vd.getProducto().getRam() + ")";
                    }

                    String punit = x + " " + nombreCompleto + " S/ " + vd.getSubtotal();
                    escpos.writeLF(normal, punit);
                    x++;
                }
            }

            escpos.writeLF(normal, "--------------------------------");
            escpos.writeLF(normal, "TOTAL: S/" + vt.getPrecioTotal());
            escpos.writeLF(normal, "--------------------------------");

            // QR
            String qrData = "Boleta N°" + vt.getIdVenta() + " | Total: S/ " + vt.getPrecioTotal();
            QRCode qrCode = new QRCode().setJustification(EscPosConst.Justification.Center).setModel(QRCode.QRModel._1_Default);
            escpos.write(qrCode, qrData);

            escpos.feed(2);
            escpos.writeLF(center, "Gracias por su compra!");
            escpos.feed(5);
            escpos.cut(EscPos.CutMode.FULL);
            escpos.close();

        } catch (IOException e) {
            System.err.println("Error al imprimir ticket: " + e.getMessage());
        }
    }
}