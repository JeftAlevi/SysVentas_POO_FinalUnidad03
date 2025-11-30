package pe.edu.upeu.sysventas.service;

import pe.edu.upeu.sysventas.model.Soporte;
import java.util.List;

public interface ISoporteService {
    Soporte save(Soporte soporte);
    List<Soporte> findAll();
    Soporte findById(Long id);
    Soporte update(Soporte soporte);
    void delete(Long id);

    // Método extra para buscar historial de un cliente
    List<Soporte> listarPorCliente(String dniruc);
}