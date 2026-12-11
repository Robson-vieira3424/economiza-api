package economiza.api.DTO;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

/**
 * O que a tela de fechamento do mes precisa.
 *
 * `sugestoes` e o rateio da sobra pelos pctRateio das caixinhas, ja
 * limitado ao que falta em cada uma — nao faz sentido sugerir R$300 para
 * uma caixinha que precisa de R$80. O que sobra desse limite aparece em
 * `sobraNaoAlocada`, para o usuario decidir.
 */
public record ResumoMesDTO(
        YearMonth mes,
        BigDecimal receitas,
        BigDecimal gastos,
        BigDecimal sobra,
        BigDecimal sobraNaoAlocada,
        List<Sugestao> sugestoes
) {
    public record Sugestao(UUID caixinhaId, String nome, BigDecimal valor) {
    }
}
