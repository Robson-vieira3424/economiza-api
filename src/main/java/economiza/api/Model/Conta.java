package economiza.api.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * O tenant.
 *
 * O tenant e a Conta, e nao o Usuario, de proposito. Usuario sozinho e
 * uma Conta com um Membro — uma tabela a mais hoje, que compra dividir
 * financas depois (casal, familia) sem migrar todas as tabelas.
 */
@Entity
@Table(name = "conta")
@Getter
@Setter
@NoArgsConstructor
public class Conta extends BaseEntity {

    @Column(nullable = false)
    private String nome;

    @Column(name = "dono_id", nullable = false)
    private UUID donoId;

    @Column(name = "criada_em", insertable = false, updatable = false)
    private OffsetDateTime criadaEm;
}
