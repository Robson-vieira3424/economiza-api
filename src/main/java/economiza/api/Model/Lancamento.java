package economiza.api.Model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "lancamento")
@Getter
@Setter
@NoArgsConstructor
public class Lancamento extends RegistroDeConta {

    @Column(name = "categoria_id", nullable = false)
    private UUID categoriaId;

    @Column(name = "recorrente_id")
    private UUID recorrenteId;

    @Column(nullable = false)
    private LocalDate data;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoMovimento tipo;

    private String descricao;

    /** Quem lancou. Importa quando a conta tem mais de um membro. */
    @Column(name = "criado_por", nullable = false)
    private UUID criadoPor;

    /**
     * Marca que o usuario editou esta ocorrencia: mexer na regra do
     * recorrente nao sobrescreve o que foi ajustado na mao.
     */
    @Column(nullable = false)
    private boolean editado = false;
}
