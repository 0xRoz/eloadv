"use strict";

const byId = (id) => document.getElementById(id);
const page = {
  overview: ["Visão geral", "Cadastre canais fictícios e acompanhe verificações e solicitações."],
  channels: ["Canais", "Cadastre, autorize e suspenda canais fictícios para consultar pelo Check."],
  pairing: ["Pareamento", "Vincule os perfis de teste antes de abrir uma solicitação Auth."],
  auth: ["Solicitações Auth", "Acompanhe pedidos de confirmação de um canal específico."],
  check: ["Consultar Check", "Consulte a situação de um número fictício pela OAB e UF de teste."],
};
const channelLabels = {
  pending: ["Aguardando controle", "wait"],
  observed: ["Controle simulado", "wait"],
  authorized: ["Autorizado", "good"],
  suspended: ["Suspenso", "stop"],
};
const pairingLabels = {
  unpaired: ["Sem vínculo", ""],
  invited: ["Convite disponível", "wait"],
  awaiting_approval: ["Aguardando aprovação", "wait"],
  paired: ["Pareado", "good"],
  suspended: ["Vínculo suspenso", "stop"],
};
const authLabels = {
  pending: ["Pendente", "wait"],
  confirmed: ["Confirmado", "good"],
  rejected: ["Rejeitado", "stop"],
  expired: ["Expirado", ""],
  inconclusive: ["Inconclusivo", ""],
};
const checkLabels = {
  authorized: ["Canal autorizado", "O canal consta no registro vigente da demonstração."],
  unconfirmed: ["Canal não confirmado", "O registro consultado não confirma este canal."],
  unavailable: ["Não foi possível verificar", "Confira o formato dos dados fictícios ou tente novamente mais tarde."],
};
const dateFormat = new Intl.DateTimeFormat("pt-BR", { dateStyle: "short", timeStyle: "short" });

let demo = null;
let currentView = "overview";
let busy = false;

function element(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined) node.textContent = text;
  return node;
}

function button(label, kind) {
  const node = element("button", kind ? "button " + kind : "button", label);
  node.type = "button";
  return node;
}

function actionButton(label, action, message, kind) {
  const node = button(label, kind);
  node.addEventListener("click", () => applyAction(action, message, node));
  return node;
}

function tag(label) {
  return element("span", ("tag " + label[1]).trim(), label[0]);
}

function formattedDate(seconds) {
  return dateFormat.format(new Date(seconds * 1000));
}

function fieldPair(label, value) {
  const pair = element("div");
  pair.append(element("dt", null, label), element("dd", null, value));
  return pair;
}

function notice(text, tone = "") {
  const node = byId("notice");
  node.hidden = !text;
  node.className = tone ? "notice " + tone : "notice";
  node.textContent = text;
}

function openView(view, focus = false) {
  if (view === "channels" && demo?.role !== "lawyer") view = "overview";
  if (!demo && view !== "check") view = "overview";
  currentView = view;
  const [title, description] = page[view];
  byId("page-title").textContent = title;
  byId("page-description").textContent = view === "overview" && demo?.role === "client"
    ? "Consulte um canal, aceite um convite e acompanhe suas solicitações de teste."
    : description;
  document.querySelectorAll(".screen").forEach((screen) => {
    screen.hidden = screen.id !== view;
  });
  document.querySelectorAll(".nav-link").forEach((link) => {
    if (link.dataset.view === view) link.setAttribute("aria-current", "page");
    else link.removeAttribute("aria-current");
  });
  if (focus) byId("page-title").focus();
}

async function loadSnapshot(path, options) {
  const response = await fetch(path, options);
  const body = await response.json();
  if (!response.ok) {
    throw new Error(body.error?.message || "Não foi possível carregar a demonstração.");
  }
  return body;
}

function explainError(error) {
  return error instanceof TypeError ? "A conexão com o servidor foi interrompida. Tente novamente." : error.message;
}

