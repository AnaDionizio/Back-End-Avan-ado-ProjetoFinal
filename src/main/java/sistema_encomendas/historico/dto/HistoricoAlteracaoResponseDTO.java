package sistema_encomendas.historico.dto;

import java.time.LocalDateTime;

/** Dados de saída de um registro do histórico de alterações. */
public record HistoricoAlteracaoResponseDTO(
        Long id,
        String campoAlterado,
        String valorAnterior,
        String valorNovo,
        String motivo,
        LocalDateTime dataAlteracao,
        boolean alteracaoExcepcional,
        Long encomendaId,
        Long funcionarioId,
        String funcionarioNome
) {
}
