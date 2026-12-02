package sistema_encomendas.historico.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import sistema_encomendas.historico.dto.HistoricoAlteracaoResponseDTO;
import sistema_encomendas.historico.entity.HistoricoAlteracao;

@Component
public class HistoricoAlteracaoMapper {

    public HistoricoAlteracaoResponseDTO toResponse(HistoricoAlteracao historico) {
        return new HistoricoAlteracaoResponseDTO(
                historico.getId(),
                historico.getCampoAlterado(),
                historico.getValorAnterior(),
                historico.getValorNovo(),
                historico.getMotivo(),
                historico.getDataAlteracao(),
                historico.isAlteracaoExcepcional(),
                historico.getEncomenda().getId(),
                historico.getFuncionarioResponsavel().getId(),
                historico.getFuncionarioResponsavel().getNome());
    }

    public List<HistoricoAlteracaoResponseDTO> toResponseList(List<HistoricoAlteracao> historicos) {
        return historicos.stream().map(this::toResponse).toList();
    }
}
