package sistema_encomendas.pagamento.dto;

import java.math.BigDecimal;
import java.util.List;

/** Situação financeira de uma encomenda: total, quanto já foi pago, quanto falta e os pagamentos. */
public record ResumoPagamentosResponseDTO(
        Long encomendaId,
        BigDecimal valorTotal,
        BigDecimal totalPago,
        BigDecimal saldoDevedor,
        boolean quitada,
        List<PagamentoResponseDTO> pagamentos
) {
}
