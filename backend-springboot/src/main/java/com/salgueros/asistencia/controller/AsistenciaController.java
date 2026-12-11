package com.salgueros.asistencia.controller;

import com.salgueros.asistencia.dto.CrearEmpleadoRequestDTO;
import com.salgueros.asistencia.dto.EnrolamientoRequestDTO;
import com.salgueros.asistencia.dto.MarcacionRequestDTO;
import com.salgueros.asistencia.dto.MarcacionResponseDTO;
import com.salgueros.asistencia.dto.ProgramacionRequestDTO;
import com.salgueros.asistencia.model.Empleado;
import com.salgueros.asistencia.service.AsistenciaService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/asistencia")
public class AsistenciaController {

    private static final String CODIGO_POS_FIJO = "SALGUEROS-P-2026";

    private final AsistenciaService asistenciaService;

    public AsistenciaController(AsistenciaService asistenciaService) {
        this.asistenciaService = asistenciaService;
    }

    @Value("${salgueros.terminal.llave:SALGUEROS-P-2026}")
    private String llaveTerminalAutorizada;

    private boolean esCodigoPosValido(String valor) {
        if (valor == null || valor.isBlank()) {
            return false;
        }
        String limpio = valor.trim();
        if (CODIGO_POS_FIJO.equalsIgnoreCase(limpio)) {
            return true;
        }
        return llaveTerminalAutorizada != null
                && !llaveTerminalAutorizada.isBlank()
                && llaveTerminalAutorizada.trim().equalsIgnoreCase(limpio);
    }

