package economiza.api.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "categoria")
@Getter
@Setter
@NoArgsConstructor
public class Categoria extends RegistroDeConta {

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String cor;

    @Column(nullable = false)
    private String icone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EscopoCategoria escopo;

    /**
     * Categoria com lancamentos nunca e apagada — e arquivada, senao o
     * historico perde a referencia e todo relatorio antigo mente.
     */
    @Column(nullable = false)
    private boolean arquivada = false;

    @Column(nullable = false)
    private int ordem = 0;
}
