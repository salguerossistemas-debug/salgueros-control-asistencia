package com.salgueros.asistencia.controller;

import com.salgueros.asistencia.dto.CrearEmpleadoRequestDTO;
import com.salgueros.asistencia.dto.EnrolamientoRequestDTO;
import com.salgueros.asistencia.dto.MarcacionRequestDTO;
import com.salgueros.asistencia.dto.MarcacionResponseDTO;
import com.salgueros.asistencia.dto.ProgramacionRequestDTO;
import com.salgueros.asistencia.model.Empleado;
import com.salgueros.asistencia.model.TerminalAutorizada;
import com.salgueros.asistencia.repository.TerminalAutorizadaRepository;
import com.salgueros.asistencia.service.AsistenciaService;
import jakarta.annotation.PostConstruct;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.InetAddress;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/asistencia")
public class AsistenciaController {

    private final AsistenciaService asistenciaService;
    private final TerminalAutorizadaRepository terminalAutorizadaRepository;

    public AsistenciaController(AsistenciaService asistenciaService,
                                TerminalAutorizadaRepository terminalAutorizadaRepository) {
        this.asistenciaService = asistenciaService;
        this.terminalAutorizadaRepository = terminalAutorizadaRepository;
    }

    @PostConstruct
    public void inicializarCodigosPuntos() {
        try {
            for (int i = 1; i <= 15; i++) {
                String codigo = "SALGUEROS-P" + i + "-2026";
                if (terminalAutorizadaRepository.findByCodigoActivacion(codigo).isEmpty()) {
                    terminalAutorizadaRepository.save(new TerminalAutorizada(codigo, "Punto " + i));
                }
            }
        } catch (Exception ignored) {
        }
    }

    // Carga la lista de IPs autorizadas desde application.properties
    // Valor por defecto en caso de no definir la propiedad: localhost (127.0.0.1 y 0:0:0:0:0:0:0:1)
    @Value("${salgueros.sedes.ips-autorizadas:127.0.0.1,0:0:0:0:0:0:0:1}")
    private List<String> ipsAutorizadas;

    @Value("${salgueros.terminal.llave:SALGUEROS_POS_2026}")
    private String llaveTerminalAutorizada;

