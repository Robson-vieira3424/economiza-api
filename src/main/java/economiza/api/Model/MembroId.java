package economiza.api.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class MembroId implements Serializable {

    @Column(name = "conta_id", nullable = false)
    private UUID contaId;

    @Column(name = "usuario_id", nullable = false)
    private UUID usuarioId;
}
