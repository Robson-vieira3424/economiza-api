package economiza.api.Model;

/** Onde a categoria aparece na hora de lancar. */
public enum EscopoCategoria {
    GASTO,
    RECEITA,
    AMBOS;

    public boolean vale(TipoMovimento tipo) {
        return this == AMBOS || name().equals(tipo.name());
    }
}
