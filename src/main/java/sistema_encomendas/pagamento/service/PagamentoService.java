package sistema_encomendas.pagamento.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import sistema_encomendas.encomenda.entity.Encomenda;
import sistema_encomendas.encomenda.service.EncomendaService;
import sistema_encomendas.funcionario.entity.Funcionario;
import sistema_encomendas.funcionario.service.FuncionarioService;
import sistema_encomendas.pagamento.dto.PagamentoRequestDTO;
import sistema_encomendas.pagamento.dto.PagamentoResponseDTO;
import sistema_encomendas.pagamento.dto.ResumoPagamentosResponseDTO;
import sistema_encomendas.pagamento.entity.Pagamento;
import sistema_encomendas.pagamento.mapper.PagamentoMapper;
import sistema_encomendas.pagamento.repository.PagamentoRepository;
import sistema_encomendas.shared.enums.FormaPagamento;
import sistema_encomendas.shared.enums.StatusEncomenda;
import sistema_encomendas.shared.exception.RecursoNaoEncontradoException;
import sistema_encomendas.shared.exception.RegraDeNegocioException;

/**
 * Pagamentos de encomendas.
 * Regra principal: a soma dos pagamentos nunca pode passar do valor total da encomenda.
 */
@Service
public class PagamentoService {

    private final PagamentoRepository repository;
    private final PagamentoMapper mapper;
    private final EncomendaService encomendaService;
    private final FuncionarioService funcionarioService;

    public PagamentoService(PagamentoRepository repository,
                            PagamentoMapper mapper,
                            EncomendaService encomendaService,
                            FuncionarioService funcionarioService) {
        this.repository = repository;
        this.mapper = mapper;
        this.encomendaService = encomendaService;
        this.funcionarioService = funcionarioService;
    }

    @Transactional
    public PagamentoResponseDTO registrar(Long encomendaId, PagamentoRequestDTO dto) {
        Encomenda encomenda = encomendaService.obterEntidade(encomendaId);
        Funcionario funcionario = funcionarioService.obterEntidade(dto.funcionarioId());

        if (!funcionario.isAtivo()) {
            throw new RegraDeNegocioException("O funcionário informado está inativo");
        }
        if (encomenda.getStatus() == StatusEncomenda.CANCELADA) {
            throw new RegraDeNegocioException("Não é possível registrar pagamento para uma encomenda cancelada");
        }

        BigDecimal saldo = encomenda.calcularValorTotal().subtract(totalPago(encomendaId));
        if (saldo.signum() <= 0) {
            throw new RegraDeNegocioException(encomenda.getItens().isEmpty()
                    ? "A encomenda não tem itens: não há valor a pagar"
                    : "Esta encomenda já está quitada");
        }
        if (dto.valor().compareTo(saldo) > 0) {
            throw new RegraDeNegocioException(
                    "O valor informado (" + dto.valor() + ") é maior que o saldo devedor (" + saldo + ")");
        }

        // A entidade valida valor positivo e bloqueia encomenda cancelada.
        Pagamento pagamento = new Pagamento(dto.valor(), dto.formaPagamento(), dto.observacao(),
                encomenda, funcionario);
        return mapper.toResponse(repository.save(pagamento));
    }

    @Transactional(readOnly = true)
    public ResumoPagamentosResponseDTO resumoDaEncomenda(Long encomendaId) {
        Encomenda encomenda = encomendaService.obterEntidade(encomendaId);
        BigDecimal valorTotal = encomenda.calcularValorTotal();
        BigDecimal pago = totalPago(encomendaId);
        BigDecimal saldo = valorTotal.subtract(pago);

        return new ResumoPagamentosResponseDTO(
                encomendaId,
                valorTotal,
                pago,
                saldo,
                valorTotal.signum() > 0 && saldo.signum() <= 0,
                mapper.toResponseList(repository.findByEncomendaIdOrderByDataPagamentoAscIdAsc(encomendaId)));
    }

    @Transactional(readOnly = true)
    public PagamentoResponseDTO buscarPorId(Long id) {
        return mapper.toResponse(obterEntidade(id));
    }

    /** Corrige o valor de um pagamento, sem deixar o total pago passar do valor da encomenda. */
    @Transactional
    public PagamentoResponseDTO alterarValor(Long id, BigDecimal novoValor) {
        Pagamento pagamento = obterEntidade(id);
        Encomenda encomenda = pagamento.getEncomenda();
        garantirEncomendaNaoCancelada(encomenda);

        BigDecimal pagoSemEste = totalPago(encomenda.getId()).subtract(pagamento.getValor());
        BigDecimal limite = encomenda.calcularValorTotal().subtract(pagoSemEste);
        if (novoValor.compareTo(limite) > 0) {
            throw new RegraDeNegocioException(
                    "O novo valor (" + novoValor + ") faria o total pago passar do valor da encomenda; "
                            + "o máximo permitido para este pagamento é " + limite);
        }

        pagamento.alterarValor(novoValor);
        return mapper.toResponse(pagamento);
    }

    @Transactional
    public PagamentoResponseDTO alterarFormaPagamento(Long id, FormaPagamento novaForma) {
        Pagamento pagamento = obterEntidade(id);
        garantirEncomendaNaoCancelada(pagamento.getEncomenda());
        pagamento.alterarFormaPagamento(novaForma);
        return mapper.toResponse(pagamento);
    }

    @Transactional
    public PagamentoResponseDTO atualizarObservacao(Long id, String novaObservacao) {
        Pagamento pagamento = obterEntidade(id);
        pagamento.atualizarObservacao(novaObservacao);
        return mapper.toResponse(pagamento);
    }

    @Transactional(readOnly = true)
    public Pagamento obterEntidade(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Pagamento não encontrado: id " + id));
    }

    private BigDecimal totalPago(Long encomendaId) {
        return repository.somarValoresPorEncomenda(encomendaId);
    }

    private void garantirEncomendaNaoCancelada(Encomenda encomenda) {
        if (encomenda.getStatus() == StatusEncomenda.CANCELADA) {
            throw new RegraDeNegocioException("Pagamentos de encomenda cancelada não podem ser alterados");
        }
    }
}
