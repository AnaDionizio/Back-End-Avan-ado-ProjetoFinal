package sistema_encomendas.pagamento.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import sistema_encomendas.pagamento.dto.PagamentoResponseDTO;
import sistema_encomendas.pagamento.entity.Pagamento;

@Component
public class PagamentoMapper {

    public PagamentoResponseDTO toResponse(Pagamento pagamento) {
        return new PagamentoResponseDTO(
                pagamento.getId(),
                pagamento.getValor(),
                pagamento.getFormaPagamento(),
                pagamento.getDataPagamento(),
                pagamento.getObservacao(),
                pagamento.getEncomenda().getId(),
                pagamento.getFuncionarioResponsavel().getId(),
                pagamento.getFuncionarioResponsavel().getNome());
    }

    public List<PagamentoResponseDTO> toResponseList(List<Pagamento> pagamentos) {
        return pagamentos.stream().map(this::toResponse).toList();
    }
}
