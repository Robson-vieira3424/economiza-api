package economiza.api.Tenant;

import java.util.UUID;

/**
 * Qual conta (tenant) a requisicao atual esta usando.
 *
 * Preenchido pelo TenantFilter depois da autenticacao, e lido pelo
 * TenantAwareDataSource no momento de pegar a conexao. Nenhum service
 * ou repository le daqui para montar WHERE: quem filtra e a RLS.
 */
public final class TenantContext {

    private static final ThreadLocal<UUID> CONTA = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void define(UUID contaId) {
        CONTA.set(contaId);
    }

    public static UUID atual() {
        return CONTA.get();
    }

    /**
     * Para quem precisa de tenant e nao tem. Nao e 403: ver TenantFilter.
     */
    public static UUID obrigatorio() {
        UUID conta = CONTA.get();
        if (conta == null) {
            throw new IllegalStateException("Requisicao sem conta: informe o header X-Conta-Id");
        }
        return conta;
    }

    public static void limpa() {
        CONTA.remove();
    }
}
