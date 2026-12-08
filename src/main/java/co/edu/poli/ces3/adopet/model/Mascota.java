package co.edu.poli.ces3.adopet.model;

import com.google.gson.annotations.SerializedName;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Mascota {

    private int id;
    private String nombre;
    @SerializedName(value = "razaId", alternate = {"raza_id"})
    private Integer razaId;
    private String razaNombre;
    private String especieNombre;
    private String sexo;
    private String tamanio;
    @SerializedName(value = "edadMeses", alternate = {"edad_meses"})
    private Integer edadMeses;
    @SerializedName(value = "compatibleNinos", alternate = {"compatible_ninos"})
    private boolean compatibleNinos;
    @SerializedName(value = "compatibleOtrasMascotas", alternate = {"compatible_otras_mascotas"})
    private boolean compatibleOtrasMascotas;
    @SerializedName(value = "tieneNecesidadesEspeciales", alternate = {"tiene_necesidades_especiales"})
    private boolean tieneNecesidadesEspeciales;
    @SerializedName(value = "descripcionNecesidades", alternate = {"descripcion_necesidades"})
    private String descripcionNecesidades;
    private String estado;
    @SerializedName(value = "fechaIngreso", alternate = {"fecha_ingreso"})
    private LocalDate fechaIngreso;
    @SerializedName(value = "fechaSalida", alternate = {"fecha_salida"})
    private LocalDate fechaSalida;
    private String edadTexto;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Integer getRazaId() {
        return razaId;
    }

    public void setRazaId(Integer razaId) {
        this.razaId = razaId;
    }

    public String getRazaNombre() {
        return razaNombre;
    }

    public void setRazaNombre(String razaNombre) {
        this.razaNombre = razaNombre;
    }

    public String getEspecieNombre() {
        return especieNombre;
    }

    public void setEspecieNombre(String especieNombre) {
        this.especieNombre = especieNombre;
    }

    public String getSexo() {
        return sexo;
    }

    public void setSexo(String sexo) {
        this.sexo = sexo;
    }

    public String getTamanio() {
        return tamanio;
    }

    public void setTamanio(String tamanio) {
        this.tamanio = tamanio;
    }

    public Integer getEdadMeses() {
        return edadMeses;
    }

    public void setEdadMeses(Integer edadMeses) {
        this.edadMeses = edadMeses;
    }

    public boolean isCompatibleNinos() {
        return compatibleNinos;
    }

    public void setCompatibleNinos(boolean compatibleNinos) {
        this.compatibleNinos = compatibleNinos;
    }

    public boolean isCompatibleOtrasMascotas() {
        return compatibleOtrasMascotas;
    }

    public void setCompatibleOtrasMascotas(boolean compatibleOtrasMascotas) {
        this.compatibleOtrasMascotas = compatibleOtrasMascotas;
    }

    public boolean isTieneNecesidadesEspeciales() {
        return tieneNecesidadesEspeciales;
    }

    public void setTieneNecesidadesEspeciales(boolean tieneNecesidadesEspeciales) {
        this.tieneNecesidadesEspeciales = tieneNecesidadesEspeciales;
    }

    public String getDescripcionNecesidades() {
        return descripcionNecesidades;
    }

    public void setDescripcionNecesidades(String descripcionNecesidades) {
        this.descripcionNecesidades = descripcionNecesidades;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDate getFechaIngreso() {
        return fechaIngreso;
    }

    public void setFechaIngreso(LocalDate fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    public LocalDate getFechaSalida() {
        return fechaSalida;
    }

    public void setFechaSalida(LocalDate fechaSalida) {
        this.fechaSalida = fechaSalida;
    }

    public String getEdadTexto() {
        return edadTexto;
    }

    public void setEdadTexto(String edadTexto) {
        this.edadTexto = edadTexto;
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
