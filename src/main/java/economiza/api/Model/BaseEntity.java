package economiza.api.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Transient;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.domain.Persistable;

import java.util.UUID;

/**
 * Id atribuido, nunca gerado pelo banco.
 *
 * O app e offline-first: o usuario lanca um gasto no mercado sem sinal e
 * o registro precisa de identidade NAQUELE momento. Com sequence, o id so
 * nasceria no servidor, e reenviar o mesmo lancamento duplicaria. Com UUID
 * vindo do cliente, o sync fica idempotente: mesmo id, mesmo registro.
 *
 * Por isso o Persistable: com id ja preenchido, o save() do Spring Data
 * assumiria update e dispararia um select antes de todo insert. O isNew()
 * resolve isso sem a ida extra ao banco.
 */
@MappedSuperclass
@Getter
@Setter
@EqualsAndHashCode(of = "id")
public abstract class BaseEntity implements Persistable<UUID> {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Transient
    private boolean novo = true;

    @Override
    public boolean isNew() {
        return novo;
    }

    @PostLoad
    @PostPersist
    void marcaComoSalvo() {
        this.novo = false;
    }
}
