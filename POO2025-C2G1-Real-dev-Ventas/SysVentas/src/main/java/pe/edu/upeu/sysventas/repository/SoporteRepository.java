package pe.edu.upeu.sysventas.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pe.edu.upeu.sysventas.model.Soporte;

import java.util.List;

@Repository
public interface SoporteRepository extends JpaRepository<Soporte, Long> {
    // Aquí puedes agregar búsquedas personalizadas si las necesitas
    // Ejemplo: Buscar todos los equipos de un cliente por su DNI
    List<Soporte> findByDniruc(String dniruc);
}