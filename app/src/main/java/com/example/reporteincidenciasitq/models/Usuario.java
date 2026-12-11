package com.example.reporteincidenciasitq.models;

import com.google.firebase.firestore.IgnoreExtraProperties;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

@IgnoreExtraProperties
public class Usuario {
    public static final String ROL_ALUMNO = "alumno";
    public static final String ROL_PROFESOR = "profesor";
    public static final String ROL_ADMIN = "admin";

    private String uid;
    private String nombre;
    private String correo;
    private String rol; // "alumno" | "profesor" | "admin"
    private String fcmToken;

    @ServerTimestamp
    private Date fecha_registro;

    // Constructor vacío requerido para Firestore
    public Usuario() {
    }

    public Usuario(String uid, String nombre, String correo, String rol) {
        this.uid = uid;
        this.nombre = nombre;
        this.correo = correo;
        this.rol = rol;
    }

    public Usuario(String uid, String nombre, String correo, String rol, Date fecha_registro) {
        this.uid = uid;
        this.nombre = nombre;
        this.correo = correo;
        this.rol = rol;
        this.fecha_registro = fecha_registro;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public String getFcmToken() {
        return fcmToken;
    }

    public void setFcmToken(String fcmToken) {
        this.fcmToken = fcmToken;
    }

    public Date getFecha_registro() {
        return fecha_registro;
    }

    public void setFecha_registro(Date fecha_registro) {
        this.fecha_registro = fecha_registro;
    }

    public boolean isAdmin() {
        return ROL_ADMIN.equalsIgnoreCase(this.rol);
    }

    public boolean isProfesor() {
        return ROL_PROFESOR.equalsIgnoreCase(this.rol);
    }

    public boolean isAlumno() {
        return ROL_ALUMNO.equalsIgnoreCase(this.rol);
    }
}
