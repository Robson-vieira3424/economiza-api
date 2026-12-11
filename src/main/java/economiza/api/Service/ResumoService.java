package economiza.api.Service;

import economiza.api.DTO.ResumoMesDTO;
import economiza.api.Model.Caixinha;
import economiza.api.Model.TipoMovimento;
import economiza.api.Repository.CaixinhaRepository;
import economiza.api.Repository.LancamentoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** O que a tela de fechamento do mes consome. */
@Service
public class ResumoService {

    @Autowired
    private LancamentoRepository lancamentoRepository;

    @Autowired
    private CaixinhaRepository caixinhaRepository;

    @Autowired
    private CaixinhaService caixinhaService;

    @Transactional(readOnly = true)
    public ResumoMesDTO doMes(YearMonth mes) {
        BigDecimal receitas = BigDecimal.ZERO;
        BigDecimal gastos = BigDecimal.ZERO;

        for (var total : lancamentoRepository.totaisNoPeriodo(mes.atDay(1), mes.atEndOfMonth())) {
            if (total.getTipo() == TipoMovimento.RECEITA) {
                receitas = total.getTotal();
            } else {
                gastos = total.getTotal();
            }
        }

        BigDecimal sobra = receitas.subtract(gastos);
        List<ResumoMesDTO.Sugestao> sugestoes = new ArrayList<>();
        BigDecimal alocado = BigDecimal.ZERO;

        if (sobra.compareTo(BigDecimal.ZERO) > 0) {
            Map<UUID, BigDecimal> saldos = caixinhaService.saldosPorCaixinha();

            for (Caixinha c : caixinhaRepository.findByRemovidoEmIsNullOrderByOrdemAsc()) {
                if (c.getPctRateio().compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }

                BigDecimal saldo = saldos.getOrDefault(c.getId(), BigDecimal.ZERO);
                BigDecimal falta = c.getAlvo().subtract(saldo).max(BigDecimal.ZERO);

                // Limitado ao que falta: sugerir R$300 para uma caixinha
                // que precisa de R$80 faria o usuario trancar dinheiro
                // que ele nao precisava trancar.
                // A escala vem depois do min(): falta carrega a escala do
                // alvo, entao sem isto um campo sairia "80" e o outro
                // "300.00" no mesmo JSON.
                BigDecimal fatia = sobra.multiply(c.getPctRateio())
                        .setScale(2, RoundingMode.DOWN)
                        .min(falta)
                        .setScale(2, RoundingMode.DOWN);

                if (fatia.compareTo(BigDecimal.ZERO) > 0) {
                    sugestoes.add(new ResumoMesDTO.Sugestao(c.getId(), c.getNome(), fatia));
                    alocado = alocado.add(fatia);
                }
            }
        }

        BigDecimal naoAlocada = sobra.subtract(alocado).max(BigDecimal.ZERO);

        return new ResumoMesDTO(mes, receitas, gastos, sobra, naoAlocada, sugestoes);
    }
}
