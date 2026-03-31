package edu.pe.cibertec.infracciones.service.impl;

import edu.pe.cibertec.infracciones.exception.InfractorNotFoundException;
import edu.pe.cibertec.infracciones.model.EstadoMulta;
import edu.pe.cibertec.infracciones.model.Infractor;
import edu.pe.cibertec.infracciones.model.Multa;
import edu.pe.cibertec.infracciones.model.Vehiculo;
import edu.pe.cibertec.infracciones.repository.InfractorRepository;
import edu.pe.cibertec.infracciones.repository.MultaRepository;
import edu.pe.cibertec.infracciones.repository.VehiculoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("InfractorServiceImpl - Unit test")
class InfractorServiceImplTest {

    @Mock
    private InfractorRepository infractorRepository;

    @Mock
    private VehiculoRepository vehiculoRepository;

    @Mock
    private MultaRepository multaRepository;

    @InjectMocks
    private InfractorServiceImpl infractorService;

    private Long infractorId;
    private Long vehiculoId;
    private Multa multaPendiente;
    private Multa multaVencida;
    private Infractor infractor;
    private Vehiculo vehiculo;

    @BeforeEach
    void setUp() {
        infractorId = 1L;
        vehiculoId = 1L;

        vehiculo = new Vehiculo();
        vehiculo.setId(vehiculoId);
        vehiculo.setPlaca("ABC-123");

        infractor = new Infractor();
        infractor.setId(infractorId);
        infractor.setVehiculos(new ArrayList<>(List.of(vehiculo)));

        multaPendiente = new Multa();
        multaPendiente.setMonto(200.00);
        multaPendiente.setEstado(EstadoMulta.PENDIENTE);

        multaVencida = new Multa();
        multaVencida.setMonto(300.00);
        multaVencida.setEstado(EstadoMulta.VENCIDA);
    }

    @Test
    @DisplayName("Debe desasignar vehiculo cuando no existen multas pendientes")
    void assignVehicleShouldRemoveVehicleAndSaveOffender() {
        when(infractorRepository.findById(infractorId)).thenReturn(Optional.of(infractor));
        when(vehiculoRepository.findById(vehiculoId)).thenReturn(Optional.of(vehiculo));
        when(infractorRepository.existsByIdAndVehiculos_Id(infractorId, vehiculoId)).thenReturn(true);
        when(multaRepository.existsByInfractor_IdAndVehiculo_IdAndEstado(infractorId, vehiculoId, EstadoMulta.PENDIENTE))
                .thenReturn(false);

        infractorService.desasignarVehiculo(infractorId, vehiculoId);

        assertEquals(0, infractor.getVehiculos().size());
        verify(infractorRepository, times(1)).save(infractor);
    }

    @Test
    @DisplayName("No debe desasignar vehiculo cuando existen multas pendientes")
    void assignVehicleShouldLaunchExceptionWhenPendingOffendExist() {
        when(infractorRepository.findById(infractorId)).thenReturn(Optional.of(infractor));
        when(vehiculoRepository.findById(vehiculoId)).thenReturn(Optional.of(vehiculo));
        when(infractorRepository.existsByIdAndVehiculos_Id(infractorId, vehiculoId)).thenReturn(true);
        when(multaRepository.existsByInfractor_IdAndVehiculo_IdAndEstado(infractorId, vehiculoId, EstadoMulta.PENDIENTE))
                .thenReturn(true);

        assertThrows(IllegalStateException.class, () -> infractorService.desasignarVehiculo(infractorId, vehiculoId));
    }

    @Test
    @DisplayName("Debe calcular 545.00 cuando hay 1 pendiente y 1 vencida")
    void calculateDebtShouldReturn545WhenPendingAndexpiredExists() {
        when(infractorRepository.existsById(infractorId)).thenReturn(true);
        when(multaRepository.findByInfractor_IdAndEstadoIn(eq(infractorId), anyList()))
                .thenReturn(List.of(multaPendiente, multaVencida));

        BigDecimal deuda = infractorService.calcularDeuda(infractorId);

        assertEquals(new BigDecimal("545.00"), deuda);
        verify(infractorRepository, times(1)).existsById(infractorId);
        verify(multaRepository, times(1)).findByInfractor_IdAndEstadoIn(eq(infractorId), eq(Arrays.asList(EstadoMulta.PENDIENTE, EstadoMulta.VENCIDA)));
    }

    @Test
    @DisplayName("Debe retornar 0.00 cuando no hay multas pendientes ni vencidas")
    void calculateDebtShouldRetornZeroWhenNotActiveOffendExists() {
        when(infractorRepository.existsById(infractorId)).thenReturn(true);
        when(multaRepository.findByInfractor_IdAndEstadoIn(eq(infractorId), anyList()))
                .thenReturn(List.of());

        BigDecimal deuda = infractorService.calcularDeuda(infractorId);

        assertEquals(new BigDecimal("0.00"), deuda);
    }

    @Test
    @DisplayName("Debe lanzar InfractorNotFoundException cuando el infractor no existe")
    void calculateDebtShouldlLaunchExceptionWhenOffenderNoExists() {
        Long infractorId = 99L;
        when(infractorRepository.existsById(infractorId)).thenReturn(false);

        assertThrows(InfractorNotFoundException.class, () -> infractorService.calcularDeuda(infractorId));
    }
}



