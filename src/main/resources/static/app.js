/* ==========================================================
   Sistema de Encomendas — interface (JavaScript puro)
   Conversa com a API do próprio Spring Boot (mesmo endereço),
   então não precisa de CORS nem de instalar nada.
   ========================================================== */

"use strict";

// ---------- Constantes do domínio ----------

const ETAPAS = ["REGISTRADA", "AGUARDANDO_PRODUCAO", "EM_PRODUCAO", "EM_FINALIZACAO", "PRONTA", "ENTREGUE"];

const STATUS = {
  REGISTRADA: { nome: "Registrada", cor: "var(--st-registrada)" },
  AGUARDANDO_PRODUCAO: { nome: "Aguardando produção", cor: "var(--st-aguardando)" },
  EM_PRODUCAO: { nome: "Em produção", cor: "var(--st-producao)" },
  EM_FINALIZACAO: { nome: "Em finalização", cor: "var(--st-finalizacao)" },
  PRONTA: { nome: "Pronta", cor: "var(--st-pronta)" },
  ENTREGUE: { nome: "Entregue", cor: "var(--st-entregue)" },
  CANCELADA: { nome: "Cancelada", cor: "var(--st-cancelada)" },
};

// Texto do botão que avança cada etapa
const PROXIMA_ACAO = {
  REGISTRADA: "Enviar para a fila de produção",
  AGUARDANDO_PRODUCAO: "Iniciar produção",
  EM_PRODUCAO: "Passar para finalização",
  EM_FINALIZACAO: "Marcar como pronta",
  PRONTA: "Registrar entrega",
};

const CANAIS = { WHATSAPP: "WhatsApp", INSTAGRAM: "Instagram", TELEFONE: "Telefone", PRESENCIAL: "Presencial" };
const FORMAS = { PIX: "Pix", DINHEIRO: "Dinheiro", CARTAO_CREDITO: "Cartão de crédito", CARTAO_DEBITO: "Cartão de débito", TRANSFERENCIA: "Transferência" };
const SETORES = { ATENDIMENTO: "Atendimento", PRODUCAO: "Produção", ADMINISTRACAO: "Administração" };
const CAMPOS_HISTORICO = { dataEntrega: "Data de entrega", observacoes: "Observações", autorizacaoExcepcional: "Autorização fora do prazo" };

// ---------- Utilidades ----------

const $ = (seletor, raiz = document) => raiz.querySelector(seletor);
const $$ = (seletor, raiz = document) => Array.from(raiz.querySelectorAll(seletor));

function esc(valor) {
  return String(valor ?? "")
      .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;").replace(/'/g, "&#39;");
}

const moeda = new Intl.NumberFormat("pt-BR", { style: "currency", currency: "BRL" });
const dinheiro = (v) => moeda.format(Number(v ?? 0));

/** "2026-12-20" -> Date local (sem fuso) */
function dataLocal(iso) {
  const [a, m, d] = String(iso).slice(0, 10).split("-").map(Number);
  return new Date(a, m - 1, d);
}
function hojeISO() {
  const h = new Date();
  return `${h.getFullYear()}-${String(h.getMonth() + 1).padStart(2, "0")}-${String(h.getDate()).padStart(2, "0")}`;
}
const dataCurta = (iso) => dataLocal(iso).toLocaleDateString("pt-BR", { day: "2-digit", month: "2-digit" });
const dataLonga = (iso) => dataLocal(iso).toLocaleDateString("pt-BR", { weekday: "short", day: "2-digit", month: "long" });
const dataHora = (iso) => new Date(iso).toLocaleString("pt-BR", { day: "2-digit", month: "2-digit", hour: "2-digit", minute: "2-digit" });

function diasAte(iso) {
  const hoje = dataLocal(hojeISO());
  return Math.round((dataLocal(iso) - hoje) / 86400000);
}
function textoPrazo(iso) {
  const d = diasAte(iso);
  if (d < 0) return { texto: `atrasada ${-d} dia${d === -1 ? "" : "s"}`, classe: "atrasada" };
  if (d === 0) return { texto: "entrega hoje", classe: "hoje" };
  if (d === 1) return { texto: "amanhã", classe: "" };
  return { texto: `em ${d} dias`, classe: "" };
}

function opcoes(mapa, selecionado) {
  return Object.entries(mapa)
      .map(([valor, nome]) => `<option value="${valor}" ${valor === selecionado ? "selected" : ""}>${esc(nome)}</option>`)
      .join("");
}

/** Lê um <form> como objeto; campos vazios viram null */
function lerForm(form) {
  const dados = {};
  new FormData(form).forEach((v, k) => { dados[k] = String(v).trim() === "" ? null : String(v).trim(); });
  return dados;
}

// ---------- Armazenamento local (só preferência do operador) ----------

const local = {
  ler(chave) { try { return localStorage.getItem(chave); } catch { return null; } },
  gravar(chave, valor) { try { localStorage.setItem(chave, valor); } catch { /* sem armazenamento: segue sem lembrar */ } },
};

// ---------- API ----------

class ErroApi extends Error {
  constructor(status, corpo) {
    super(corpo?.detail || `Erro ${status}`);
    this.status = status;
    this.erros = corpo?.erros || null;
  }
}

