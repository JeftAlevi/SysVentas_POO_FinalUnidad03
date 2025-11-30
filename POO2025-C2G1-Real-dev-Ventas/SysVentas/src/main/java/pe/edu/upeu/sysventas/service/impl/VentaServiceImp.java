package pe.edu.upeu.sysventas.service.impl;

import lombok.RequiredArgsConstructor;
import net.sf.jasperreports.engine.*;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.sysventas.model.Producto;
import pe.edu.upeu.sysventas.model.Venta;
import pe.edu.upeu.sysventas.model.VentaDetalle;
import pe.edu.upeu.sysventas.repository.ICrudGenericRepository;
import pe.edu.upeu.sysventas.repository.ProductoRepository;
import pe.edu.upeu.sysventas.repository.VentaRepository;
import pe.edu.upeu.sysventas.service.IVentaService;

import javax.sql.DataSource;
import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;

@RequiredArgsConstructor // Crea el constructor para las variables 'final'
@Service
@Transactional
public class VentaServiceImp extends CrudGenericServiceImp<Venta, Long> implements IVentaService {

    // Usamos 'final' para que Lombok haga la inyección automáticamente (Más limpio)
    private final DataSource dataSource;
    private final VentaRepository ventaRepository;
    private final ProductoRepository productoRepository;

    @Override
    protected ICrudGenericRepository<Venta, Long> getRepo() {
        return ventaRepository;
    }

    @Override
    public Venta save(Venta venta) {
        // 1. Guardar la Cabecera de la Venta
        Venta ventaGuardada = super.save(venta);

        // 2. Descontar Stock (Solo si hay productos en la lista)
        if (venta.getVentaDetalles() != null && !venta.getVentaDetalles().isEmpty()) {
            for (VentaDetalle detalle : venta.getVentaDetalles()) {
                Producto prod = detalle.getProducto();

                // Calcular
                double stockActual = prod.getStock();
                double cantidadVendida = detalle.getCantidad();
                double nuevoStock = stockActual - cantidadVendida;

                // Validar
                if (nuevoStock < 0) {
                    throw new RuntimeException("Stock insuficiente para: " + prod.getNombre());
                }

                // Actualizar
                prod.setStock(nuevoStock);
                productoRepository.save(prod);
            }
        }

        return ventaGuardada;
    }

    // --- REPORTES (JASPER) ---

    @Override
    public File getFile(String filex) {
        File newFolder = new File("jasper");
        String ruta = newFolder.getAbsolutePath();
        Path CAMINO = Paths.get(ruta + "/" + filex);
        return CAMINO.toFile();
    }

    @Override
    public JasperPrint runReport(Long idv) throws JRException, SQLException {
        if (!ventaRepository.existsById(idv)) {
            throw new IllegalArgumentException("La venta con id " + idv + " no existe");
        }
        HashMap<String, Object> param = new HashMap<>();
        String imgen = getFile("logoupeu.png").getAbsolutePath();
        String urljasper = getFile("detallev.jasper").getAbsolutePath();

        param.put("idventa", idv);
        param.put("imagenurl", imgen);
        param.put("urljasper", urljasper);

        JasperDesign jdesign = JRXmlLoader.load(getFile("comprobante.jrxml"));
        JasperReport jreport = JasperCompileManager.compileReport(jdesign);

        try (Connection conn = dataSource.getConnection()) {
            return JasperFillManager.fillReport(jreport, param, conn);
        }
    }

    @Override
    public JasperPrint runReportVenta(String fechaI, String fechaF) throws JRException, SQLException {
        HashMap<String, Object> param = new HashMap<>();
        String imgen = getFile("logoupeu.png").getAbsolutePath();

        param.put("fechaI", fechaI);
        param.put("imagenurl", imgen);
        param.put("fechaF", fechaF);

        JasperDesign jdesign = JRXmlLoader.load(getFile("reporte_ventas.jrxml"));
        JasperReport jreport = JasperCompileManager.compileReport(jdesign);

        try (Connection conn = dataSource.getConnection()) {
            return JasperFillManager.fillReport(jreport, param, conn);
        }
    }
}