    @GetMapping("/empleados")
    public ResponseEntity<List<Empleado>> listarEmpleados() {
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
    public ResponseEntity<?> eliminarEmpleado(
            @RequestBody Map<String, Object> body,
            HttpServletRequest httpRequest) {
        String ipCliente = obtenerIpCliente(httpRequest);
        if (!esIpAutorizada(ipCliente)) {
            return ResponseEntity.status(org.springframework.http.HttpStatus.FORBIDDEN).body(Map.of(
                "exito", false, 
                "mensaje", "Acceso denegado: Su dispositivo (IP: " + ipCliente + ") no está en la red de un punto autorizado."
            ));
        }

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
    public ResponseEntity<List<Map<String, Object>>> listarProgramacion(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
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
        Optional<TerminalAutorizada> opt = terminalAutorizadaRepository.findByCodigoActivacion(codigo.trim());
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("exito", false, "mensaje", "Enlace inválido: el código no existe."));
        }
        TerminalAutorizada terminal = opt.get();
        if (terminal.isUsado()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("exito", false, "mensaje", "Enlace bloqueado: este código de un solo uso ya fue utilizado en otro equipo."));
        }
        String token = UUID.randomUUID().toString();
        terminal.setTokenSesion(token);
        terminal.setUsado(true);
        terminal.setFechaActivacion(LocalDateTime.now());
        terminalAutorizadaRepository.save(terminal);
        return ResponseEntity.ok(Map.of(
                "exito", true,
                "token", token,
                "nombrePunto", terminal.getNombrePunto() != null ? terminal.getNombrePunto() : "Punto Autorizado"
        ));
    }

    @PostMapping("/marcar")
    public ResponseEntity<MarcacionResponseDTO> registrarMarcacion(
            @RequestBody MarcacionRequestDTO request, 
            HttpServletRequest httpRequest) {
        
        // 1. Extraer la IP del dispositivo que realiza la marcación
        String ipCliente = obtenerIpCliente(httpRequest);

        // 2. Validar que la IP esté dentro del listado de sedes autorizadas (o comodín '*' para pruebas)
        if (!esIpAutorizada(ipCliente)) {
            MarcacionResponseDTO respuestaRechazada = MarcacionResponseDTO.builder()
                    .exito(false)
                    .mensaje("Marcación denegada: Su dispositivo (IP: " + ipCliente + ") no está en la red de un punto autorizado.")
                    .build();
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(respuestaRechazada);
        }

        // 2.1 Validar Llave de Terminal Autorizada (X-Terminal-Key) contra token único de un solo uso o llave maestra
        String terminalKey = httpRequest.getHeader("X-Terminal-Key");
        boolean tokenUnicoValido = terminalKey != null && !terminalKey.isBlank()
                && terminalAutorizadaRepository.findByTokenSesionAndUsadoTrue(terminalKey).isPresent();
        boolean llaveMaestraValida = llaveTerminalAutorizada != null && !llaveTerminalAutorizada.isBlank()
                && llaveTerminalAutorizada.equals(terminalKey);

        if (!tokenUnicoValido && !llaveMaestraValida) {
            MarcacionResponseDTO respuestaRechazada = MarcacionResponseDTO.builder()
                    .exito(false)
                    .mensaje("Marcación denegada: Este equipo no tiene una llave de Punto de Venta autorizado.")
                    .build();
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(respuestaRechazada);
        }

        // 3. Procesar la marcación si la IP es válida
        MarcacionResponseDTO response = asistenciaService.procesarMarcacion(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Valida si una IP cliente está autorizada, soportando IPs fijas, comodín '*' y resolución de DNS dinámico (DuckDNS).
     */
    private boolean esIpAutorizada(String ipCliente) {
        if (ipsAutorizadas == null || ipsAutorizadas.isEmpty()) {
            return true;
        }
        if (ipsAutorizadas.contains("*") || ipsAutorizadas.contains(ipCliente)) {
            return true;
        }
        for (String entry : ipsAutorizadas) {
            String trimmed = entry != null ? entry.trim() : "";
            if (trimmed.isEmpty()) continue;
            if (trimmed.equalsIgnoreCase(ipCliente)) {
                return true;
            }
            // Si la entrada es un hostname/dominio dinámico (ej: salgueros-punto1.duckdns.org)
            if (trimmed.contains(".") && !trimmed.matches("^[0-9.]+$")) {
                try {
                    InetAddress[] resolvedAddrs = InetAddress.getAllByName(trimmed);
                    for (InetAddress addr : resolvedAddrs) {
                        if (addr.getHostAddress().equalsIgnoreCase(ipCliente)) {
                            return true;
                        }
                    }
                } catch (Exception ignored) {
                    // Si el DNS no resuelve en este momento, continuar evaluando siguientes entradas
                }
            }
        }
        return false;
    }

    /**
     * Extrae la IP real del cliente mitigando falsificación (spoofing) de X-Forwarded-For:
     * prioriza cabeceras inyectadas por CDN/proxy confiable y toma el último salto agregado por el balanceador.
     */
    private String obtenerIpCliente(HttpServletRequest request) {
        String cfIp = request.getHeader("CF-Connecting-IP");
        if (cfIp != null && !cfIp.isBlank() && !"unknown".equalsIgnoreCase(cfIp)) {
            return cfIp.trim();
        }
        String trueClientIp = request.getHeader("True-Client-IP");
        if (trueClientIp != null && !trueClientIp.isBlank() && !"unknown".equalsIgnoreCase(trueClientIp)) {
            return trueClientIp.trim();
        }
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank() && !"unknown".equalsIgnoreCase(xff)) {
            String[] parts = xff.split(",");
            for (int i = parts.length - 1; i >= 0; i--) {
                String candidate = parts[i].trim();
                if (!candidate.isEmpty() && !"unknown".equalsIgnoreCase(candidate)) {
                    return candidate;
                }
            }
        }
        return request.getRemoteAddr();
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