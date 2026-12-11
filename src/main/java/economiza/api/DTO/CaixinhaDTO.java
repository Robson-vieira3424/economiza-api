package economiza.api.DTO;

import economiza.api.Model.Caixinha;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

public record CaixinhaDTO(
        UUID id,
        String nome,
        BigDecimal alvo,
        BigDecimal saldo,
        BigDecimal pctRateio,
        String cor,
        int ordem,
        /** Quanto falta para o alvo. Nunca negativo. */
        BigDecimal falta
) {
    public static CaixinhaDTO de(Caixinha c, BigDecimal saldo) {
        // Escala fixa em 2: saldo vem de um sum() e falta de uma
        // subtracao, e cada um traria a sua propria escala pro JSON.
        BigDecimal real = (saldo == null ? BigDecimal.ZERO : saldo)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal falta = c.getAlvo().subtract(real).max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
        return new CaixinhaDTO(c.getId(), c.getNome(), c.getAlvo(), real,
                c.getPctRateio(), c.getCor(), c.getOrdem(), falta);
    }
}
