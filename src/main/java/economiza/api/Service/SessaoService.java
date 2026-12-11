package economiza.api.Service;

import economiza.api.Exception.ForbiddenException;
import economiza.api.Model.Usuario;
import economiza.api.Repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/** Quem esta logado na requisicao atual. */
@Service
public class SessaoService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    public Usuario usuarioAtual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ForbiddenException("Nao autenticado");
        }
        return usuarioRepository.findByEmail(auth.getName())
                .orElseThrow(() -> new ForbiddenException("Nao autenticado"));
    }
}
