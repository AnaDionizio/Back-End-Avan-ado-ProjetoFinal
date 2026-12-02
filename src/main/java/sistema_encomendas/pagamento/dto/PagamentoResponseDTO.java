package sistema_encomendas.pagamento.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import sistema_encomendas.shared.enums.FormaPagamento;

/** Dados de saída de um pagamento. */
public record PagamentoResponseDTO(
        Long id,
        BigDecimal valor,
        FormaPagamento formaPagamento,
        LocalDateTime dataPagamento,
        String observacao,
        Long encomendaId,
        Long funcionarioId,
        String funcionarioNome
) {
}
