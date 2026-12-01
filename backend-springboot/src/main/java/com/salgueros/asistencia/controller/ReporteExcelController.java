package com.salgueros.asistencia.controller;

import com.salgueros.asistencia.service.AsistenciaService;
import com.salgueros.asistencia.service.ExcelReporteService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Map;

@RestController
@RequestMapping({"/api/reportes", "/api/reportes/asistencia", "/api/asistencia/reportes"})
public class ReporteExcelController {

    private final ExcelReporteService excelReporteService;
    private final AsistenciaService asistenciaService;

    public ReporteExcelController(ExcelReporteService excelReporteService, AsistenciaService asistenciaService) {
        this.excelReporteService = excelReporteService;
        this.asistenciaService = asistenciaService;
    }

    private void verificarAccesoAdmin(String pinHeader) {
        asistenciaService.validarPinAdmin(pinHeader);
    }

    @GetMapping({"/excel/malla-horarios", "/asistencia/excel/malla-horarios", "/excel/matriz-semanal", "/asistencia/excel/matriz-semanal", "/malla-horarios"})
    public ResponseEntity<?> descargarMallaHorarios(
            @RequestHeader(value = "X-Admin-PIN", required = false) String pinHeader,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicioSemana,
            @RequestParam(required = false) String area) {

        try {
            verificarAccesoAdmin(pinHeader);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("exito", false, "mensaje", e.getMessage()));
        }

        LocalDate fechaBase = fechaInicio != null ? fechaInicio : (fechaInicioSemana != null ? fechaInicioSemana : LocalDate.now());
        int dayVal = fechaBase.getDayOfWeek().getValue();
        LocalDate lunes = fechaBase.minusDays(dayVal - 1);

        try {
            byte[] excelBytes = excelReporteService.generarMatrizSemanalExcel(lunes, area);
            String filename = "malla-horarios-semana-" + lunes + ".xlsx";

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(excelBytes);

        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping({"/excel/nomina-asistencia", "/asistencia/excel/nomina-asistencia", "/asistencia/excel", "/excel", "/nomina-asistencia"})
    public ResponseEntity<?> descargarNominaAsistencia(
            @RequestHeader(value = "X-Admin-PIN", required = false) String pinHeader,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
            @RequestParam(required = false) String periodo) {

        try {
            verificarAccesoAdmin(pinHeader);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("exito", false, "mensaje", e.getMessage()));
        }

        if (fechaInicio == null) fechaInicio = LocalDate.now().minusDays(7);
        if (fechaFin == null) fechaFin = LocalDate.now();

        try {
            byte[] excelBytes = excelReporteService.generarNominaAsistenciaExcel(fechaInicio, fechaFin);
            String filename = "reporte-nomina-asistencia-" + fechaInicio + "-al-" + fechaFin + ".xlsx";

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(excelBytes);

        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping({"/excel/inventario-corte", "/asistencia/excel/inventario-corte", "/inventario-corte"})
    public ResponseEntity<?> descargarInventarioCorte(
            @RequestHeader(value = "X-Admin-PIN", required = false) String pinHeader,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin) {

        try {
            verificarAccesoAdmin(pinHeader);
        } catch (SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("exito", false, "mensaje", e.getMessage()));
        }

        if (fechaInicio == null) fechaInicio = LocalDate.now().withDayOfMonth(1);
        if (fechaFin == null) fechaFin = LocalDate.now();

        try {
            byte[] excelBytes = excelReporteService.generarInventarioCorteExcel(fechaInicio, fechaFin);
            String filename = "inventario-total-corte-" + fechaInicio + "-al-" + fechaFin + ".xlsx";

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(excelBytes);

        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