async function api(metodo, caminho, corpo) {
  let resposta;
  try {
    resposta = await fetch(caminho, {
      method: metodo,
      headers: corpo !== undefined ? { "Content-Type": "application/json" } : {},
      body: corpo !== undefined ? JSON.stringify(corpo) : undefined,
    });
  } catch {
    throw new ErroApi(0, { detail: "Não foi possível falar com o servidor. Confira se a aplicação está rodando." });
  }
  const texto = await resposta.text();
  const dados = texto ? JSON.parse(texto) : null;
  if (!resposta.ok) throw new ErroApi(resposta.status, dados);
  return dados;
}

// ---------- Avisos ----------

function avisar(mensagem, tipo = "ok") {
  const el = document.createElement("div");
  el.className = `aviso ${tipo === "erro" ? "erro" : ""}`;
  el.innerHTML = mensagem;
  $("#avisos").appendChild(el);
  setTimeout(() => el.remove(), tipo === "erro" ? 7000 : 3500);
}

function avisarErro(erro) {
  let html = esc(erro.message);
  if (erro.erros) {
    html += "<ul>" + Object.values(erro.erros).map((m) => `<li>${esc(m)}</li>`).join("") + "</ul>";
  }
  avisar(html, "erro");
}

/** Executa uma ação da API mostrando sucesso ou erro; devolve true se deu certo */
async function executar(acao, sucesso) {
  try {
    await acao();
    if (sucesso) avisar(esc(sucesso));
    return true;
  } catch (erro) {
    avisarErro(erro);
    return false;
  }
}

// ---------- Cache dos cadastros (para mostrar nomes no lugar de ids) ----------

const cache = { clientes: [], funcionarios: [], produtos: [], tipos: [] };

async function carregarCadastros() {
  const [clientes, funcionarios, produtos, tipos] = await Promise.all([
    api("GET", "/clientes"), api("GET", "/funcionarios"), api("GET", "/produtos"), api("GET", "/tipos-encomenda"),
  ]);
  Object.assign(cache, { clientes, funcionarios, produtos, tipos });
  montarOperador();
}

const nomeDe = (lista, id) => cache[lista].find((x) => x.id === id)?.nome ?? `#${id}`;

// ---------- Operador ("Atendendo como") ----------

function operadorId() {
  return Number($("#operador").value) || null;
}

function montarOperador() {
  const select = $("#operador");
  const ativos = cache.funcionarios.filter((f) => f.ativo);
  const salvo = Number(local.ler("operadorId"));
  const atual = ativos.some((f) => f.id === salvo) ? salvo : ativos[0]?.id;
  select.innerHTML = ativos.length
      ? ativos.map((f) => `<option value="${f.id}" ${f.id === atual ? "selected" : ""}>${esc(f.nome)}</option>`).join("")
      : `<option value="">Cadastre um funcionário</option>`;
}

function exigirOperador() {
  if (!operadorId()) {
    avisar("Escolha quem está atendendo (no menu lateral) ou cadastre um funcionário.", "erro");
    return false;
  }
  return true;
}

// ---------- Roteamento por hash ----------

