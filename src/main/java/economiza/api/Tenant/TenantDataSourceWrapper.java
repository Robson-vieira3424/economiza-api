package economiza.api.Tenant;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * Embrulha o DataSource da aplicacao no TenantAwareDataSource.
 *
 * Feito por BeanPostProcessor, e nao declarando o bean na mao, para nao
 * perder a autoconfiguracao do Hikari (pool, timeouts, tudo que vem do
 * application.properties). So o DataSource principal e embrulhado: o do
 * Flyway tem nome proprio e fica de fora, porque migration roda com o
 * dono do schema e nao deve ter tenant nenhum.
 */
@Component
public class TenantDataSourceWrapper implements BeanPostProcessor {

    @Override
    public Object postProcessAfterInitialization(Object bean, String nome) {
        if (bean instanceof DataSource ds && "dataSource".equals(nome)) {
            return new TenantAwareDataSource(ds);
        }
        return bean;
    }
}