    @GetMapping("/empleados")
    public ResponseEntity<?> listarEmpleados(
            @RequestHeader(value = "X-Admin-PIN", required = false) String pinHeader,
            @RequestHeader(value = "X-Terminal-Key", required = false) String terminalKey) {
        if (!esCodigoPosValido(terminalKey)) {
            try {
                asistenciaService.validarPinAdmin(pinHeader);
            } catch (SecurityException e) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("exito", false, "mensaje", e.getMessage()));
            }
        }
        return ResponseEntity.ok(asistenciaService.listarEmpleadosActivos());
    }

    @PostMapping("/empleados/crear")
    public ResponseEntity<?> crearEmpleado(@RequestBody CrearEmpleadoRequestDTO request) {
        try {
            Map<String, Object> res = asistenciaService.crearNuevoEmpleado(request);
            return ResponseEntity.ok(res);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("exito", false, "mensaje", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("exito", false, "mensaje", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("exito", false, "mensaje", e.getMessage()));
        }
    }

    @PostMapping("/empleados/eliminar")
    public ResponseEntity<?> eliminarEmpleado(@RequestBody Map<String, Object> body) {
        try {
            Integer idEmpleado = body.get("idEmpleado") instanceof Number 
                    ? ((Number) body.get("idEmpleado")).intValue() 
                    : Integer.parseInt(body.get("idEmpleado").toString());
            String adminPin = (String) body.get("adminPin");
            Map<String, Object> res = asistenciaService.eliminarEmpleado(idEmpleado, adminPin);
            return ResponseEntity.ok(res);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("exito", false, "mensaje", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("exito", false, "mensaje", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("exito", false, "mensaje", e.getMessage()));
        }
    }

    @PostMapping("/admin/validar-pin")
    public ResponseEntity<?> validarPin(@RequestBody Map<String, String> body) {
        String pin = body.get("pin");
        try {
            asistenciaService.validarPinAdmin(pin);
            return ResponseEntity.ok(Map.of("valido", true, "mensaje", "Autenticación administrativa exitosa"));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("valido", false, "mensaje", e.getMessage()));
        }
    }

    @PostMapping("/programacion/guardar")
    public ResponseEntity<?> programarTurnos(@RequestBody ProgramacionRequestDTO request) {
        try {
            Map<String, Object> res = asistenciaService.programarTurnos(request);
            return ResponseEntity.ok(res);
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("exito", false, "mensaje", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("exito", false, "mensaje", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("exito", false, "mensaje", e.getMessage()));
        }
    }

    @PostMapping("/programacion/toggle-bloqueo")
    public ResponseEntity<?> alternarBloqueo(@RequestBody Map<String, Object> body) {
        try {
            LocalDate inicio = body.get("fechaInicio") != null ? LocalDate.parse(body.get("fechaInicio").toString()) : LocalDate.now();
            LocalDate fin = body.get("fechaFin") != null ? LocalDate.parse(body.get("fechaFin").toString()) : inicio;
            boolean bloquear = Boolean.parseBoolean(String.valueOf(body.get("bloqueado")));
            String adminPin = body.get("adminPin") != null ? body.get("adminPin").toString() : null;
            return ResponseEntity.ok(asistenciaService.alternarBloqueoTurnos(inicio, fin, bloquear, adminPin));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("exito", false, "mensaje", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("exito", false, "mensaje", e.getMessage()));
        }
    }

    @PostMapping("/programacion/guardar-matriz")
    public ResponseEntity<?> guardarMatriz(@RequestBody Map<String, Object> body) {
        try {
            return ResponseEntity.ok(asistenciaService.guardarMatrizSemanal(body));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("exito", false, "mensaje", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("exito", false, "mensaje", e.getMessage()));
        }
    }

    
    @GetMapping("/programacion/listar")
    public ResponseEntity<?> listarProgramacion(
            @RequestHeader(value = "X-Admin-PIN", required = false) String pinHeader,
            @RequestHeader(value = "X-Terminal-Key", required = false) String terminalKey,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        if (!esCodigoPosValido(terminalKey)) {
            try {
                asistenciaService.validarPinAdmin(pinHeader);
            } catch (SecurityException e) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(Map.of("exito", false, "mensaje", e.getMessage()));
            }
        }
        return ResponseEntity.ok(asistenciaService.listarProgramacionRango(inicio, fin));
    }

    @GetMapping("/registros/listar")
    public ResponseEntity<?> listarRegistros(
            @RequestHeader(value = "X-Admin-PIN", required = false) String pinHeader,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        try {
            asistenciaService.validarPinAdmin(pinHeader);
            return ResponseEntity.ok(asistenciaService.listarRegistrosAsistencia(inicio, fin));
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("exito", false, "mensaje", e.getMessage()));
        }
    }

    @PostMapping("/enrolar")
    public ResponseEntity<?> enrolarRostro(
            @RequestHeader(value = "X-Admin-PIN", required = false) String pinHeader,
            @RequestBody EnrolamientoRequestDTO request) {
        try {
            if ((request.getAdminPin() == null || request.getAdminPin().isBlank()) && pinHeader != null) {
                request.setAdminPin(pinHeader);
            }
            Map<String, Object> res = asistenciaService.enrolarRostro(request);
            return ResponseEntity.ok(res);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("exito", false, "mensaje", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("exito", false, "mensaje", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("exito", false, "mensaje", e.getMessage()));
        }
    }

    @PostMapping("/terminal/activar")
    public ResponseEntity<?> activarTerminal(@RequestBody Map<String, String> body) {
        String codigo = body != null ? body.get("codigo") : null;
        if (codigo == null || codigo.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("exito", false, "mensaje", "Código de activación requerido."));
        }
        if (!esCodigoPosValido(codigo)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("exito", false, "mensaje", "Código inválido: ingresa el código oficial del Punto de Venta."));
        }
        return ResponseEntity.ok(Map.of(
                "exito", true,
                "token", CODIGO_POS_FIJO,
                "nombrePunto", "Punto de Venta Autorizado"
        ));
    }

    @PostMapping("/marcar")
    public ResponseEntity<MarcacionResponseDTO> registrarMarcacion(
            @RequestBody MarcacionRequestDTO request, 
            HttpServletRequest httpRequest) {
        
        // Validar únicamente el código de Punto de Venta autorizado (X-Terminal-Key), sin validación de IP ni DuckDNS
        String terminalKey = httpRequest.getHeader("X-Terminal-Key");
        if (!esCodigoPosValido(terminalKey)) {
            MarcacionResponseDTO respuestaRechazada = MarcacionResponseDTO.builder()
                    .exito(false)
                    .mensaje("Marcación denegada: Este equipo no está autorizado. Actívalo con el código del Punto de Venta.")
                    .build();
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(respuestaRechazada);
        }

        MarcacionResponseDTO response = asistenciaService.procesarMarcacion(request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/contingencia/aplicar")
    public ResponseEntity<?> aplicarContingencia(@RequestBody com.salgueros.asistencia.dto.ContingenciaRequestDTO request) {
        try {
            Map<String, Object> resp = asistenciaService.aplicarContingencia(request);
            return ResponseEntity.ok(resp);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("exito", false, "mensaje", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("exito", false, "mensaje", e.getMessage()));
        }
    }
}