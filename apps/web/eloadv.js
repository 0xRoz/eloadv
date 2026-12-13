"use strict";

const byId = (id) => document.getElementById(id);
const page = {
  overview: ["Início", "Veja seus números, convites e pedidos de teste."],
  channels: ["Meus números", "Cadastre ou suspenda seus números de atendimento no teste."],
  pairing: ["Convites", "O cliente aceita o convite e o advogado aprova."],
  auth: ["Confirmar conversa", "Peça uma confirmação ou responda a um pedido."],
  check: ["Conferir número", "Veja se o advogado autorizou esse número."],
};
const channelLabels = {
  pending: ["Falta confirmar", "wait"],
  observed: ["Confirmado no teste", "wait"],
  authorized: ["Autorizado", "good"],
  suspended: ["Suspenso", "stop"],
};
const pairingLabels = {
  unpaired: ["Sem convite", ""],
  invited: ["Convite pronto", "wait"],
  awaiting_approval: ["Falta aprovar", "wait"],
  paired: ["Cliente aprovado", "good"],
  suspended: ["Pedidos suspensos", "stop"],
};
const authLabels = {
  pending: ["Aguardando", "wait"],
  confirmed: ["Confirmado", "good"],
  rejected: ["Recusado", "stop"],
  expired: ["Prazo acabou", ""],
  inconclusive: ["Sem confirmação", ""],
};
const checkLabels = {
  authorized: ["Número autorizado", "O advogado cadastrou e autorizou esse número no teste."],
  unconfirmed: ["Número não confirmado", "Fale com o advogado por um número que você já conhece."],
  unavailable: ["Não foi possível conferir", "Confira os dados e tente de novo."],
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

function icon(name) {
  const namespace = "http://www.w3.org/2000/svg";
  const svg = document.createElementNS(namespace, "svg");
  const use = document.createElementNS(namespace, "use");
  svg.setAttribute("class", "icon");
  svg.setAttribute("aria-hidden", "true");
  use.setAttribute("href", "#icon-" + name);
  svg.append(use);
  return svg;
}

function featureIcon(name, extraClass = "") {
  const tile = element("span", ("feature-icon " + extraClass).trim());
  tile.append(icon(name));
  return tile;
}

function tag(label) {
  const [title, state] = label;
  const badge = element("span", ("tag " + state).trim());
  if (state === "good") badge.append(icon("check"));
  if (state === "wait") badge.append(icon("clock"));
  if (state === "stop") badge.append(icon("alert"));
  badge.append(document.createTextNode(title));
  return badge;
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
    ? "Confira um número, aceite um convite ou peça uma confirmação."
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
    throw new Error(body.error?.message || "Não foi possível abrir o teste.");
  }
  return body;
}

function explainError(error) {
  return error instanceof TypeError ? "A conexão caiu. Tente de novo." : error.message;
}

async function refresh(trigger) {
  if (busy) return;
  busy = true;
  if (trigger) trigger.disabled = true;
  notice("");
  try {
    demo = await loadSnapshot("/api/v1/demo");
    render();
    if (trigger) notice("Pedidos atualizados.");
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
    byId("check-result").replaceChildren(element("p", null, "Preencha os dados e toque em Conferir."));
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
    ["Convite", pairingLabels[pairedStatus][0]],
    ["Pedidos sem resposta", pending],
  ];
  if (lawyer) {
    const authorized = demo.channels.filter((channel) => channel.status === "authorized");
    metrics.unshift(["Números autorizados", authorized.length]);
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
    byId("next-title").textContent = "Confirme uma conversa";
    byId("next-description").textContent = lawyer
      ? "Use a opção Cliente para fazer um pedido. Volte a Advogado para responder."
      : "Peça uma confirmação e veja a resposta do advogado.";
    next.textContent = "Confirmar conversa";
    next.dataset.view = "auth";
  } else {
    byId("next-title").textContent = "Convide um cliente";
    byId("next-description").textContent = "Crie o convite como advogado. Depois, aceite o código como cliente.";
    next.textContent = "Abrir convites";
    next.dataset.view = "pairing";
  }
}

