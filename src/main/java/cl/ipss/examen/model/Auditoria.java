package cl.ipss.examen.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/** Historial independiente de las filas originales para conservar las bajas. */
@Entity
@Table(name = "auditoria", indexes = @Index(name = "idx_auditoria_album", columnList = "album_id,id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Auditoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 12)
    private String entidad;
    @Column(name = "registro_id", nullable = false)
    private Long registroId;
    @Column(name = "album_id", nullable = false)
    private Long albumId;
    @Column(nullable = false, length = 12)
    private String operacion;
    @Column(columnDefinition = "TEXT")
    private String anterior;
    @Column(columnDefinition = "TEXT")
    private String nuevo;
    @Column(nullable = false)
    private LocalDateTime fecha;

    public Auditoria(String entidad, Long registroId, Long albumId, String anterior, String nuevo) {
        this.entidad = entidad;
        this.registroId = registroId;
        this.albumId = albumId;
        this.anterior = anterior;
        this.nuevo = nuevo;
        this.operacion = anterior == null ? "CREAR" : nuevo == null ? "ELIMINAR" : "ACTUALIZAR";
        this.fecha = LocalDateTime.now();
    }
}
