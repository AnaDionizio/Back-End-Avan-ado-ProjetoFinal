package sistema_encomendas.produto.dto;

import java.math.BigDecimal;

/** Dados de saída de um produto (a entidade nunca é exposta pela API). */
public record ProdutoResponseDTO(
        Long id,
        String nome,
        String descricao,
        BigDecimal preco,
        boolean ativo
) {
}
