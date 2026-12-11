package economiza.api.Model;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Toda entidade de dado carrega conta_id. Sem excecao: e o que permite
 * uma tabela por entidade com RLS por tenant.
 *
 * atualizadoEm e removidoEm existem pela sincronizacao: o cliente puxa
 * deltas ("o que mudou desde X") e precisa saber o que foi APAGADO.
 * Delete fisico nao sincroniza — o cliente nunca descobre que o registro
 * sumiu. Dai tombstone em vez de delete.
 *
 * As tres colunas de data sao mantidas pelo banco (default now() e um
 * trigger em atualizado_em), por isso insertable/updatable false.
 */
@MappedSuperclass
@Getter
@Setter
public abstract class RegistroDeConta extends BaseEntity {

    @Column(name = "conta_id", nullable = false, updatable = false)
    private UUID contaId;

    @Column(name = "criado_em", insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @Column(name = "atualizado_em", insertable = false, updatable = false)
    private OffsetDateTime atualizadoEm;

    @Column(name = "removido_em")
    private OffsetDateTime removidoEm;

    public boolean estaRemovido() {
        return removidoEm != null;
    }
}
