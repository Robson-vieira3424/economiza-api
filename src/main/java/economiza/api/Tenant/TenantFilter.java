package economiza.api.Tenant;

import economiza.api.Model.MembroId;
import economiza.api.Model.Usuario;
import economiza.api.Repository.MembroRepository;
import economiza.api.Repository.UsuarioRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

/**
 * Resolve o tenant da requisicao.
 *
 * O conta_id vem SO do header X-Conta-Id. Nunca do body, nunca da query:
 * se viesse do body, bastaria trocar um campo no JSON para escrever na
 * conta de outro, e a validacao de participacao ficaria espalhada por
 * todo controller em vez de morar num lugar.
 *
 * Conta que nao existe e conta de que o usuario nao e membro recebem a
 * MESMA resposta, 404. Um 403 confirmaria que a conta existe, o que
 * permite varrer ids para descobrir contas alheias.
 *
 * Sem header, o tenant fica nulo: a RLS passa a nao casar com nada e as
 * consultas voltam vazias. Falha fechada. Endpoints que precisam de
 * tenant reclamam via TenantContext.obrigatorio().
 */
@Component
public class TenantFilter extends OncePerRequestFilter {

    // A ordem nao vem de @Order: este filtro e inserido logo depois do
    // JwtAuthFilter na cadeia do Spring Security (ver SecurityConfig).
    // Sem usuario autenticado nao da para checar participacao.

    public static final String HEADER = "X-Conta-Id";

    @Autowired
    private MembroRepository membroRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        try {
            String bruto = request.getHeader(HEADER);

            if (bruto != null && !bruto.isBlank()) {
                Optional<UUID> conta = resolver(bruto.trim());
                if (conta.isEmpty()) {
                    naoEncontrado(response);
                    return;
                }
                TenantContext.define(conta.get());
            }

            chain.doFilter(request, response);
        } finally {
            // Sempre. A thread volta para o pool do servidor, e um tenant
            // deixado aqui seria herdado pela proxima requisicao.
            TenantContext.limpa();
        }
    }

    private Optional<UUID> resolver(String bruto) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return Optional.empty();
        }

        UUID contaId;
        try {
            contaId = UUID.fromString(bruto);
        } catch (IllegalArgumentException e) {
            // Header malformado tem a mesma resposta de conta inexistente:
            // nao vale dizer ao cliente que o formato estava certo.
            return Optional.empty();
        }

        Usuario usuario = usuarioRepository.findByEmail(auth.getName()).orElse(null);
        if (usuario == null) {
            return Optional.empty();
        }

        boolean eMembro = membroRepository.existsById(new MembroId(contaId, usuario.getId()));
        return eMembro ? Optional.of(contaId) : Optional.empty();
    }

    private void naoEncontrado(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"Conta nao encontrada\"}");
    }
}
