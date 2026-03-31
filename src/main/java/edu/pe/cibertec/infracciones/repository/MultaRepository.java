package edu.pe.cibertec.infracciones.repository;

import edu.pe.cibertec.infracciones.model.EstadoMulta;
import edu.pe.cibertec.infracciones.model.Multa;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MultaRepository extends JpaRepository<Multa, Long> {
    List<Multa> findByInfractor_Id(Long infractorId);
    List<Multa> findByInfractor_IdAndEstadoIn(Long infractorId, List<EstadoMulta> estados);
    List<Multa> findByVehiculo_Id(Long vehiculoId);
    boolean existsByIdAndEstado(Long multaId, EstadoMulta estado);
    List<Multa> findByInfractor_IdAndEstado(Long infractorId, EstadoMulta estado);
    List<Multa> findByVehiculo_IdAndEstado(Long vehiculoId, EstadoMulta estado);
    boolean existsByInfractor_IdAndVehiculo_IdAndEstado(Long infractorId, Long vehiculoId, EstadoMulta estado);
    boolean existsByCodigo(String codigo);
}