package co.edu.poli.ces3.adopet.model;

import com.google.gson.annotations.SerializedName;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class SolicitudAdopcion {

    private int id;
    @SerializedName(value = "usuarioId", alternate = {"usuario_id"})
    private Integer usuarioId;
    @SerializedName(value = "mascotaId", alternate = {"mascota_id"})
    private Integer mascotaId;
    @SerializedName(value = "tieneEspacioExterior", alternate = {"tiene_espacio_exterior"})
    private boolean tieneEspacioExterior;
    @SerializedName(value = "experienciaPrevia", alternate = {"experiencia_previa"})
    private boolean experienciaPrevia;
    @SerializedName(value = "tieneNinosHogar", alternate = {"tiene_ninos_hogar"})
    private boolean tieneNinosHogar;
    @SerializedName(value = "tieneOtrasMascotas", alternate = {"tiene_otras_mascotas"})
    private boolean tieneOtrasMascotas;
    private String estado;
    @SerializedName(value = "fechaSolicitud", alternate = {"fecha_solicitud"})
    private LocalDate fechaSolicitud;
    @SerializedName(value = "fechaResolucion", alternate = {"fecha_resolucion"})
    private LocalDate fechaResolucion;
    private String observaciones;
    private String usuarioNombre;
    private String mascotaNombre;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Integer usuarioId) {
        this.usuarioId = usuarioId;
    }

    public Integer getMascotaId() {
        return mascotaId;
    }

    public void setMascotaId(Integer mascotaId) {
        this.mascotaId = mascotaId;
    }

    public boolean isTieneEspacioExterior() {
        return tieneEspacioExterior;
    }

    public void setTieneEspacioExterior(boolean tieneEspacioExterior) {
        this.tieneEspacioExterior = tieneEspacioExterior;
    }

    public boolean isExperienciaPrevia() {
        return experienciaPrevia;
    }

    public void setExperienciaPrevia(boolean experienciaPrevia) {
        this.experienciaPrevia = experienciaPrevia;
    }

    public boolean isTieneNinosHogar() {
        return tieneNinosHogar;
    }

    public void setTieneNinosHogar(boolean tieneNinosHogar) {
        this.tieneNinosHogar = tieneNinosHogar;
    }

    public boolean isTieneOtrasMascotas() {
        return tieneOtrasMascotas;
    }

    public void setTieneOtrasMascotas(boolean tieneOtrasMascotas) {
        this.tieneOtrasMascotas = tieneOtrasMascotas;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDate getFechaSolicitud() {
        return fechaSolicitud;
    }

    public void setFechaSolicitud(LocalDate fechaSolicitud) {
        this.fechaSolicitud = fechaSolicitud;
    }

    public LocalDate getFechaResolucion() {
        return fechaResolucion;
    }

    public void setFechaResolucion(LocalDate fechaResolucion) {
        this.fechaResolucion = fechaResolucion;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public String getUsuarioNombre() {
        return usuarioNombre;
    }

    public void setUsuarioNombre(String usuarioNombre) {
        this.usuarioNombre = usuarioNombre;
    }

    public String getMascotaNombre() {
        return mascotaNombre;
    }

    public void setMascotaNombre(String mascotaNombre) {
        this.mascotaNombre = mascotaNombre;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }
}
