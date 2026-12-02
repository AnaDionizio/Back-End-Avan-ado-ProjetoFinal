package sistema_encomendas.pagamento.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import sistema_encomendas.pagamento.entity.Pagamento;

@Repository
public interface PagamentoRepository extends JpaRepository<Pagamento, Long> {

    List<Pagamento> findByEncomendaIdOrderByDataPagamentoAscIdAsc(Long encomendaId);

    /** Soma de todos os pagamentos de uma encomenda (zero quando não há pagamentos). */
    @Query("select coalesce(sum(p.valor), 0) from Pagamento p where p.encomenda.id = :encomendaId")
    BigDecimal somarValoresPorEncomenda(@Param("encomendaId") Long encomendaId);
}
