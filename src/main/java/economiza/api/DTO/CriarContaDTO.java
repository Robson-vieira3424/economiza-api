package economiza.api.DTO;

import jakarta.validation.constraints.NotBlank;

public record CriarContaDTO(@NotBlank String nome) {
}
