package economiza.api.DTO;

import economiza.api.Model.TipoMovimento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record SalvarLancamentoDTO(
        UUID id,
        @NotNull LocalDate data,
        @NotNull @Positive BigDecimal valor,
        @NotNull TipoMovimento tipo,
        @NotNull UUID categoriaId,
        String descricao
) {
}
