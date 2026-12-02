package sistema_encomendas.encomenda.dto;

import java.math.BigDecimal;

/** Dados de saída de um item da encomenda. */
public record ItemEncomendaResponseDTO(
        Long id,
        Long produtoId,
        String produtoNome,
        Integer quantidade,
        BigDecimal precoUnitario,
        BigDecimal subtotal
) {
}
