package economiza.api.DTO;

import economiza.api.Model.EscopoCategoria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * O id e opcional e vem do CLIENTE.
 *
 * O app e offline-first: a categoria nasce no aparelho, sem sinal, e sobe
 * depois. Se o servidor gerasse o id, o registro ficaria sem identidade
 * ate sincronizar e um reenvio criaria duplicata. Com o id vindo pronto,
 * reenviar o mesmo POST e inofensivo.
 */
public record SalvarCategoriaDTO(
        UUID id,
        @NotBlank String nome,
        @NotBlank String cor,
        @NotBlank String icone,
        @NotNull EscopoCategoria escopo,
        Integer ordem
) {
}
