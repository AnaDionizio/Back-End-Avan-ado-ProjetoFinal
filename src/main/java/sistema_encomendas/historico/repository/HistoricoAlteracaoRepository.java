package sistema_encomendas.historico.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import sistema_encomendas.historico.entity.HistoricoAlteracao;

@Repository
public interface HistoricoAlteracaoRepository extends JpaRepository<HistoricoAlteracao, Long> {

    List<HistoricoAlteracao> findByEncomendaIdOrderByDataAlteracaoAscIdAsc(Long encomendaId);
}
