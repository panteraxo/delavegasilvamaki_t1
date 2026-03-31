package edu.pe.cibertec.infracciones.service.impl;

import edu.pe.cibertec.infracciones.dto.MultaResponseDTO;
import edu.pe.cibertec.infracciones.exception.InfractorBloqueadoException;
import edu.pe.cibertec.infracciones.model.EstadoMulta;
import edu.pe.cibertec.infracciones.model.Infractor;
import edu.pe.cibertec.infracciones.model.Multa;
import edu.pe.cibertec.infracciones.model.Vehiculo;
import edu.pe.cibertec.infracciones.repository.InfractorRepository;
import edu.pe.cibertec.infracciones.repository.MultaRepository;
import edu.pe.cibertec.infracciones.repository.TipoInfraccionRepository;
import edu.pe.cibertec.infracciones.repository.VehiculoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("MultaServiceImpl - Unit test")
class MultaServiceImplTest {

    @Mock
    private MultaRepository multaRepository;

    @Mock
    private InfractorRepository infractorRepository;

    @Mock
    private VehiculoRepository vehiculoRepository;

    @Mock
    private TipoInfraccionRepository tipoInfraccionRepository;

    @InjectMocks
    private MultaServiceImpl multaService;

    private Long multaId;
    private Infractor infractorA;
    private Infractor infractorB;
    private Vehiculo vehiculo;
    private Multa multaPendiente;

    @BeforeEach
    void setUp() {
        multaId = 1L;

        vehiculo = new Vehiculo();
        vehiculo.setId(1L);
        vehiculo.setPlaca("ABC-123");

        infractorA = new Infractor();
        infractorA.setId(10L);
        infractorA.setNombre("Infractor");
        infractorA.setApellido("A");
        infractorA.setBloqueado(false);

        infractorB = new Infractor();
        infractorB.setId(20L);
        infractorB.setNombre("Infractor");
        infractorB.setApellido("B");
        infractorB.setBloqueado(false);

        multaPendiente = new Multa();
        multaPendiente.setId(multaId);
        multaPendiente.setCodigo("MUL-0001");
        multaPendiente.setMonto(200.0);
        multaPendiente.setEstado(EstadoMulta.PENDIENTE);
        multaPendiente.setInfractor(infractorA);
        multaPendiente.setVehiculo(vehiculo);
        multaPendiente.setTiposInfraccion(List.of());
    }

    @Test
    @DisplayName("Debe transferir multa pendiente al nuevo infractor con mismo vehiculo")
    void transferOffendAssignOffendToNewOffenderAndSave() {
        when(multaRepository.findById(multaId)).thenReturn(Optional.of(multaPendiente));
        when(multaRepository.existsByIdAndEstado(multaId, EstadoMulta.PENDIENTE)).thenReturn(true);
        when(infractorRepository.findById(infractorB.getId())).thenReturn(Optional.of(infractorB));
        when(infractorRepository.existsByIdAndBloqueadoFalseAndVehiculos_Id(infractorB.getId(), vehiculo.getId()))
                .thenReturn(true);
        when(multaRepository.save(any(Multa.class))).thenReturn(multaPendiente);

        MultaResponseDTO response = multaService.transferirMulta(multaId, infractorB.getId());

        ArgumentCaptor<Multa> multaCaptor = ArgumentCaptor.forClass(Multa.class);

        assertNotNull(response);
        assertEquals("Infractor B", response.getInfractorNombre());
        verify(multaRepository, times(1)).save(multaCaptor.capture());
        assertEquals(infractorB.getId(), multaCaptor.getValue().getInfractor().getId());
    }

    @Test
    @DisplayName("Debe lanzar InfractorBloqueadoException y no guardar cuando el nuevo infractor esta bloqueado")
    void transferPenaltyShouldLaunchExceptionAndNotSaveWhenNewOffenderBlocked() {
        infractorB.setBloqueado(true);

        when(multaRepository.findById(multaId)).thenReturn(Optional.of(multaPendiente));
        when(multaRepository.existsByIdAndEstado(multaId, EstadoMulta.PENDIENTE)).thenReturn(true);
        when(infractorRepository.findById(infractorB.getId())).thenReturn(Optional.of(infractorB));

        assertThrows(InfractorBloqueadoException.class,
                () -> multaService.transferirMulta(multaId, infractorB.getId()));

        verify(multaRepository, never()).save(any(Multa.class));
    }
}