function record(title, label, symbol) {
  const node = element("div", "record");
  const header = element("div", "record-header");
  const heading = element("div", "record-heading");
  heading.append(featureIcon(symbol), element("h3", null, title));
  header.append(heading, tag(label));
  node.append(header);
  return node;
}

function renderChannels() {
  byId("registration").textContent = "OAB de teste " + demo.registration + " / " + demo.region;
  const cards = demo.channels.map((channel) => {
    const card = record(channel.number, channelLabels[channel.status], "message");
    const actions = element("div", "actions");
    const channel_id = channel.id;
    if (channel.status === "pending" || channel.status === "suspended") {
      actions.append(actionButton("Testar confirmação", { action: "observe_channel", channel_id }, "Número confirmado no teste."));
    }
    if (channel.status === "observed") {
      actions.append(actionButton("Autorizar número", { action: "authorize_channel", channel_id }, "Número autorizado no teste."));
    }
    if (channel.status !== "suspended") {
      actions.append(actionButton("Suspender", { action: "suspend_channel", channel_id }, "Número suspenso.", "danger"));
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
  heading.append(element("h2", null, "Convite de teste"), tag(pairingLabels[state]));
  panel.replaceChildren(heading);

  if (state === "paired") {
    panel.append(element("p", null, "O cliente já pode pedir uma confirmação."));
    if (lawyer) panel.append(actionButton("Suspender pedidos", { action: "suspend_pairing" }, "Pedidos suspensos.", "danger"));
    return;
  }
  if (state === "awaiting_approval") {
    panel.append(element("p", null, "O cliente aceitou o convite. Falta o advogado aprovar."));
    if (lawyer) {
      const actions = element("div", "actions");
      actions.append(
        actionButton("Aprovar cliente", { action: "approve_pairing" }, "Cliente aprovado no teste."),
        actionButton("Suspender pedidos", { action: "suspend_pairing" }, "Pedidos suspensos.", "danger"),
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
      applyAction({ action: "redeem_invite", code }, "Convite aceito. Use a opção Advogado para aprovar.", event.submitter);
    });
    panel.append(element("p", null, "Cole o código do convite que você criou como advogado."), form);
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
      element("p", null, "Copie o código e aceite o convite como cliente. Use até " + formattedDate(expires_at) + "."),
      element("output", "invite-code", code),
      copy,
    );
  } else {
    panel.append(element("p", null, "Crie um convite. O código pode ser usado uma vez."));
  }
  panel.append(actionButton(
    demo.pairing.invitation ? "Criar outro convite" : "Criar convite",
    { action: "create_invite" },
    "Convite de teste criado.",
  ));
}

function renderAuth(lawyer) {
  byId("client-auth-form").hidden = lawyer || demo.pairing !== "paired";
  byId("auth-list-title").textContent = lawyer ? "Pedidos recebidos" : "Meus pedidos";
  const list = byId("auth-list");
  list.replaceChildren();
  if (!lawyer && demo.pairing !== "paired") {
    list.append(element("p", "empty", "Aceite o convite e espere o advogado aprovar."));
  } else if (!demo.requests.length) {
    list.append(element("p", "empty", lawyer
      ? "Quando um cliente pedir confirmação, você verá o pedido aqui."
      : "Você ainda não fez um pedido."));
  }
  list.append(...demo.requests.map((request) => renderRequest(request, lawyer)));
}

function renderRequest(request, lawyer) {
  const card = record(lawyer ? request.number : "Pedido " + request.id, authLabels[request.status], "shield");
  card.append(element("p", null, "Pedido enviado em " + formattedDate(request.created_at)));
  if (request.status === "pending") {
    card.append(element("p", null, "Prazo para responder: " + formattedDate(request.expires_at)));
    if (lawyer) addRequestActions(card, request);
  }
  if (!lawyer && request.footprint) {
    const { number, platform, approved_at, valid_until } = request.footprint;
    const details = element("dl", "footprint");
    details.append(
      fieldPair("Número", number),
      fieldPair("Aplicativo", platform + " de teste"),
      fieldPair("Confirmada em", formattedDate(approved_at)),
      fieldPair("Vale até", formattedDate(valid_until)),
    );
    card.append(details);
  }
  return card;
}

function addRequestActions(card, request) {
  const request_id = request.id;
  const actions = element("div", "actions");
  if (request.channel_observed) {
    card.append(element("p", null, "O número do teste é o mesmo do pedido."));
    actions.append(actionButton("Confirmar conversa", { action: "decide_auth", request_id, decision: "approve" }, "Conversa confirmada no teste."));
  } else {
    const channels = demo.channels.filter((channel) => channel.status === "authorized");
    if (channels.length) {
      const form = element("form", "stack");
      const select = element("select");
      select.id = "source-" + request_id;
      select.required = true;
      const label = element("label", null, "Número que mandou a mensagem no teste");
      label.htmlFor = select.id;
      const placeholder = element("option", null, "Escolha um número autorizado");
      placeholder.value = "";
      select.append(placeholder);
      for (const channel of channels) {
        const option = element("option", null, channel.number);
        option.value = channel.id;
        select.append(option);
      }
      const submit = button("Testar número", "secondary");
      submit.type = "submit";
      form.append(label, select, submit);
      form.addEventListener("submit", (event) => {
        event.preventDefault();
        applyAction({ action: "observe_auth", request_id, channel_id: Number(select.value) }, "", event.submitter);
      });
      card.append(form);
    } else {
      card.append(element("p", null, "Autorize um número para continuar o teste."));
    }
  }
  actions.append(actionButton("Recusar pedido", { action: "decide_auth", request_id, decision: "reject" }, "Pedido recusado.", "danger"));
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
  output.replaceChildren(element("p", null, "Conferindo…"));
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
  const response = element("div", "check-response " + result);
  response.append(
    featureIcon(result === "authorized" ? "check" : "alert", "result-icon"),
    element("h3", null, label),
    element("p", null, details),
  );
  output.replaceChildren(response);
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

handleNumberForm("channel-form", "add_channel", "Número cadastrado. Confirme que ele é seu no teste.");
handleNumberForm("auth-form", "request_auth", "Pedido enviado ao advogado no teste.");
byId("refresh-auth").addEventListener("click", (event) => refresh(event.currentTarget));
byId("reset-demo").addEventListener("click", (event) => {
  if (window.confirm("Apagar as mudanças deste teste e começar de novo?")) {
    applyAction({ action: "reset" }, "Teste reiniciado.", event.currentTarget);
  }
});
byId("suspend-all").addEventListener("click", (event) => {
  applyAction({ action: "suspend_all_channels" }, "Todos os números do teste foram suspensos.", event.currentTarget);
});
function setUpTheme() {
  const toggle = byId("theme-toggle");
  const systemTheme = window.matchMedia("(prefers-color-scheme: dark)");
  let preference = null;
  try {
    const saved = window.localStorage.getItem("eloadv-theme");
    if (saved === "light" || saved === "dark") preference = saved;
  } catch {
    // The theme still works for this tab when storage is unavailable.
  }

  function applyTheme() {
    const theme = preference ?? (systemTheme.matches ? "dark" : "light");
    document.documentElement.dataset.theme = theme;
    toggle.setAttribute("aria-label", theme === "dark" ? "Ativar tema claro" : "Ativar tema escuro");
  }

  toggle.addEventListener("click", () => {
    preference = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
    try {
      window.localStorage.setItem("eloadv-theme", preference);
    } catch {
      // Keep the selection in this tab.
    }
    applyTheme();
  });
  systemTheme.addEventListener?.("change", applyTheme);
  applyTheme();
}

setUpTheme();
refresh();
