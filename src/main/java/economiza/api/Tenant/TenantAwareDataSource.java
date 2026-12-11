package economiza.api.Tenant;

import org.springframework.jdbc.datasource.DelegatingDataSource;

import javax.sql.DataSource;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Aplica o tenant na conexao, e e aqui que o isolamento acontece.
 *
 * A alternativa seria cada repository escrever "where conta_id = ?". Um
 * WHERE esquecido num metodo novo, seis meses depois, vaza dado de outra
 * conta sem ninguem notar. Setando app.conta_id na conexao, a policy de
 * RLS filtra toda query, inclusive as que ainda nao foram escritas.
 *
 * Dois detalhes que nao sao estilo:
 *
 * 1. O valor e aplicado em TODO emprestimo de conexao, inclusive quando
 *    nao ha tenant (ai vai string vazia, que a funcao conta_atual()
 *    converte em NULL e nao casa com nada). Sem isto, uma conexao que
 *    voltou ao pool sem reset entregaria o tenant anterior para a
 *    proxima requisicao — que seria outro usuario.
 *
 * 2. O reset tambem acontece no close(), antes de devolver ao pool.
 *    Redundante de proposito: os dois juntos significam que esquecer um
 *    nao vaza nada.
 *
 * E session-level (set_config com is_local = false) porque a conexao e
 * emprestada antes de a transacao comecar; SET LOCAL aqui nao teria
 * efeito nenhum.
 */
public class TenantAwareDataSource extends DelegatingDataSource {

    private static final String SQL = "select set_config('app.conta_id', ?, false)";

    public TenantAwareDataSource(DataSource alvo) {
        super(alvo);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return preparar(obterAlvo().getConnection());
    }

    @Override
    public Connection getConnection(String usuario, String senha) throws SQLException {
        return preparar(obterAlvo().getConnection(usuario, senha));
    }

    private DataSource obterAlvo() throws SQLException {
        DataSource alvo = getTargetDataSource();
        if (alvo == null) {
            throw new SQLException("DataSource alvo nao configurado");
        }
        return alvo;
    }

    private Connection preparar(Connection conexao) throws SQLException {
        try {
            aplicar(conexao, TenantContext.atual());
        } catch (SQLException e) {
            // Nao devolve ao pool uma conexao sem tenant aplicado: ela
            // poderia estar carregando o tenant de outra requisicao.
            fecharEmSilencio(conexao);
            throw e;
        }
        return envolver(conexao);
    }

    /** Intercepta so o close(), para resetar antes de voltar ao pool. */
    private Connection envolver(Connection conexao) {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, metodo, args) -> {
                    if ("close".equals(metodo.getName())) {
                        try {
                            if (!conexao.isClosed()) {
                                aplicar(conexao, null);
                            }
                        } catch (SQLException ignorado) {
                            // Conexao ja quebrada: o pool descarta. E o
                            // emprestimo seguinte reaplica de todo jeito.
                        }
                        conexao.close();
                        return null;
                    }
                    try {
                        return metodo.invoke(conexao, args);
                    } catch (InvocationTargetException e) {
                        throw e.getTargetException();
                    }
                });
    }

    private void aplicar(Connection conexao, UUID contaId) throws SQLException {
        try (PreparedStatement ps = conexao.prepareStatement(SQL)) {
            ps.setString(1, contaId == null ? "" : contaId.toString());
            ps.execute();
        }
    }

    private void fecharEmSilencio(Connection conexao) {
        try {
            conexao.close();
        } catch (SQLException ignorado) {
            // nada a fazer
        }
    }
}
