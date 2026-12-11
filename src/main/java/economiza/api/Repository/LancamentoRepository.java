package economiza.api.Repository;

import economiza.api.Model.Lancamento;
import economiza.api.Model.TipoMovimento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LancamentoRepository extends JpaRepository<Lancamento, UUID> {

    List<Lancamento> findByDataBetweenAndRemovidoEmIsNullOrderByDataDesc(LocalDate de, LocalDate ate);

    Optional<Lancamento> findByIdAndRemovidoEmIsNull(UUID id);

    boolean existsByCategoriaIdAndRemovidoEmIsNull(UUID categoriaId);

    /**
     * Receitas e gastos do periodo somados no banco.
     *
     * Trazer os lancamentos e somar em Java funcionaria — e carregaria o
     * mes inteiro na memoria para devolver dois numeros.
     */
    @Query("""
            select l.tipo as tipo, coalesce(sum(l.valor), 0) as total
            from Lancamento l
            where l.data between :de and :ate and l.removidoEm is null
            group by l.tipo
            """)
    List<TotalPorTipo> totaisNoPeriodo(@Param("de") LocalDate de, @Param("ate") LocalDate ate);

    interface TotalPorTipo {
        TipoMovimento getTipo();

        BigDecimal getTotal();
    }
}