const rotas = [
  [/^#\/encomendas\/nova$/, telaNovaEncomenda, "nova"],
  [/^#\/encomendas\/(\d+)$/, telaDetalhe, "encomendas"],
  [/^#\/clientes$/, (main) => telaCadastro(main, "clientes"), "clientes"],
  [/^#\/produtos$/, (main) => telaCadastro(main, "produtos"), "produtos"],
  [/^#\/tipos$/, (main) => telaCadastro(main, "tipos"), "tipos"],
  [/^#\/funcionarios$/, (main) => telaCadastro(main, "funcionarios"), "funcionarios"],
  [/^#\/encomendas$/, telaQuadro, "encomendas"],
];

async function navegar() {
  const hash = location.hash || "#/encomendas";
  const rota = rotas.find(([re]) => re.test(hash)) || rotas[rotas.length - 1];
  const [re, tela, menu] = rota;
  const parametros = hash.match(re)?.slice(1) ?? [];

  $$("nav a").forEach((a) => {
    if (a.dataset.rota === menu) a.setAttribute("aria-current", "page");
    else a.removeAttribute("aria-current");
  });

  const main = $("#conteudo");
  main.innerHTML = `<p class="carregando">Carregando…</p>`;
  try {
    await tela(main, ...parametros);
  } catch (erro) {
    main.innerHTML = `
      <div class="painel">
        <h2>Não foi possível carregar esta tela</h2>
        <p>${esc(erro.message)}</p>
        <button class="secundario" onclick="navegar()">Tentar de novo</button>
      </div>`;
  }
  main.focus({ preventScroll: true });
}

// ==========================================================
// Tela: quadro de produção
// ==========================================================

let mostrarCanceladas = local.ler("mostrarCanceladas") === "1";

async function telaQuadro(main) {
  const [encomendas] = await Promise.all([api("GET", "/encomendas"), carregarCadastros()]);
  const colunas = mostrarCanceladas ? [...ETAPAS, "CANCELADA"] : ETAPAS;
  const abertas = encomendas.filter((e) => !["ENTREGUE", "CANCELADA"].includes(e.status)).length;

  main.innerHTML = `
    <div class="cabecalho">
      <div>
        <h1>Quadro de produção</h1>
        <p>${abertas === 0 ? "Nenhuma encomenda em andamento." : `${abertas} encomenda${abertas === 1 ? "" : "s"} em andamento.`}</p>
      </div>
      <div class="quadro-filtros">
        <input type="search" id="busca" placeholder="Buscar por cliente ou nº" aria-label="Buscar encomenda">
        <label class="alternar"><input type="checkbox" id="ver-canceladas" ${mostrarCanceladas ? "checked" : ""}> Mostrar canceladas</label>
        <a class="botao primario" href="#/encomendas/nova">Nova encomenda</a>
      </div>
    </div>
    <div class="quadro" id="quadro"></div>`;

  const desenhar = (filtro = "") => {
    const termo = filtro.toLowerCase();
    const visiveis = encomendas.filter((e) =>
        !termo || String(e.id) === termo.replace("#", "") || nomeDe("clientes", e.clienteId).toLowerCase().includes(termo));

    $("#quadro").innerHTML = colunas.map((status) => {
      const daColuna = visiveis
          .filter((e) => e.status === status)
          .sort((a, b) => a.dataEntrega.localeCompare(b.dataEntrega));
      return `
        <section class="coluna" style="--cor-etapa:${STATUS[status].cor}" aria-label="${STATUS[status].nome}">
          <div class="coluna-titulo"><h2>${STATUS[status].nome}</h2><span class="contagem">${daColuna.length}</span></div>
          ${daColuna.length ? daColuna.map(comanda).join("") : `<p class="vazio">Nenhuma encomenda.</p>`}
        </section>`;
    }).join("");
  };

  desenhar();
  $("#busca").addEventListener("input", (ev) => desenhar(ev.target.value.trim()));
  $("#ver-canceladas").addEventListener("change", (ev) => {
    mostrarCanceladas = ev.target.checked;
    local.gravar("mostrarCanceladas", mostrarCanceladas ? "1" : "0");
    navegar();
  });
}

function comanda(e) {
  const finalizada = ["ENTREGUE", "CANCELADA"].includes(e.status);
  const prazo = textoPrazo(e.dataEntrega);
  const qtdItens = e.itens.reduce((soma, i) => soma + i.quantidade, 0);
  return `
    <a class="comanda" href="#/encomendas/${e.id}">
      <div class="comanda-topo">
        <span class="comanda-numero">#${e.id}</span>
        <span class="comanda-cliente">${esc(nomeDe("clientes", e.clienteId))}</span>
      </div>
      <div class="comanda-corpo">
        <div class="comanda-linha">
          <span>Entrega ${dataCurta(e.dataEntrega)}</span>
          ${finalizada ? "" : `<span class="prazo ${prazo.classe}">${prazo.texto}</span>`}
        </div>
        <div class="comanda-linha">
          <span>${qtdItens} ${qtdItens === 1 ? "item" : "itens"}</span>
          <span class="comanda-total">${dinheiro(e.valorTotal)}</span>
        </div>
        <div class="comanda-canal">via ${CANAIS[e.canalAtendimento]}</div>
      </div>
    </a>`;
}

// ==========================================================
// Tela: nova encomenda
// ==========================================================

async function telaNovaEncomenda(main) {
  await carregarCadastros();
  const clientes = cache.clientes.filter((c) => c.ativo);
  const tipos = cache.tipos.filter((t) => t.ativo);
  const produtos = cache.produtos.filter((p) => p.ativo);
  const itens = []; // { produtoId, quantidade }

  const faltando = [
    !clientes.length && `<a href="#/clientes">um cliente</a>`,
    !tipos.length && `<a href="#/tipos">um tipo de encomenda</a>`,
    !produtos.length && `<a href="#/produtos">um produto</a>`,
  ].filter(Boolean);

  if (faltando.length) {
    main.innerHTML = `
      <div class="cabecalho"><h1>Nova encomenda</h1></div>
      <div class="painel"><p>Para registrar uma encomenda, cadastre antes ${faltando.join(", ")}.</p></div>`;
    return;
  }

  main.innerHTML = `
    <div class="cabecalho">
      <div><h1>Nova encomenda</h1><p>Fica registrada em nome de quem está atendendo.</p></div>
    </div>
    <form id="form-nova" class="nova" novalidate>
      <div class="painel">
        <h2>Pedido</h2>
        <div class="grade-form">
          <label class="campo inteiro"><span>Cliente</span>
            <select name="clienteId" required>${clientes.map((c) => `<option value="${c.id}">${esc(c.nome)} (${esc(c.telefone)})</option>`).join("")}</select>
          </label>
          <label class="campo"><span>Tipo de encomenda</span>
            <select name="tipoEncomendaId" required>${tipos.map((t) => `<option value="${t.id}">${esc(t.nome)} (alterações até ${t.prazoAlteracaoDias} dia${t.prazoAlteracaoDias === 1 ? "" : "s"} antes)</option>`).join("")}</select>
          </label>
          <label class="campo"><span>Canal de atendimento</span>
            <select name="canalAtendimento">${opcoes(CANAIS, "WHATSAPP")}</select>
          </label>
          <label class="campo"><span>Data de entrega</span>
            <input type="date" name="dataEntrega" min="${hojeISO()}" required>
          </label>
          <label class="campo inteiro"><span>Observações</span>
            <textarea name="observacoes" maxlength="500" placeholder="Sabor, decoração, restrições…"></textarea>
          </label>
        </div>
      </div>

      <div class="painel">
        <h2>Itens</h2>
        <table>
          <thead><tr><th>Produto</th><th class="num">Qtd.</th><th class="num">Subtotal</th><th></th></tr></thead>
          <tbody id="itens-novos"></tbody>
          <tfoot><tr><td colspan="2">Total</td><td class="num" id="total-novo">${dinheiro(0)}</td><td></td></tr></tfoot>
        </table>
        <div class="adicionar-item">
          <label class="campo"><span>Produto</span>
            <select id="novo-produto">${produtos.map((p) => `<option value="${p.id}">${esc(p.nome)} (${dinheiro(p.preco)})</option>`).join("")}</select>
          </label>
          <label class="campo"><span>Qtd.</span><input type="number" id="nova-qtd" min="1" value="1"></label>
          <button type="button" class="secundario" id="adicionar">Adicionar</button>
        </div>
        <div class="acoes-form" style="margin-top:20px">
          <button type="submit" class="primario">Registrar encomenda</button>
          <a class="botao secundario" href="#/encomendas">Voltar ao quadro</a>
        </div>
      </div>
    </form>`;

  const desenharItens = () => {
    let total = 0;
    $("#itens-novos").innerHTML = itens.length ? itens.map((item, i) => {
      const p = cache.produtos.find((x) => x.id === item.produtoId);
      const subtotal = Number(p.preco) * item.quantidade;
      total += subtotal;
      return `<tr><td>${esc(p.nome)}</td><td class="num">${item.quantidade}</td><td class="num">${dinheiro(subtotal)}</td>
        <td class="num"><button type="button" class="discreto" data-remover="${i}">Remover</button></td></tr>`;
    }).join("") : `<tr><td colspan="4" class="vazio">Nenhum item ainda. Os itens também podem ser adicionados depois.</td></tr>`;
    $("#total-novo").textContent = dinheiro(total);
  };
  desenharItens();

  $("#adicionar").addEventListener("click", () => {
    const produtoId = Number($("#novo-produto").value);
    const quantidade = Number($("#nova-qtd").value);
    if (!(quantidade >= 1)) { avisar("Informe uma quantidade maior que zero.", "erro"); return; }
    const existente = itens.find((i) => i.produtoId === produtoId);
    if (existente) existente.quantidade += quantidade; else itens.push({ produtoId, quantidade });
    $("#nova-qtd").value = 1;
    desenharItens();
  });

  $("#itens-novos").addEventListener("click", (ev) => {
    const i = ev.target.dataset.remover;
    if (i !== undefined) { itens.splice(Number(i), 1); desenharItens(); }
  });

  $("#form-nova").addEventListener("submit", async (ev) => {
    ev.preventDefault();
    if (!exigirOperador()) return;
    const d = lerForm(ev.target);
    try {
      const criada = await api("POST", "/encomendas", {
        dataEntrega: d.dataEntrega,
        observacoes: d.observacoes,
        canalAtendimento: d.canalAtendimento,
        clienteId: Number(d.clienteId),
        funcionarioId: operadorId(),
        tipoEncomendaId: Number(d.tipoEncomendaId),
        itens,
      });
      avisar(`Encomenda #${criada.id} registrada.`);
      location.hash = `#/encomendas/${criada.id}`;
    } catch (erro) {
      avisarErro(erro);
    }
  });
}

// ==========================================================
// Tela: detalhe da encomenda
// ==========================================================

async function telaDetalhe(main, id) {
  const [e, pagamentos, historico] = await Promise.all([
    api("GET", `/encomendas/${id}`),
    api("GET", `/encomendas/${id}/pagamentos`),
    api("GET", `/encomendas/${id}/historico`),
  ]);
  if (!cache.produtos.length || !cache.tipos.length) await carregarCadastros();

  const finalizada = ["ENTREGUE", "CANCELADA"].includes(e.status);
  const cancelada = e.status === "CANCELADA";
  const tipo = cache.tipos.find((t) => t.id === e.tipoEncomendaId);
  const prazoDias = tipo?.prazoAlteracaoDias ?? 0;
  const limite = new Date(dataLocal(e.dataEntrega).getTime() - prazoDias * 86400000);
  const limiteISO = `${limite.getFullYear()}-${String(limite.getMonth() + 1).padStart(2, "0")}-${String(limite.getDate()).padStart(2, "0")}`;
  const dentroDoPrazo = hojeISO() <= limiteISO;
  const indiceAtual = ETAPAS.indexOf(e.status);
  const proximo = ETAPAS[indiceAtual + 1];
  const produtosAtivos = cache.produtos.filter((p) => p.ativo);
  const percentual = Number(pagamentos.valorTotal) > 0
      ? Math.min(100, (Number(pagamentos.totalPago) / Number(pagamentos.valorTotal)) * 100) : 0;

  main.innerHTML = `
    <a class="voltar" href="#/encomendas">Voltar ao quadro</a>
    <div class="cabecalho">
      <div>
        <h1>Encomenda #${e.id}</h1>
        <p>${esc(nomeDe("clientes", e.clienteId))}, registrada em ${dataHora(e.dataRegistro)} por ${esc(nomeDe("funcionarios", e.funcionarioId))}</p>
      </div>
      <span class="selo ${cancelada ? "cancelada" : e.status === "ENTREGUE" ? "entregue" : ""}">${STATUS[e.status].nome}</span>
    </div>

    <div class="detalhe">
      <div>
        <section class="painel">
          <dl class="resumo-encomenda">
            <div><dt>Entrega</dt><dd>${dataLonga(e.dataEntrega)}</dd></div>
            <div><dt>Tipo</dt><dd>${esc(tipo?.nome ?? "—")}</dd></div>
            <div><dt>Canal</dt><dd>${CANAIS[e.canalAtendimento]}</dd></div>
            <div><dt>Total</dt><dd>${dinheiro(e.valorTotal)}</dd></div>
          </dl>
          ${e.observacoes ? `<p style="margin:14px 0 0">${esc(e.observacoes)}</p>` : ""}

          <ol class="etapas ${cancelada ? "cancelada" : ""}" aria-label="Etapas da encomenda">
            ${ETAPAS.map((s, i) => `<li class="${i < indiceAtual ? "feita" : i === indiceAtual ? "atual" : ""}">${STATUS[s].nome}</li>`).join("")}
          </ol>

          ${finalizada ? `<p class="vazio" style="margin:0">${cancelada ? "Encomenda cancelada. Não aceita mais alterações." : "Encomenda entregue."}</p>` : `
          <div class="acoes-status">
            <button class="primario" id="avancar">${PROXIMA_ACAO[e.status]}</button>
            <button class="perigo" id="cancelar">Cancelar encomenda</button>
          </div>`}
        </section>

        <section class="painel">
          <h2>Itens</h2>
          <table>
            <thead><tr><th>Produto</th><th class="num">Qtd.</th><th class="num">Preço</th><th class="num">Subtotal</th>${finalizada ? "" : "<th></th>"}</tr></thead>
            <tbody>
              ${e.itens.length ? e.itens.map((i) => `
                <tr>
                  <td>${esc(i.produtoNome)}</td>
                  <td class="num">${finalizada ? i.quantidade : `
                    <form class="qtd-editar" data-item="${i.id}">
                      <input type="number" min="1" name="quantidade" value="${i.quantidade}" aria-label="Quantidade de ${esc(i.produtoNome)}">
                      <button class="discreto" type="submit">Salvar</button>
                    </form>`}</td>
                  <td class="num">${dinheiro(i.precoUnitario)}</td>
                  <td class="num">${dinheiro(i.subtotal)}</td>
                  ${finalizada ? "" : `<td class="num"><button class="discreto" data-remover-item="${i.id}">Remover</button></td>`}
                </tr>`).join("") : `<tr><td colspan="5" class="vazio">Nenhum item.</td></tr>`}
            </tbody>
            <tfoot><tr><td colspan="3">Total</td><td class="num">${dinheiro(e.valorTotal)}</td>${finalizada ? "" : "<td></td>"}</tr></tfoot>
          </table>
          ${finalizada || !produtosAtivos.length ? "" : `
          <form class="adicionar-item" id="form-item">
            <label class="campo"><span>Produto</span>
              <select name="produtoId">${produtosAtivos.map((p) => `<option value="${p.id}">${esc(p.nome)} (${dinheiro(p.preco)})</option>`).join("")}</select>
            </label>
            <label class="campo"><span>Qtd.</span><input type="number" name="quantidade" min="1" value="1"></label>
            <button class="secundario" type="submit">Adicionar item</button>
          </form>`}
        </section>

        <section class="painel">
          <h2>Entrega e observações</h2>
          ${finalizada ? `<p class="vazio">Não é possível alterar uma encomenda ${cancelada ? "cancelada" : "entregue"}.</p>` : `
            <p style="margin-top:0">${dentroDoPrazo
      ? `Pode ser alterada até <strong>${dataLonga(limiteISO)}</strong> (${prazoDias} dia${prazoDias === 1 ? "" : "s"} antes da entrega).`
      : `O prazo para alterações terminou em <strong>${dataLonga(limiteISO)}</strong>. Para alterar, é preciso registrar uma autorização.`}</p>

            ${dentroDoPrazo ? "" : `
            <details class="formulario">
              <summary>Autorizar alteração fora do prazo</summary>
              <form id="form-autorizar" class="grade-form">
                <label class="campo inteiro"><span>Motivo da autorização</span>
                  <input name="motivo" required maxlength="500" placeholder="Ex.: liberado pela gerência">
                  <small>Vale para uma única alteração e fica no histórico.</small>
                </label>
                <div class="acoes-form inteiro"><button class="secundario" type="submit">Autorizar</button></div>
              </form>
            </details>`}

            <details class="formulario">
              <summary>Alterar entrega ou observações</summary>
              <form id="form-alterar" class="grade-form">
                <label class="campo"><span>Data de entrega</span>
                  <input type="date" name="dataEntrega" min="${hojeISO()}" value="${e.dataEntrega}" required>
                </label>
                <label class="campo inteiro"><span>Observações</span>
                  <textarea name="observacoes" maxlength="500">${esc(e.observacoes ?? "")}</textarea>
                </label>
                <label class="campo inteiro"><span>Motivo da alteração</span>
                  <input name="motivo" required maxlength="500" placeholder="Ex.: cliente pediu para adiar">
                </label>
                <div class="acoes-form inteiro"><button class="primario" type="submit">Salvar alteração</button></div>
              </form>
            </details>`}
        </section>
      </div>

      <div>
        <section class="painel">
          <div class="painel-topo">
            <h2>Pagamento</h2>
            ${pagamentos.quitada ? `<span class="selo quitada">Quitada</span>` : ""}
          </div>
          <div class="barra" role="img" aria-label="${Math.round(percentual)}% pago"><span style="width:${percentual}%"></span></div>
          <div class="numeros-pagamento">
            <span>Pago <strong>${dinheiro(pagamentos.totalPago)}</strong></span>
            <span>Falta <strong>${dinheiro(Math.max(0, Number(pagamentos.saldoDevedor)))}</strong></span>
          </div>

          <ul class="lista-simples">
            ${pagamentos.pagamentos.length ? pagamentos.pagamentos.map((p) => `
              <li>
                <span>${FORMAS[p.formaPagamento]}${p.observacao ? ` <span class="secundaria">(${esc(p.observacao)})</span>` : ""}<br>
                  <span class="secundaria">${dataHora(p.dataPagamento)}, ${esc(p.funcionarioNome)}</span></span>
                <strong>${dinheiro(p.valor)}</strong>
              </li>`).join("") : `<li class="vazio">Nenhum pagamento registrado.</li>`}
          </ul>

          ${cancelada || Number(pagamentos.saldoDevedor) <= 0 ? "" : `
          <details class="formulario" open>
            <summary>Registrar pagamento</summary>
            <form id="form-pagamento" class="grade-form">
              <label class="campo"><span>Valor</span>
                <input type="number" name="valor" step="0.01" min="0.01" max="${pagamentos.saldoDevedor}" value="${pagamentos.saldoDevedor}" required>
              </label>
              <label class="campo"><span>Forma</span><select name="formaPagamento">${opcoes(FORMAS, "PIX")}</select></label>
              <label class="campo inteiro"><span>Observação</span><input name="observacao" maxlength="255" placeholder="Ex.: sinal de 50%"></label>
              <div class="acoes-form inteiro"><button class="primario" type="submit">Registrar pagamento</button></div>
            </form>
          </details>`}
        </section>

        <section class="painel">
          <h2>Histórico de alterações</h2>
          ${historico.length ? `<ol class="historico">${historico.slice().reverse().map((h) => `
            <li>
              <div class="mudanca">${CAMPOS_HISTORICO[h.campoAlterado] ?? esc(h.campoAlterado)}
                ${h.alteracaoExcepcional && h.campoAlterado !== "autorizacaoExcepcional" ? `<span class="selo excepcional">fora do prazo</span>` : ""}</div>
              ${h.campoAlterado === "autorizacaoExcepcional" ? "" : `
              <div><span class="de">${esc(formatarValorHistorico(h.campoAlterado, h.valorAnterior))}</span>
                ${esc(formatarValorHistorico(h.campoAlterado, h.valorNovo))}</div>`}
              <div>Motivo: ${esc(h.motivo)}</div>
              <div class="quem">${dataHora(h.dataAlteracao)}, ${esc(h.funcionarioNome)}</div>
            </li>`).join("")}</ol>` : `<p class="vazio">Nenhuma alteração até agora.</p>`}
        </section>
      </div>
    </div>`;

  const recarregar = () => telaDetalhe(main, id).catch(avisarErro);

  // Status
  $("#avancar")?.addEventListener("click", async () => {
    if (await executar(() => api("PATCH", `/encomendas/${id}/status`, { status: proximo }), `Encomenda #${id}: ${STATUS[proximo].nome.toLowerCase()}.`)) recarregar();
  });
  $("#cancelar")?.addEventListener("click", async () => {
    if (!confirm(`Cancelar a encomenda #${id}? Essa ação não pode ser desfeita.`)) return;
    if (await executar(() => api("PATCH", `/encomendas/${id}/cancelar`), `Encomenda #${id} cancelada.`)) recarregar();
  });

  // Itens
  $$(".qtd-editar", main).forEach((form) => form.addEventListener("submit", async (ev) => {
    ev.preventDefault();
    const quantidade = Number(new FormData(form).get("quantidade"));
    if (await executar(() => api("PATCH", `/encomendas/${id}/itens/${form.dataset.item}`, { quantidade }), "Quantidade atualizada.")) recarregar();
  }));
  $$("[data-remover-item]", main).forEach((botao) => botao.addEventListener("click", async () => {
    if (await executar(() => api("DELETE", `/encomendas/${id}/itens/${botao.dataset.removerItem}`), "Item removido.")) recarregar();
  }));
  $("#form-item")?.addEventListener("submit", async (ev) => {
    ev.preventDefault();
    const d = lerForm(ev.target);
    if (await executar(() => api("POST", `/encomendas/${id}/itens`, { produtoId: Number(d.produtoId), quantidade: Number(d.quantidade) }), "Item adicionado.")) recarregar();
  });

  // Alteração e autorização
  $("#form-alterar")?.addEventListener("submit", async (ev) => {
    ev.preventDefault();
    if (!exigirOperador()) return;
    const d = lerForm(ev.target);
    const ok = await executar(() => api("PUT", `/encomendas/${id}`, {
      dataEntrega: d.dataEntrega, observacoes: d.observacoes, funcionarioId: operadorId(), motivo: d.motivo,
    }), "Alteração salva e registrada no histórico.");
    if (ok) recarregar();
  });
  $("#form-autorizar")?.addEventListener("submit", async (ev) => {
    ev.preventDefault();
    if (!exigirOperador()) return;
    const d = lerForm(ev.target);
    if (await executar(() => api("PATCH", `/encomendas/${id}/autorizar-alteracao`, { funcionarioId: operadorId(), motivo: d.motivo }),
        "Alteração autorizada. Agora a encomenda pode ser alterada uma vez.")) recarregar();
  });

  // Pagamento
  $("#form-pagamento")?.addEventListener("submit", async (ev) => {
    ev.preventDefault();
    if (!exigirOperador()) return;
    const d = lerForm(ev.target);
    if (await executar(() => api("POST", `/encomendas/${id}/pagamentos`, {
      valor: Number(d.valor), formaPagamento: d.formaPagamento, observacao: d.observacao, funcionarioId: operadorId(),
    }), "Pagamento registrado.")) recarregar();
  });
}

function formatarValorHistorico(campo, valor) {
  if (valor == null || valor === "") return "(vazio)";
  return campo === "dataEntrega" ? dataLocal(valor).toLocaleDateString("pt-BR") : valor;
}

// ==========================================================
// Telas de cadastro (clientes, produtos, tipos, funcionários)
// ==========================================================

const CADASTROS = {
  clientes: {
    titulo: "Clientes", singular: "cliente", caminho: "/clientes", cache: "clientes",
    reativar: "reativar",
    colunas: [["Nome", (c) => esc(c.nome)], ["Telefone", (c) => esc(c.telefone)], ["CPF", (c) => esc(c.cpf)], ["E-mail", (c) => esc(c.email ?? "")]],
    campos: [
      { nome: "nome", rotulo: "Nome", obrigatorio: true, inteiro: true },
      { nome: "telefone", rotulo: "Telefone", obrigatorio: true },
      { nome: "cpf", rotulo: "CPF", obrigatorio: true, ajuda: "11 números, sem pontos ou traço", padrao: "\\d{11}" },
      { nome: "email", rotulo: "E-mail", tipo: "email", inteiro: true },
      { nome: "endereco", rotulo: "Endereço", inteiro: true },
    ],
  },
  produtos: {
    titulo: "Produtos", singular: "produto", caminho: "/produtos", cache: "produtos",
    reativar: "reativar",
    colunas: [["Nome", (p) => esc(p.nome)], ["Descrição", (p) => esc(p.descricao ?? "")], ["Preço", (p) => dinheiro(p.preco), "num"]],
    campos: [
      { nome: "nome", rotulo: "Nome", obrigatorio: true, inteiro: true },
      { nome: "descricao", rotulo: "Descrição", inteiro: true },
      { nome: "preco", rotulo: "Preço (R$)", tipo: "number", passo: "0.01", min: "0", obrigatorio: true, numero: true,
        ajuda: "Mudar o preço não altera encomendas já registradas." },
    ],
  },
  tipos: {
    titulo: "Tipos de encomenda", singular: "tipo de encomenda", caminho: "/tipos-encomenda", cache: "tipos",
    reativar: "reativar",
    colunas: [["Nome", (t) => esc(t.nome)], ["Descrição", (t) => esc(t.descricao ?? "")], ["Prazo de alteração", (t) => `${t.prazoAlteracaoDias} dia${t.prazoAlteracaoDias === 1 ? "" : "s"} antes`]],
    campos: [
      { nome: "nome", rotulo: "Nome", obrigatorio: true, inteiro: true },
      { nome: "descricao", rotulo: "Descrição", inteiro: true },
      { nome: "prazoAlteracaoDias", rotulo: "Prazo de alteração (dias)", tipo: "number", min: "0", obrigatorio: true, numero: true,
        ajuda: "Até quantos dias antes da entrega o pedido pode ser alterado." },
    ],
  },
  funcionarios: {
    titulo: "Funcionários", singular: "funcionário", caminho: "/funcionarios", cache: "funcionarios",
    reativar: "ativar",
    colunas: [["Nome", (f) => esc(f.nome)], ["E-mail", (f) => esc(f.email)], ["Setor", (f) => SETORES[f.setor] ?? f.setor]],
    campos: [
      { nome: "nome", rotulo: "Nome", obrigatorio: true, inteiro: true },
      { nome: "email", rotulo: "E-mail", tipo: "email", obrigatorio: true, inteiro: true },
      { nome: "senha", rotulo: "Senha", tipo: "password", ajuda: "Mínimo de 6 caracteres. Obrigatória no cadastro; na edição, preencha só para trocar a senha." },
      { nome: "setor", rotulo: "Setor", opcoes: SETORES, obrigatorio: true },
    ],
  },
};

async function telaCadastro(main, chave, emEdicao = null) {
  const cfg = CADASTROS[chave];
  const lista = await api("GET", cfg.caminho);
  cache[cfg.cache] = lista;
  if (chave === "funcionarios") montarOperador();
  const item = emEdicao ? lista.find((x) => x.id === emEdicao) : null;

  main.innerHTML = `
    <div class="cabecalho">
      <div><h1>${cfg.titulo}</h1><p>${lista.filter((x) => x.ativo).length} ativo(s) de ${lista.length}.</p></div>
      <input type="search" id="filtro" placeholder="Filtrar por nome" aria-label="Filtrar ${cfg.titulo.toLowerCase()}" style="max-width:260px">
    </div>
    <div class="cadastro">
      <section class="painel">
        ${lista.length ? `
        <table>
          <thead><tr>${cfg.colunas.map(([n, , cls]) => `<th class="${cls ?? ""}">${n}</th>`).join("")}<th></th></tr></thead>
          <tbody id="linhas">
            ${lista.map((x) => `
              <tr class="${x.ativo ? "" : "inativo"}" data-nome="${esc(x.nome.toLowerCase())}">
                ${cfg.colunas.map(([, f, cls]) => `<td class="${cls ?? ""}">${f(x)}</td>`).join("")}
                <td><div class="acoes-linha">
                  ${x.ativo ? "" : `<span class="selo cancelada">Inativo</span>`}
                  <button class="discreto" data-editar="${x.id}">Editar</button>
                  <button class="discreto" data-alternar="${x.id}" data-ativo="${x.ativo}">${x.ativo ? "Desativar" : "Reativar"}</button>
                </div></td>
              </tr>`).join("")}
          </tbody>
        </table>` : `<p class="vazio">Nenhum ${cfg.singular} cadastrado. Use o formulário ao lado.</p>`}
      </section>

      <section class="painel">
        <h2>${item ? `Editar ${cfg.singular}` : `Novo ${cfg.singular}`}</h2>
        <form id="form-cadastro" class="grade-form">
          ${cfg.campos.map((c) => campoHtml(c, item)).join("")}
          <div class="acoes-form inteiro">
            <button class="primario" type="submit">${item ? "Salvar alterações" : `Cadastrar ${cfg.singular}`}</button>
            ${item ? `<button class="secundario" type="button" id="cancelar-edicao">Cancelar edição</button>` : ""}
          </div>
        </form>
      </section>
    </div>`;

  $("#filtro").addEventListener("input", (ev) => {
    const termo = ev.target.value.trim().toLowerCase();
    $$("#linhas tr").forEach((tr) => { tr.hidden = termo && !tr.dataset.nome.includes(termo); });
  });

  $$("[data-editar]", main).forEach((b) => b.addEventListener("click", () => telaCadastro(main, chave, Number(b.dataset.editar))));
  $("#cancelar-edicao")?.addEventListener("click", () => telaCadastro(main, chave));

  $$("[data-alternar]", main).forEach((b) => b.addEventListener("click", async () => {
    const ativo = b.dataset.ativo === "true";
    const acao = ativo ? "desativar" : cfg.reativar;
    if (await executar(() => api("PATCH", `${cfg.caminho}/${b.dataset.alternar}/${acao}`),
        ativo ? "Cadastro desativado." : "Cadastro reativado.")) telaCadastro(main, chave, emEdicao);
  }));

  $("#form-cadastro").addEventListener("submit", async (ev) => {
    ev.preventDefault();
    const d = lerForm(ev.target);
    cfg.campos.filter((c) => c.numero).forEach((c) => { if (d[c.nome] !== null) d[c.nome] = Number(d[c.nome]); });
    // Funcionário: a edição (PUT) não muda a senha; se ela foi preenchida, usa a rota própria de troca de senha
    const novaSenha = chave === "funcionarios" && item ? d.senha : null;
    if (novaSenha !== null && novaSenha.length < 6) { avisar("A senha deve ter pelo menos 6 caracteres.", "erro"); return; }
    const ok = await executar(async () => {
      if (!item) return api("POST", cfg.caminho, d);
      await api("PUT", `${cfg.caminho}/${item.id}`, d);
      if (novaSenha) await api("PATCH", `${cfg.caminho}/${item.id}/senha`, { novaSenha });
    }, item ? (novaSenha ? "Alterações e nova senha salvas." : "Alterações salvas.")
        : `${cfg.singular[0].toUpperCase()}${cfg.singular.slice(1)} cadastrado.`);
    if (ok) telaCadastro(main, chave);
  });
}

function campoHtml(c, item) {
  const valor = item && c.nome !== "senha" ? item[c.nome] ?? "" : "";
  const obrigatorio = c.obrigatorio || (c.nome === "senha" && !item);
  const controle = c.opcoes
      ? `<select name="${c.nome}" ${obrigatorio ? "required" : ""}>${opcoes(c.opcoes, valor || Object.keys(c.opcoes)[0])}</select>`
      : `<input name="${c.nome}" type="${c.tipo ?? "text"}" value="${esc(valor)}" ${obrigatorio ? "required" : ""}
        ${c.passo ? `step="${c.passo}"` : ""} ${c.min ? `min="${c.min}"` : ""} ${c.padrao ? `pattern="${c.padrao}"` : ""}>`;
  return `
    <label class="campo ${c.inteiro ? "inteiro" : ""}">
      <span>${c.rotulo}</span>
      ${controle}
      ${c.ajuda ? `<small>${c.ajuda}</small>` : ""}
    </label>`;
}

// ---------- Início ----------

$("#operador").addEventListener("change", (ev) => local.gravar("operadorId", ev.target.value));
window.addEventListener("hashchange", navegar);

(async function iniciar() {
  try {
    await carregarCadastros();
  } catch (erro) {
    avisarErro(erro);
  }
  navegar();
})();