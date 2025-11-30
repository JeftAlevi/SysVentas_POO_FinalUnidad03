package pe.edu.upeu.sysventas.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.upeu.sysventas.exception.ModelNotFoundException;
import pe.edu.upeu.sysventas.model.Soporte;
import pe.edu.upeu.sysventas.repository.SoporteRepository;
import pe.edu.upeu.sysventas.service.ISoporteService;

import java.util.List;

@Service
@Transactional
public class SoporteService implements ISoporteService {

    @Autowired
    private SoporteRepository repo;

    @Override
    public Soporte save(Soporte soporte) {
        return repo.save(soporte);
    }

    @Override
    public List<Soporte> findAll() {
        return repo.findAll();
    }

    @Override
    public Soporte findById(Long id) {
        return repo.findById(id).orElseThrow(() -> new ModelNotFoundException("Servicio no encontrado: " + id));
    }

    @Override
    public Soporte update(Soporte soporte) {
        // Verificamos que exista antes de actualizar
        if(repo.existsById(soporte.getIdSoporte())){
            return repo.save(soporte);
        } else {
            throw new ModelNotFoundException("No se puede actualizar, ID no existe: " + soporte.getIdSoporte());
        }
    }

    @Override
    public void delete(Long id) {
        repo.deleteById(id);
    }

    @Override
    public List<Soporte> listarPorCliente(String dniruc) {
        return repo.findByDniruc(dniruc);
    }
}