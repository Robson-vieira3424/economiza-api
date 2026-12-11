package economiza.api;

import economiza.api.Service.RecorrenteService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Nao precisa de banco nem de contexto do Spring: testa as duas funcoes
 * puras que sustentam a geracao de lancamentos.
 */
class RecorrenciaTest {

    @Test
    void vencimentoNoDia31CaiNoUltimoDiaDoMesCurto() {
        // Sem o clamp, dia 31 estouraria em fevereiro, abril, junho...
        assertEquals(LocalDate.of(2027, 2, 28),
                RecorrenteService.vencimentoEm(YearMonth.of(2027, 2), 31));
        assertEquals(LocalDate.of(2027, 4, 30),
                RecorrenteService.vencimentoEm(YearMonth.of(2027, 4), 31));
        assertEquals(LocalDate.of(2027, 1, 31),
                RecorrenteService.vencimentoEm(YearMonth.of(2027, 1), 31));
    }

    @Test
    void vencimentoRespeitaAnoBissexto() {
        assertEquals(LocalDate.of(2028, 2, 29),
                RecorrenteService.vencimentoEm(YearMonth.of(2028, 2), 30));
        assertEquals(LocalDate.of(2027, 2, 28),
                RecorrenteService.vencimentoEm(YearMonth.of(2027, 2), 30));
    }

    @Test
    void vencimentoNormalNaoEAlterado() {
        assertEquals(LocalDate.of(2027, 3, 10),
                RecorrenteService.vencimentoEm(YearMonth.of(2027, 3), 10));
    }

    @Test
    void idDaOcorrenciaEEstavel() {
        UUID recorrente = UUID.fromString("11111111-1111-1111-1111-111111111111");

        // Mesma entrada, mesmo id: e o que impede a geracao de duplicar,
        // e o que faz app e servidor chegarem ao mesmo lancamento.
        assertEquals(
                RecorrenteService.idDaOcorrencia(recorrente, YearMonth.of(2027, 1)),
                RecorrenteService.idDaOcorrencia(recorrente, YearMonth.of(2027, 1)));
    }

    @Test
    void idDaOcorrenciaMudaPorMesEPorRecorrente() {
        UUID a = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID b = UUID.fromString("22222222-2222-2222-2222-222222222222");

        assertNotEquals(
                RecorrenteService.idDaOcorrencia(a, YearMonth.of(2027, 1)),
                RecorrenteService.idDaOcorrencia(a, YearMonth.of(2027, 2)));
        assertNotEquals(
                RecorrenteService.idDaOcorrencia(a, YearMonth.of(2027, 1)),
                RecorrenteService.idDaOcorrencia(b, YearMonth.of(2027, 1)));
    }
}
