package com.salgueros.asistencia.dto;

import java.util.List;

public class EnrolamientoRequestDTO {
    private String cedula;
    private List<Double> vectorEmbedding;
    private String adminPin;

    public EnrolamientoRequestDTO() {}

    public EnrolamientoRequestDTO(String cedula, List<Double> vectorEmbedding) {
        this.cedula = cedula;
        this.vectorEmbedding = vectorEmbedding;
    }

    public EnrolamientoRequestDTO(String cedula, List<Double> vectorEmbedding, String adminPin) {
        this.cedula = cedula;
        this.vectorEmbedding = vectorEmbedding;
        this.adminPin = adminPin;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }

    public List<Double> getVectorEmbedding() { return vectorEmbedding; }
    public void setVectorEmbedding(List<Double> vectorEmbedding) { this.vectorEmbedding = vectorEmbedding; }

    public String getAdminPin() { return adminPin; }
    public void setAdminPin(String adminPin) { this.adminPin = adminPin; }

    public static class Builder {
        private String cedula;
        private List<Double> vectorEmbedding;
        private String adminPin;

        public Builder cedula(String cedula) { this.cedula = cedula; return this; }
        public Builder vectorEmbedding(List<Double> vectorEmbedding) { this.vectorEmbedding = vectorEmbedding; return this; }
        public Builder adminPin(String adminPin) { this.adminPin = adminPin; return this; }

        public EnrolamientoRequestDTO build() {
            return new EnrolamientoRequestDTO(cedula, vectorEmbedding, adminPin);
        }
    }
}
