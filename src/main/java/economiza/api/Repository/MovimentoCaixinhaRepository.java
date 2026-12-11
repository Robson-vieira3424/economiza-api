package economiza.api.Repository;

import economiza.api.Model.MovimentoCaixinha;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MovimentoCaixinhaRepository extends JpaRepository<MovimentoCaixinha, UUID> {

    List<MovimentoCaixinha> findByCaixinhaIdAndRemovidoEmIsNullOrderByDataDesc(UUID caixinhaId);

    Optional<MovimentoCaixinha> findByIdAndRemovidoEmIsNull(UUID id);

    @Query("""
            select coalesce(sum(m.valor), 0) from MovimentoCaixinha m
            where m.caixinhaId = :caixinhaId and m.removidoEm is null
            """)
    BigDecimal saldoDe(@Param("caixinhaId") UUID caixinhaId);

    /**
     * Saldo de todas as caixinhas numa consulta.
     *
     * Listar N caixinhas chamando saldoDe() em cada uma seriam N+1
     * consultas. Com poucas caixinhas nao doi; com o historico crescendo,
     * doi na tela que abre primeiro.
     */
    @Query("""
            select m.caixinhaId as caixinhaId, coalesce(sum(m.valor), 0) as saldo
            from MovimentoCaixinha m
            where m.removidoEm is null
            group by m.caixinhaId
            """)
    List<SaldoPorCaixinha> saldos();

    interface SaldoPorCaixinha {
        UUID getCaixinhaId();

        BigDecimal getSaldo();
    }
}
