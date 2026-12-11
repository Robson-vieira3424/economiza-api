package economiza.api;

import economiza.api.Tenant.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Os testes de vazamento. Se algum destes quebrar, dado de um usuario
 * esta visivel para outro — e nada mais importa ate consertar.
 *
 * Roda contra Postgres de verdade, porque o que esta sendo testado e a
 * RLS. Banco em memoria nao tem policy nenhuma e passaria em tudo sem
 * provar nada. Sem DB_HOST no ambiente, os testes sao pulados.
 *
 * IMPORTANTE: a conexao precisa ser do usuario da aplicacao (sem
 * BYPASSRLS e nao dono das tabelas). Rodando como dono do schema, a
 * policy e ignorada e estes testes passam falsamente.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "DB_HOST", matches = ".+")
class TenantIsolamentoTest {

    @Autowired
    private DataSource dataSource;

    private UUID contaA;
    private UUID contaB;

    @AfterEach
    void limpa() {
        TenantContext.limpa();
    }

    @Test
    void naoVeCategoriaDeOutraConta() throws SQLException {
        prepararDuasContas();

        TenantContext.define(contaA);
        try (Connection c = dataSource.getConnection()) {
            assertEquals(1, contar(c, "categoria"),
                    "a conta A deveria ver so a propria categoria");
            assertEquals("A", primeiroNome(c),
                    "o nome visto deveria ser o da conta A");
        }

        TenantContext.define(contaB);
        try (Connection c = dataSource.getConnection()) {
            assertEquals("B", primeiroNome(c));
        }
    }

    @Test
    void semTenantNaoVeNada() throws SQLException {
        prepararDuasContas();

        // Sem SET: conta_atual() devolve NULL, a policy nao casa com nada.
        // Falha fechada — e nao excecao, nem tabela inteira.
        TenantContext.limpa();
        try (Connection c = dataSource.getConnection()) {
            assertEquals(0, contar(c, "categoria"),
                    "sem tenant a consulta tem de voltar vazia");
        }
    }

    @Test
    void naoEscreveNaContaDeOutro() throws SQLException {
        prepararDuasContas();

        TenantContext.define(contaA);
        try (Connection c = dataSource.getConnection()) {
            // conta_id da conta B, tenant da conta A: o "with check" da
            // policy barra. Sem ele, a RLS esconderia a leitura mas
            // deixaria escrever na conta alheia.
            SQLException erro = assertThrows(SQLException.class,
                    () -> inserirCategoria(c, contaB, "invasora"));
            assertNotNull(erro.getMessage());
        }
    }

    @Test
    void conexaoDevolvidaAoPoolNaoCarregaTenant() throws SQLException {
        prepararDuasContas();

        TenantContext.define(contaA);
        try (Connection c = dataSource.getConnection()) {
            assertEquals(1, contar(c, "categoria"));
        }

        // Mesmo pool, proxima requisicao sem tenant. Se o reset no close()
        // nao funcionasse, aqui apareceria a categoria da conta A.
        TenantContext.limpa();
        try (Connection c = dataSource.getConnection()) {
            assertEquals(0, contar(c, "categoria"),
                    "a conexao reaproveitada vazou o tenant anterior");
        }
    }

    /* ----------------------------------------------------------- */

    private void prepararDuasContas() throws SQLException {
        contaA = UUID.randomUUID();
        contaB = UUID.randomUUID();

        // O preparo roda sem tenant, entao insere pelas tabelas que estao
        // fora da RLS (usuario, conta) e depois usa cada tenant para a
        // propria categoria.
        UUID usuario = UUID.randomUUID();
        TenantContext.limpa();
        try (Connection c = dataSource.getConnection()) {
            executar(c, "delete from categoria where nome in ('A','B','invasora')");
            executar(c, "insert into usuario (id, nome, email, senha_hash) values ('"
                    + usuario + "', 'teste', '" + usuario + "@teste.local', 'x')");
            for (UUID conta : new UUID[]{contaA, contaB}) {
                executar(c, "insert into conta (id, nome, dono_id) values ('"
                        + conta + "', 'conta', '" + usuario + "')");
                executar(c, "insert into membro (conta_id, usuario_id, papel) values ('"
                        + conta + "', '" + usuario + "', 'DONO')");
            }
        }

        TenantContext.define(contaA);
        try (Connection c = dataSource.getConnection()) {
            inserirCategoria(c, contaA, "A");
        }
        TenantContext.define(contaB);
        try (Connection c = dataSource.getConnection()) {
            inserirCategoria(c, contaB, "B");
        }
    }

    private void inserirCategoria(Connection c, UUID conta, String nome) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "insert into categoria (id, conta_id, nome, cor, icone, escopo)"
                        + " values (?, ?, ?, '#000', 'tag', 'GASTO')")) {
            ps.setObject(1, UUID.randomUUID());
            ps.setObject(2, conta);
            ps.setString(3, nome);
            ps.executeUpdate();
        }
    }

    private int contar(Connection c, String tabela) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("select count(*) from " + tabela
                     + " where nome in ('A','B','invasora')")) {
            assertTrue(rs.next());
            return rs.getInt(1);
        }
    }

    private String primeiroNome(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(
                     "select nome from categoria where nome in ('A','B') limit 1")) {
            return rs.next() ? rs.getString(1) : null;
        }
    }

    private void executar(Connection c, String sql) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.execute(sql);
        }
    }
}
