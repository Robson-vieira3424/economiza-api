package economiza.api.Repository;

import economiza.api.Model.Membro;
import economiza.api.Model.MembroId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * membro fica fora da RLS: a checagem de participacao roda antes de haver
 * tenant, entao ela nao pode depender do tenant estar setado. Por isso
 * aqui nunca se usa findAll() — ele traria membros de todos os usuarios,
 * e filtrar depois em Java e exatamente o descuido que a RLS existe para
 * tornar impossivel nas outras tabelas.
 */
public interface MembroRepository extends JpaRepository<Membro, MembroId> {

    List<Membro> findByIdContaId(UUID contaId);

    List<Membro> findByIdUsuarioId(UUID usuarioId);
}
