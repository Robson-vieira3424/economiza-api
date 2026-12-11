package economiza.api.Repository;

import economiza.api.Model.Recorrente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecorrenteRepository extends JpaRepository<Recorrente, UUID> {

    List<Recorrente> findByRemovidoEmIsNullOrderByDiaVencimentoAsc();

    Optional<Recorrente> findByIdAndRemovidoEmIsNull(UUID id);

    /**
     * Recorrentes vigentes no periodo: comecaram antes do fim dele e nao
     * terminaram antes do inicio.
     */
    List<Recorrente> findByAtivoTrueAndRemovidoEmIsNullAndInicioLessThanEqualAndFimIsNull(
            LocalDate fimDoPeriodo);

    List<Recorrente> findByAtivoTrueAndRemovidoEmIsNullAndInicioLessThanEqualAndFimGreaterThanEqual(
            LocalDate fimDoPeriodo, LocalDate inicioDoPeriodo);
}
