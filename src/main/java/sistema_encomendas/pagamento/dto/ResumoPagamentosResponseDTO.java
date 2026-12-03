package sistema_encomendas.pagamento.dto;

import java.math.BigDecimal;
import java.util.List;

public record ResumoPagamentosResponseDTO(
        Long encomendaId,
        BigDecimal valorTotal,
        BigDecimal totalPago,
        BigDecimal saldoDevedor,
        boolean quitada,
        List<PagamentoResponseDTO> pagamentos
) {
}
