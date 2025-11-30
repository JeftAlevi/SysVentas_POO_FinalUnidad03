package pe.edu.upeu.sysventas.utils;

import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.ServiceUI;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;

public class PrinterManager {
    private static PrinterManager instance;
    private PrintService printService;

    private PrinterManager() {
        // Al crear la instancia, pedimos que elija la impresora
        seleccionarImpresoraManual();
    }

    public static synchronized PrinterManager getInstance() {
        if (instance == null) {
            instance = new PrinterManager();
        }
        return instance;
    }

    public static PrintService getPrintService() {
        // Si por alguna razón se perdió la impresora, pedimos elegir de nuevo
        if (getInstance().printService == null) {
            getInstance().seleccionarImpresoraManual();
        }
        return getInstance().printService;
    }

    private void seleccionarImpresoraManual() {
        // Buscamos todas las impresoras instaladas
        PrintService[] services = PrintServiceLookup.lookupPrintServices(null, null);
        PrintService defaultService = PrintServiceLookup.lookupDefaultPrintService();
        PrintRequestAttributeSet pras = new HashPrintRequestAttributeSet();

        if (services.length > 0) {
            System.out.println("Abriendo ventana de selección de impresora...");

            // ESTA LÍNEA ABRE LA VENTANA EMERGENTE
            this.printService = ServiceUI.printDialog(null, 200, 200, services, defaultService, null, pras);

            if (this.printService != null) {
                System.out.println("✅ Usuario eligió: " + this.printService.getName());
            } else {
                System.out.println("❌ Usuario canceló la impresión.");
            }
        } else {
            System.out.println("⚠️ No se detectaron impresoras en el sistema.");
        }
    }
}