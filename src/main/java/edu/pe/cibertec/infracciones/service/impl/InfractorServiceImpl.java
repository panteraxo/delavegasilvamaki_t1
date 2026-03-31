package edu.pe.cibertec.infracciones.service.impl;

import edu.pe.cibertec.infracciones.dto.InfractorRequestDTO;
import edu.pe.cibertec.infracciones.dto.InfractorResponseDTO;
import edu.pe.cibertec.infracciones.model.EstadoMulta;
import edu.pe.cibertec.infracciones.exception.InfractorNotFoundException;
import edu.pe.cibertec.infracciones.exception.VehiculoNotFoundException;
import edu.pe.cibertec.infracciones.model.Infractor;
import edu.pe.cibertec.infracciones.model.Multa;
import edu.pe.cibertec.infracciones.model.Vehiculo;
import edu.pe.cibertec.infracciones.repository.InfractorRepository;
import edu.pe.cibertec.infracciones.repository.MultaRepository;
import edu.pe.cibertec.infracciones.repository.VehiculoRepository;
import edu.pe.cibertec.infracciones.service.IInfractorService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InfractorServiceImpl implements IInfractorService {

    private final InfractorRepository infractorRepository;
    private final VehiculoRepository vehiculoRepository;
    private final MultaRepository multaRepository;

    @Override
    public InfractorResponseDTO registrarInfractor(InfractorRequestDTO dto) {
        Infractor infractor = new Infractor();
        infractor.setDni(dto.getDni());
        infractor.setNombre(dto.getNombre());
        infractor.setApellido(dto.getApellido());
        infractor.setEmail(dto.getEmail());
        infractor.setBloqueado(false);
        return mapToResponse(infractorRepository.save(infractor));
    }

    @Override
    public InfractorResponseDTO obtenerInfractorPorId(Long id) {
        Infractor infractor = infractorRepository.findById(id)
                .orElseThrow(() -> new InfractorNotFoundException(id));
        return mapToResponse(infractor);
    }

    @Override
    public List<InfractorResponseDTO> obtenerTodos() {
        return infractorRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public void asignarVehiculo(Long infractorId, Long vehiculoId) {
        Infractor infractor = infractorRepository.findById(infractorId)
                .orElseThrow(() -> new InfractorNotFoundException(infractorId));
        Vehiculo vehiculo = vehiculoRepository.findById(vehiculoId)
                .orElseThrow(() -> new VehiculoNotFoundException(vehiculoId));
        infractor.getVehiculos().add(vehiculo);
        infractorRepository.save(infractor);
    }

    @Override
    public void desasignarVehiculo(Long infractorId, Long vehiculoId) {
        Infractor infractor = infractorRepository.findById(infractorId)
                .orElseThrow(() -> new InfractorNotFoundException(infractorId));
        vehiculoRepository.findById(vehiculoId)
                .orElseThrow(() -> new VehiculoNotFoundException(vehiculoId));

        if (!infractorRepository.existsByIdAndVehiculos_Id(infractorId, vehiculoId)) {
            throw new IllegalStateException("El vehiculo no esta asignado al infractor");
        }

        if (multaRepository.existsByInfractor_IdAndVehiculo_IdAndEstado(infractorId, vehiculoId, EstadoMulta.PENDIENTE)) {
            throw new IllegalStateException("No se puede desasignar: el vehiculo tiene multas pendientes");
        }

        infractor.getVehiculos().removeIf(vehiculo -> vehiculoId.equals(vehiculo.getId()));
        infractorRepository.save(infractor);
    }

    @Override
    public BigDecimal calcularDeuda(Long infractorId) {
        if (!infractorRepository.existsById(infractorId)) {
            throw new InfractorNotFoundException(infractorId);
        }

        List<Multa> multas = multaRepository.findByInfractor_IdAndEstadoIn(
                infractorId,
                Arrays.asList(EstadoMulta.PENDIENTE, EstadoMulta.VENCIDA)
        );

        BigDecimal deudaTotal = BigDecimal.ZERO;
        BigDecimal factorVencida = BigDecimal.valueOf(1.15);

        for (Multa multa : multas) {
            BigDecimal monto = BigDecimal.valueOf(multa.getMonto());
            if (multa.getEstado() == EstadoMulta.VENCIDA) {
                monto = monto.multiply(factorVencida);
            }
            deudaTotal = deudaTotal.add(monto);
        }

        return deudaTotal.setScale(2, RoundingMode.HALF_UP);
    }


    private InfractorResponseDTO mapToResponse(Infractor infractor) {
        InfractorResponseDTO dto = new InfractorResponseDTO();
        dto.setId(infractor.getId());
        dto.setDni(infractor.getDni());
        dto.setNombre(infractor.getNombre());
        dto.setApellido(infractor.getApellido());
        dto.setEmail(infractor.getEmail());
        dto.setBloqueado(infractor.isBloqueado());
        return dto;
    }
}