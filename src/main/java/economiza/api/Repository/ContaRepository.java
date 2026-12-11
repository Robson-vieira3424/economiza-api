package economiza.api.Repository;

import economiza.api.Model.Conta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ContaRepository extends JpaRepository<Conta, UUID> {

    /**
     * Contas de que o usuario participa.
     *
     * conta fica fora da RLS (o login acontece antes de haver tenant),
     * entao este e um dos poucos lugares onde o filtro e explicito.
     */
    @Query("""
            select c from Conta c
            where c.id in (select m.id.contaId from Membro m where m.id.usuarioId = :usuarioId)
            order by c.criadaEm
            """)
    List<Conta> doUsuario(@Param("usuarioId") UUID usuarioId);
}
