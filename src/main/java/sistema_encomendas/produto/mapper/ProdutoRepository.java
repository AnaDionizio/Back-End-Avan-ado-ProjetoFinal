package sistema_encomendas.produto.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import sistema_encomendas.produto.entity.Produto;

@Repository
public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    List<Produto> findByAtivo(boolean ativo);

    List<Produto> findByNomeContainingIgnoreCase(String nome);
}
