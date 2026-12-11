package economiza.api.Service;

import economiza.api.DTO.ContaDTO;
import economiza.api.DTO.LoginRequestDTO;
import economiza.api.DTO.RegisterRequestDTO;
import economiza.api.DTO.SessaoDTO;
import economiza.api.Exception.BusinessException;
import economiza.api.Model.Conta;
import economiza.api.Model.Membro;
import economiza.api.Model.MembroId;
import economiza.api.Model.PapelMembro;
import economiza.api.Model.Usuario;
import economiza.api.Repository.ContaRepository;
import economiza.api.Repository.MembroRepository;
import economiza.api.Repository.UsuarioRepository;
import economiza.api.Security.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ContaRepository contaRepository;

    @Autowired
    private MembroRepository membroRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * Cria usuario e a primeira conta dele.
     *
     * Nao semeia categorias aqui. Elas nascem no app (ver
     * constants/categorias.ts no repositorio do front) e sobem no primeiro
     * sync com o id que o aparelho gerou. Semear tambem no servidor daria
     * duas fontes de verdade para a mesma lista — e, como categoria esta
     * sob RLS, exigiria setar tenant no meio do cadastro, antes de o
     * usuario sequer ter token.
     */
    @Transactional
    public SessaoDTO registrar(RegisterRequestDTO dados) {
        if (usuarioRepository.existsByEmail(dados.email())) {
            throw new BusinessException("Ja existe conta com este e-mail");
        }

        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setNome(dados.nome().trim());
        usuario.setEmail(dados.email().trim());
        usuario.setSenhaHash(passwordEncoder.encode(dados.senha()));
        usuarioRepository.save(usuario);

        Conta conta = new Conta();
        conta.setId(UUID.randomUUID());
        conta.setNome("Minhas contas");
        conta.setDonoId(usuario.getId());
        contaRepository.save(conta);

        Membro membro = new Membro();
        membro.setId(new MembroId(conta.getId(), usuario.getId()));
        membro.setPapel(PapelMembro.DONO);
        membroRepository.save(membro);

        return montarSessao(usuario);
    }

    @Transactional(readOnly = true)
    public SessaoDTO login(LoginRequestDTO dados) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dados.email(), dados.senha()));
        } catch (BadCredentialsException e) {
            // Mesma mensagem para e-mail inexistente e senha errada: dizer
            // qual dos dois falhou entrega quais e-mails tem conta.
            throw new BusinessException("E-mail ou senha invalidos");
        }

        Usuario usuario = usuarioRepository.findByEmail(dados.email())
                .orElseThrow(() -> new BusinessException("E-mail ou senha invalidos"));

        return montarSessao(usuario);
    }

    private SessaoDTO montarSessao(Usuario usuario) {
        List<ContaDTO> contas = membroRepository.findByIdUsuarioId(usuario.getId()).stream()
                .flatMap(m -> contaRepository.findById(m.getId().getContaId())
                        .map(c -> new ContaDTO(c.getId(), c.getNome(), m.getPapel()))
                        .stream())
                .toList();

        return new SessaoDTO(
                jwtUtil.generateToken(usuario.getEmail()),
                usuario.getId(),
                usuario.getNome(),
                usuario.getEmail(),
                contas
        );
    }
}
