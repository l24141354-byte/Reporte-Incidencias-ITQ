package com.example.reporteincidenciasitq.models;

import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.IgnoreExtraProperties;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@IgnoreExtraProperties
public class Incidencia {
    public static final String ESTATUS_PENDIENTE = "Pendiente";
    public static final String ESTATUS_EN_PROCESO = "En proceso";
    public static final String ESTATUS_RESUELTO = "Resuelto";

    public static final String PRIORIDAD_BAJA = "Baja";
    public static final String PRIORIDAD_MEDIA = "Media";
    public static final String PRIORIDAD_ALTA = "Alta";
    public static final String PRIORIDAD_URGENTE = "Urgente";

    private String id;
    private String titulo;
    private String descripcion;
    private String edificio;
    private GeoPoint ubicacion;
    private List<String> fotos = new ArrayList<>();
    private String estatus = ESTATUS_PENDIENTE;
    private String prioridad = PRIORIDAD_MEDIA;
    private String usuario_id;
    private String usuario_nombre;
    private List<String> evidencia_resolucion = new ArrayList<>();
    private String notas_mantenimiento;

    @ServerTimestamp
    private Date timestamp;

    // Constructor vacío requerido para Firestore
    public Incidencia() {
    }

    public Incidencia(String id, String titulo, String descripcion, String edificio,
                      GeoPoint ubicacion, List<String> fotos, String usuario_id, String usuario_nombre) {
        this.id = id;
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.edificio = edificio;
        this.ubicacion = ubicacion;
        this.fotos = fotos != null ? fotos : new ArrayList<>();
        this.usuario_id = usuario_id;
        this.usuario_nombre = usuario_nombre;
        this.estatus = ESTATUS_PENDIENTE;
        this.prioridad = PRIORIDAD_MEDIA;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getEdificio() {
        return edificio;
    }

    public void setEdificio(String edificio) {
        this.edificio = edificio;
    }

    public GeoPoint getUbicacion() {
        return ubicacion;
    }

    public void setUbicacion(GeoPoint ubicacion) {
        this.ubicacion = ubicacion;
    }

    public List<String> getFotos() {
        return fotos;
    }

    public void setFotos(List<String> fotos) {
        this.fotos = fotos;
    }

    public String getEstatus() {
        return estatus;
    }

    public void setEstatus(String estatus) {
        this.estatus = estatus;
    }

    public String getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(String prioridad) {
        this.prioridad = prioridad;
    }

    public String getUsuario_id() {
        return usuario_id;
    }

    public void setUsuario_id(String usuario_id) {
        this.usuario_id = usuario_id;
    }

    public String getUsuario_nombre() {
        return usuario_nombre;
    }

    public void setUsuario_nombre(String usuario_nombre) {
        this.usuario_nombre = usuario_nombre;
    }

    public List<String> getEvidencia_resolucion() {
        return evidencia_resolucion;
    }

    public void setEvidencia_resolucion(List<String> evidencia_resolucion) {
        this.evidencia_resolucion = evidencia_resolucion;
    }

    public String getNotas_mantenimiento() {
        return notas_mantenimiento;
    }

    public void setNotas_mantenimiento(String notas_mantenimiento) {
        this.notas_mantenimiento = notas_mantenimiento;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Date timestamp) {
        this.timestamp = timestamp;
    }
}
