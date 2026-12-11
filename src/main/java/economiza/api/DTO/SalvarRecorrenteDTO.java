package economiza.api.DTO;

import economiza.api.Model.TipoMovimento;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.UUID;

/**
 * Os dois casos de recorrencia no mesmo payload:
 *
 * - sem fim (luz, internet): fim e parcelasTotal nulos;
 * - parcelado (compra em 10x): parcelasTotal preenchido, e o fim sai de
 *   inicio + parcelas - 1. Mandar parcelasTotal basta; mandar os dois e
 *   aceito, mas tem de bater.
 */
public record SalvarRecorrenteDTO(
        UUID id,
        @NotBlank String nome,
        @NotNull @Positive BigDecimal valor,
        @NotNull TipoMovimento tipo,
        @NotNull UUID categoriaId,
        @Min(1) @Max(31) int diaVencimento,
        @NotNull YearMonth inicio,
        YearMonth fim,
        @Positive Integer parcelasTotal,
        Boolean ativo
) {
}
