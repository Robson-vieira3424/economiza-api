package economiza.api.Repository;

import economiza.api.Model.Lancamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LancamentoRepository extends JpaRepository<Lancamento, UUID> {

    List<Lancamento> findByDataBetweenAndRemovidoEmIsNullOrderByDataDesc(LocalDate de, LocalDate ate);

    Optional<Lancamento> findByIdAndRemovidoEmIsNull(UUID id);

    boolean existsByCategoriaIdAndRemovidoEmIsNull(UUID categoriaId);
}
