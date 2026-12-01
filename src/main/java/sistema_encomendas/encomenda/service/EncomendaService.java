package sistema_encomendas.encomenda.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sistema_encomendas.cliente.entity.Cliente;
import sistema_encomendas.cliente.service.ClienteService;
import sistema_encomendas.encomenda.dto.EncomendaRequestDTO;
import sistema_encomendas.encomenda.dto.EncomendaResponseDTO;
import sistema_encomendas.encomenda.entity.Encomenda;
import sistema_encomendas.encomenda.mapper.EncomendaMapper;
import sistema_encomendas.encomenda.repository.EncomendaRepository;
import sistema_encomendas.funcionario.entity.Funcionario;
import sistema_encomendas.funcionario.service.FuncionarioService;
import sistema_encomendas.shared.enums.StatusEncomenda;
import sistema_encomendas.shared.exception.RecursoNaoEncontradoException;
import sistema_encomendas.shared.exception.RegraDeNegocioException;
import sistema_encomendas.tipoencomenda.entity.TipoEncomenda;
import sistema_encomendas.tipoencomenda.service.TipoEncomendaService;

@Service
public class EncomendaService {

    private final EncomendaRepository repository;
    private final EncomendaMapper mapper;
    private final ClienteService clienteService;
    private final FuncionarioService funcionarioService;
    private final TipoEncomendaService tipoEncomendaService;

    public EncomendaService(EncomendaRepository repository,
                            EncomendaMapper mapper,
                            ClienteService clienteService,
                            FuncionarioService funcionarioService,
                            TipoEncomendaService tipoEncomendaService) {
        this.repository = repository;
        this.mapper = mapper;
        this.clienteService = clienteService;
        this.funcionarioService = funcionarioService;
        this.tipoEncomendaService = tipoEncomendaService;
    }

    @Transactional
    public EncomendaResponseDTO registrar(EncomendaRequestDTO dto) {
        Cliente cliente = clienteService.obterEntidade(dto.clienteId());
        Funcionario funcionario = funcionarioService.obterEntidade(dto.funcionarioId());
        TipoEncomenda tipo = tipoEncomendaService.obterEntidade(dto.tipoEncomendaId());

        if (!cliente.isAtivo()) {
            throw new RegraDeNegocioException("O cliente informado está inativo");
        }
        if (!funcionario.isAtivo()) {
            throw new RegraDeNegocioException("O funcionário informado está inativo");
        }
        if (!tipo.isAtivo()) {
            throw new RegraDeNegocioException("O tipo de encomenda informado está inativo");
        }

        // As regras de criação (ex.: data de entrega) ficam no construtor da entidade.
        Encomenda encomenda = new Encomenda(
                dto.dataEntrega(),
                dto.observacoes(),
                dto.canalAtendimento(),
                cliente,
                funcionario,
                tipo);

        return mapper.toResponse(repository.save(encomenda));
    }

    @Transactional(readOnly = true)
    public List<EncomendaResponseDTO> listarTodas() {
        return mapper.toResponseList(repository.findAll());
    }

    @Transactional(readOnly = true)
    public EncomendaResponseDTO buscarPorId(Long id) {
        return mapper.toResponse(obterEntidade(id));
    }

    @Transactional
    public EncomendaResponseDTO alterarStatus(Long id, StatusEncomenda novoStatus) {
        Encomenda encomenda = obterEntidade(id);
        encomenda.alterarStatus(novoStatus);
        return mapper.toResponse(encomenda);
    }

    @Transactional
    public EncomendaResponseDTO cancelar(Long id) {
        Encomenda encomenda = obterEntidade(id);
        encomenda.cancelar();
        return mapper.toResponse(encomenda);
    }

    /** Usado também por outros módulos (ex.: futuros PagamentoService e HistoricoService). */
    @Transactional(readOnly = true)
    public Encomenda obterEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Encomenda não encontrada: id " + id));
    }
}
