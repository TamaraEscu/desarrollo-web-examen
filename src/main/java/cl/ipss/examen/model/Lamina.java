package cl.ipss.examen.model;

import cl.ipss.examen.model.enums.TipoLamina;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Entidad JPA que representa una lamina perteneciente a un album (tabla {@code laminas}).
 * Regla de cantidad: {@code 0} = faltante, {@code 1} = obtenida sin repetir,
 * {@code >= 2} = repetida (con {@code repetidas = cantidad - 1}).
 * El campo {@code fotoUrl} es opcional (permite URL/ruta o posterior extension multipart en Parte B).
 */
@Entity
@Table(
        name = "laminas",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_lamina_album_numero",
                columnNames = {"album_id", "numero"}
        )
)
@Getter
@Setter
@NoArgsConstructor
public class Lamina {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer numero;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoLamina tipo;

    @Column(name = "foto_url", length = 500)
    private String fotoUrl;

    @Column(nullable = false)
    private Integer cantidad;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "album_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_lamina_album")
    )
    private Album album;

    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    @PrePersist
    void alCrear() {
        LocalDateTime ahora = LocalDateTime.now();
        this.creadoEn = ahora;
        this.actualizadoEn = ahora;
    }

    @PreUpdate
    void alActualizar() {
        this.actualizadoEn = LocalDateTime.now();
    }
}
