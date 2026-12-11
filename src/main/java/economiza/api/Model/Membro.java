package economiza.api.Model;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * Liga usuario e conta. Fica FORA da RLS de proposito: a checagem de
 * participacao acontece antes de existir tenant, entao ela nao pode
 * depender do tenant estar setado.
 */
@Entity
@Table(name = "membro")
@Getter
@Setter
@NoArgsConstructor
public class Membro {

    @EmbeddedId
    private MembroId id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PapelMembro papel;

    @Column(name = "entrou_em", insertable = false, updatable = false)
    private OffsetDateTime entrouEm;
}