async function refresh(trigger) {
  if (busy) return;
  busy = true;
  if (trigger) trigger.disabled = true;
  notice("");
  try {
    demo = await loadSnapshot("/api/v1/demo");
    render();
    if (trigger) notice("Cenário atualizado.");
  } catch (error) {
    if (!demo) {
      const retry = button("Tentar novamente", "secondary");
      retry.addEventListener("click", () => refresh());
      byId("summary").replaceChildren(retry);
    }
    notice(explainError(error), "error");
  } finally {
    busy = false;
    if (trigger) trigger.disabled = false;
  }
}

async function applyAction(action, message, trigger) {
  if (busy || !demo) return;
  busy = true;
  if (trigger) trigger.disabled = true;
  notice("");
  try {
    demo = await loadSnapshot("/api/v1/demo/actions", {
      method: "POST",
      headers: { "Content-Type": "application/json", "X-Eloadv-CSRF": demo.csrf },
      body: JSON.stringify(action),
    });
  } catch (error) {
    notice(explainError(error), "error");
    return;
  } finally {
    busy = false;
    if (trigger) trigger.disabled = false;
  }
  if (action.action === "reset") currentView = "overview";
  if (["authorize_channel", "suspend_channel", "suspend_all_channels", "reset"].includes(action.action)) {
    byId("check-result").replaceChildren(element("p", null, "O Check indica se o canal consta no registro fictício vigente."));
  }
  render();
  if (trigger && !trigger.isConnected) byId("page-title").focus({ preventScroll: true });
  if (message) notice(message);
}

function render() {
  const lawyer = demo.role === "lawyer";
  document.querySelectorAll("[data-role]").forEach((control) => {
    control.disabled = false;
    control.setAttribute("aria-pressed", String(control.dataset.role === demo.role));
  });
  document.querySelector(".nav-link[data-view='channels']").hidden = !lawyer;
  byId("reset-demo").disabled = false;
  renderOverview(lawyer);
  if (lawyer) renderChannels();
  else {
    byId("channel-list").replaceChildren();
    byId("registration").textContent = "";
  }
  renderPairing(lawyer);
  renderAuth(lawyer);
  openView(currentView);
}

function renderOverview(lawyer) {
  const pairedStatus = lawyer ? demo.pairing.status : demo.pairing;
  const pending = demo.requests.filter((request) => request.status === "pending").length;
  const metrics = [
    ["Pareamento", pairingLabels[pairedStatus][0]],
    ["Solicitações pendentes", pending],
  ];
  if (lawyer) {
    const authorized = demo.channels.filter((channel) => channel.status === "authorized");
    metrics.unshift(["Canais autorizados", authorized.length]);
  }
  const cards = metrics.map(([label, value]) => {
    const card = element("article", "summary-card");
    const list = element("dl");
    list.append(element("dt", null, label), element("dd", null, value));
    card.append(list);
    return card;
  });
  byId("summary").replaceChildren(...cards);

  const next = byId("next-pairing");
  if (pairedStatus === "paired") {
    byId("next-title").textContent = "Teste o Auth";
    byId("next-description").textContent = lawyer
      ? "Abra o perfil Cliente para solicitar Auth e volte ao perfil Advogado para responder."
      : "Solicite uma confirmação do canal e acompanhe a decisão do perfil Advogado.";
    next.textContent = "Abrir solicitações Auth";
    next.dataset.view = "auth";
  } else {
    byId("next-title").textContent = "Teste o pareamento";
    byId("next-description").textContent = "Gere um convite no perfil Advogado e aceite o código no perfil Cliente.";
    next.textContent = "Abrir pareamento";
    next.dataset.view = "pairing";
  }
}

function record(title, label) {
  const node = element("div", "record");
  const heading = element("div", "record-header");
  heading.append(element("h3", null, title), tag(label));
  node.append(heading);
  return node;
}

