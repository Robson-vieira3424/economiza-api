package economiza.api.Repository;

import economiza.api.Model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Nenhum metodo aqui filtra por conta: a RLS ja faz isso em toda query,
 * inclusive nas herdadas do JpaRepository. findById de registro de outra
 * conta volta vazio, nao volta o registro.
 */
public interface CategoriaRepository extends JpaRepository<Categoria, UUID> {

    List<Categoria> findByRemovidoEmIsNullOrderByOrdemAsc();

    List<Categoria> findByArquivadaFalseAndRemovidoEmIsNullOrderByOrdemAsc();

    Optional<Categoria> findByIdAndRemovidoEmIsNull(UUID id);

    boolean existsByNomeIgnoreCaseAndArquivadaFalseAndRemovidoEmIsNull(String nome);
}
