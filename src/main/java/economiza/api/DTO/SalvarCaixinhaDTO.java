package economiza.api.DTO;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

public record SalvarCaixinhaDTO(
        UUID id,
        @NotBlank String nome,
        @NotNull @Positive BigDecimal alvo,
        @DecimalMin("0.0") @DecimalMax("1.0") BigDecimal pctRateio,
        @NotBlank String cor,
        Integer ordem
) {
}
