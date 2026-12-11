package economiza.api.Repository;

import economiza.api.Model.Caixinha;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CaixinhaRepository extends JpaRepository<Caixinha, UUID> {

    List<Caixinha> findByRemovidoEmIsNullOrderByOrdemAsc();

    Optional<Caixinha> findByIdAndRemovidoEmIsNull(UUID id);
}
