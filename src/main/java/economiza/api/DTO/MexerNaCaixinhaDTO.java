package economiza.api.DTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Aporte e saque usam o mesmo payload com valor sempre POSITIVO. O sinal
 * e decidido pelo endpoint (/aportar ou /sacar), e nao pelo cliente:
 * valor negativo num campo de aporte seria um saque disfarçado, passando
 * por cima de qualquer validacao de saldo.
 */
public record MexerNaCaixinhaDTO(
        UUID id,
        @NotNull @Positive BigDecimal valor,
        LocalDate data,
        String motivo
) {
}
