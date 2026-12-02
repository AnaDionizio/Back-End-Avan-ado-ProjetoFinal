package sistema_encomendas.historico.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sistema_encomendas.encomenda.entity.Encomenda;
import sistema_encomendas.encomenda.repository.EncomendaRepository;
import sistema_encomendas.funcionario.entity.Funcionario;
import sistema_encomendas.historico.dto.HistoricoAlteracaoResponseDTO;
import sistema_encomendas.historico.entity.HistoricoAlteracao;
import sistema_encomendas.historico.mapper.HistoricoAlteracaoMapper;
import sistema_encomendas.historico.repository.HistoricoAlteracaoRepository;
import sistema_encomendas.shared.exception.RecursoNaoEncontradoException;

/**
 * Registra e consulta o histórico de alterações das encomendas.
 * Os registros são criados apenas pelo EncomendaService e nunca são editados.
 */
@Service
public class HistoricoAlteracaoService {

    private final HistoricoAlteracaoRepository repository;
    private final HistoricoAlteracaoMapper mapper;
    // Usa o repository (e não o EncomendaService) para evitar dependência circular entre os services.
    private final EncomendaRepository encomendaRepository;

    public HistoricoAlteracaoService(HistoricoAlteracaoRepository repository,
                                     HistoricoAlteracaoMapper mapper,
                                     EncomendaRepository encomendaRepository) {
        this.repository = repository;
        this.mapper = mapper;
        this.encomendaRepository = encomendaRepository;
    }

    @Transactional
    public HistoricoAlteracao registrar(String campoAlterado,
                                        String valorAnterior,
                                        String valorNovo,
                                        String motivo,
                                        boolean alteracaoExcepcional,
                                        Encomenda encomenda,
                                        Funcionario funcionario) {
        HistoricoAlteracao historico = new HistoricoAlteracao(
                campoAlterado, valorAnterior, valorNovo, motivo,
                alteracaoExcepcional, encomenda, funcionario);
        return repository.save(historico);
    }

    @Transactional(readOnly = true)
    public List<HistoricoAlteracaoResponseDTO> listarPorEncomenda(Long encomendaId) {
        if (!encomendaRepository.existsById(encomendaId)) {
            throw new RecursoNaoEncontradoException("Encomenda não encontrada: id " + encomendaId);
        }
        return mapper.toResponseList(repository.findByEncomendaIdOrderByDataAlteracaoAscIdAsc(encomendaId));
    }
}