function renderChannels() {
  byId("registration").textContent = "OAB de teste " + demo.registration + " / " + demo.region;
  const cards = demo.channels.map((channel) => {
    const card = record(channel.number, channelLabels[channel.status]);
    const actions = element("div", "actions");
    const channel_id = channel.id;
    if (channel.status === "pending" || channel.status === "suspended") {
      actions.append(actionButton("Simular controle", { action: "observe_channel", channel_id }, "Controle do canal simulado."));
    }
    if (channel.status === "observed") {
      actions.append(actionButton("Autorizar canal", { action: "authorize_channel", channel_id }, "Canal fictício autorizado."));
    }
    if (channel.status !== "suspended") {
      actions.append(actionButton("Suspender", { action: "suspend_channel", channel_id }, "Canal suspenso.", "danger"));
    }
    card.append(actions);
    return card;
  });
  byId("channel-list").replaceChildren(...cards);
  byId("suspend-all").disabled = demo.channels.every((channel) => channel.status === "suspended");
}

function renderPairing(lawyer) {
  const state = lawyer ? demo.pairing.status : demo.pairing;
  const panel = byId("pairing-card");
  const heading = element("div", "section-heading");
  heading.append(element("h2", null, "Vínculo de teste"), tag(pairingLabels[state]));
  panel.replaceChildren(heading);

  if (state === "paired") {
    panel.append(element("p", null, "O cliente está habilitado a solicitar Auth neste cenário."));
    if (lawyer) panel.append(actionButton("Suspender vínculo", { action: "suspend_pairing" }, "Vínculo suspenso.", "danger"));
    return;
  }
  if (state === "awaiting_approval") {
    panel.append(element("p", null, "O convite foi aceito. O advogado precisa confirmar o vínculo."));
    if (lawyer) {
      const actions = element("div", "actions");
      actions.append(
        actionButton("Aprovar vínculo", { action: "approve_pairing" }, "Cliente pareado no cenário."),
        actionButton("Suspender vínculo", { action: "suspend_pairing" }, "Vínculo suspenso.", "danger"),
      );
      panel.append(actions);
    }
    return;
  }
  if (!lawyer) {
    const form = byId("invite-form").content.firstElementChild.cloneNode(true);
    form.addEventListener("submit", (event) => {
      event.preventDefault();
      const code = new FormData(form).get("code");
      applyAction({ action: "redeem_invite", code }, "Convite aceito. Volte ao perfil Advogado para aprovar o vínculo.", event.submitter);
    });
    panel.append(element("p", null, "Cole o código gerado no perfil Advogado neste navegador."), form);
    return;
  }
  if (demo.pairing.invitation) {
    const { code, expires_at } = demo.pairing.invitation;
    const copy = button("Copiar código", "secondary");
    copy.addEventListener("click", async () => {
      try {
        await navigator.clipboard.writeText(code);
        notice("Código copiado.");
      } catch {
        notice("Selecione e copie o código exibido.");
      }
    });
    panel.append(
      element("p", null, "Copie o código e aceite o convite no perfil Cliente. Válido até " + formattedDate(expires_at) + "."),
      element("output", "invite-code", code),
      copy,
    );
  } else {
    panel.append(element("p", null, "Gere um código de uso único para iniciar o pareamento de teste."));
  }
  panel.append(actionButton(
    demo.pairing.invitation ? "Gerar novo convite" : "Gerar convite",
    { action: "create_invite" },
    "Convite de teste criado.",
  ));
}

function renderAuth(lawyer) {
  byId("client-auth-form").hidden = lawyer || demo.pairing !== "paired";
  byId("auth-list-title").textContent = lawyer ? "Solicitações recebidas" : "Minhas solicitações";
  const list = byId("auth-list");
  list.replaceChildren();
  if (!lawyer && demo.pairing !== "paired") {
    list.append(element("p", "empty", "Conclua o pareamento para abrir uma nova solicitação."));
  } else if (!demo.requests.length) {
    list.append(element("p", "empty", lawyer
      ? "Quando um cliente pareado solicitar Auth, o pedido aparecerá aqui."
      : "As solicitações que você enviar aparecerão aqui."));
  }
  list.append(...demo.requests.map((request) => renderRequest(request, lawyer)));
}

