package com.salgueros.asistencia.service;

import com.salgueros.asistencia.dto.ContingenciaRequestDTO;
import com.salgueros.asistencia.dto.EnrolamientoRequestDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PinAdminValidationTest {

    private AsistenciaService asistenciaService;

    @BeforeEach
    void setUp() {
        asistenciaService = new AsistenciaService(null, null, null, null, null);
        ReflectionTestUtils.setField(asistenciaService, "adminPin", "claveProduccion2026");
        ReflectionTestUtils.setField(asistenciaService, "pinContingenciaMaestro", "contingenciaSegura99");
    }

    @Test
    @DisplayName("Acepta exactamente el PIN configurado")
    void aceptaPinConfigurado() {
        assertDoesNotThrow(() -> asistenciaService.validarPinAdmin("claveProduccion2026"));
        assertDoesNotThrow(() -> asistenciaService.validarPinAdmin("  claveProduccion2026  "));
    }

    @Test
    @DisplayName("Rechaza PINs por defecto cuando hay uno personalizado configurado")
    void rechazaBackdoorCuandoHayPinPersonalizado() {
        assertThrows(SecurityException.class, () -> asistenciaService.validarPinAdmin("salgueros2026"));
        assertThrows(SecurityException.class, () -> asistenciaService.validarPinAdmin("salgueros2026."));
    }

    @Test
    @DisplayName("Rechaza PINs vacíos o reservados")
    void rechazaPinsVaciosOReservados() {
        assertThrows(SecurityException.class, () -> asistenciaService.validarPinAdmin(null));
        assertThrows(SecurityException.class, () -> asistenciaService.validarPinAdmin("   "));

        ReflectionTestUtils.setField(asistenciaService, "adminPin", "2586");
        assertThrows(SecurityException.class, () -> asistenciaService.validarPinAdmin("2586"));

        ReflectionTestUtils.setField(asistenciaService, "adminPin", "2026");
        assertThrows(SecurityException.class, () -> asistenciaService.validarPinAdmin("2026"));
    }

    @Test
    @DisplayName("Bloquea guardarMatrizSemanal, alternarBloqueoTurnos y enrolarRostro sin PIN válido")
    void bloqueaOperacionesSensiblesSinPin() {
        Map<String, Object> bodySinPin = new HashMap<>();
        bodySinPin.put("turnos", List.of());
        assertThrows(SecurityException.class, () -> asistenciaService.guardarMatrizSemanal(bodySinPin));

        assertThrows(SecurityException.class,
                () -> asistenciaService.alternarBloqueoTurnos(LocalDate.now(), LocalDate.now(), false, null));

        EnrolamientoRequestDTO enrolSinPin = EnrolamientoRequestDTO.builder()
                .cedula("123456")
                .vectorEmbedding(Collections.nCopies(128, 0.1))
                .build();
        assertThrows(SecurityException.class, () -> asistenciaService.enrolarRostro(enrolSinPin));
    }

    @Test
    @DisplayName("Rechaza puertas traseras fijas (2586 / salgueros2026) en contingencia cuando hay claves personalizadas")
    void rechazaBackdoorEnContingencia() {
        ContingenciaRequestDTO reqViejo = new ContingenciaRequestDTO();
        reqViejo.setPinContingencia("2586");
        reqViejo.setIdEmpleado(1L);
        assertThrows(SecurityException.class, () -> asistenciaService.aplicarContingencia(reqViejo));

        ContingenciaRequestDTO reqAdminViejo = new ContingenciaRequestDTO();
        reqAdminViejo.setPinContingencia("salgueros2026");
        reqAdminViejo.setIdEmpleado(1L);
        assertThrows(SecurityException.class, () -> asistenciaService.aplicarContingencia(reqAdminViejo));
    }
}
