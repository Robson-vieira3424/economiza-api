package economiza.api.DTO;

import java.util.List;
import java.util.UUID;

/**
 * Resposta do login e do registro.
 *
 * Vem com as contas porque o cliente precisa saber qual mandar no
 * X-Conta-Id da proxima requisicao. Sem isto o app faria login e nao
 * teria o que fazer com o token.
 */
public record SessaoDTO(
        String token,
        UUID usuarioId,
        String nome,
        String email,
        List<ContaDTO> contas
) {
}