function renderRequest(request, lawyer) {
  const card = record(lawyer ? request.number : "Solicitação " + request.id, authLabels[request.status]);
  card.append(element("p", null, "Enviada em " + formattedDate(request.created_at)));
  if (request.status === "pending") {
    card.append(element("p", null, "Expira em " + formattedDate(request.expires_at)));
    if (lawyer) addRequestActions(card, request);
  }
  if (!lawyer && request.footprint) {
    const { number, platform, approved_at, valid_until } = request.footprint;
    const details = element("dl", "footprint");
    details.append(
      fieldPair("Canal", number),
      fieldPair("Plataforma", platform + " simulado"),
      fieldPair("Confirmação", formattedDate(approved_at)),
      fieldPair("Validade", formattedDate(valid_until)),
    );
    card.append(details);
  }
  return card;
}

function addRequestActions(card, request) {
  const request_id = request.id;
  const actions = element("div", "actions");
  if (request.channel_observed) {
    card.append(element("p", null, "A origem simulada corresponde ao canal consultado."));
    actions.append(actionButton("Aprovar Auth", { action: "decide_auth", request_id, decision: "approve" }, "Auth confirmado na demo."));
  } else {
    const channels = demo.channels.filter((channel) => channel.status === "authorized");
    if (channels.length) {
      const form = element("form", "stack");
      const select = element("select");
      select.id = "source-" + request_id;
      select.required = true;
      const label = element("label", null, "Origem da mensagem simulada");
      label.htmlFor = select.id;
      const placeholder = element("option", null, "Selecione um canal autorizado");
      placeholder.value = "";
      select.append(placeholder);
      for (const channel of channels) {
        const option = element("option", null, channel.number);
        option.value = channel.id;
        select.append(option);
      }
      const submit = button("Simular mensagem", "secondary");
      submit.type = "submit";
      form.append(label, select, submit);
      form.addEventListener("submit", (event) => {
        event.preventDefault();
        applyAction({ action: "observe_auth", request_id, channel_id: Number(select.value) }, "Mensagem simulada processada.", event.submitter);
      });
      card.append(form);
    } else {
      card.append(element("p", null, "Autorize um canal para simular a origem da mensagem."));
    }
  }
  actions.append(actionButton("Recusar Auth", { action: "decide_auth", request_id, decision: "reject" }, "Solicitação recusada.", "danger"));
  card.append(actions);
}

function handleNumberForm(id, action, success) {
  byId(id).addEventListener("submit", (event) => {
    event.preventDefault();
    const number = new FormData(event.currentTarget).get("number");
    applyAction({ action, number }, success, event.submitter);
  });
}

byId("check-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  const output = byId("check-result");
  const submit = event.submitter;
  submit.disabled = true;
  output.replaceChildren(element("p", null, "Verificando…"));
  const fields = Object.fromEntries(new FormData(event.currentTarget));
  let result = "unavailable";
  try {
    const response = await fetch("/api/v1/check", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(fields),
    });
    const data = await response.json();
    if (Object.hasOwn(checkLabels, data.result)) result = data.result;
  } catch {
    result = "unavailable";
  } finally {
    submit.disabled = false;
  }
  const [label, details] = checkLabels[result];
  output.replaceChildren(element("h3", null, label), element("p", null, details));
});

document.addEventListener("click", (event) => {
  const viewControl = event.target.closest("[data-view]");
  if (viewControl) {
    event.preventDefault();
    notice("");
    openView(viewControl.dataset.view, true);
  }
  const roleControl = event.target.closest("[data-role]");
  if (roleControl && demo?.role !== roleControl.dataset.role) {
    applyAction({ action: "switch_role", role: roleControl.dataset.role }, "", roleControl);
  }
});

handleNumberForm("channel-form", "add_channel", "Canal cadastrado. Simule o controle para autorizar.");
handleNumberForm("auth-form", "request_auth", "Solicitação enviada ao perfil Advogado.");
byId("refresh-auth").addEventListener("click", (event) => refresh(event.currentTarget));
byId("reset-demo").addEventListener("click", (event) => {
  if (window.confirm("Reiniciar e apagar as alterações deste cenário de demonstração?")) {
    applyAction({ action: "reset" }, "Cenário reiniciado.", event.currentTarget);
  }
});
byId("suspend-all").addEventListener("click", (event) => {
  applyAction({ action: "suspend_all_channels" }, "Todos os canais do cenário foram suspensos.", event.currentTarget);
});
refresh();
