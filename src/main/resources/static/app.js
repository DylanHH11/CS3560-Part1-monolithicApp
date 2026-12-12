const byId = (id) => document.getElementById(id);
const requestId = byId("request-id");
const customerId = byId("customer-id");
const breakdown = byId("quote-breakdown");
const historyTable = byId("history-table");
const historyRows = byId("history-rows");
const money = new Intl.NumberFormat("en-US", { style: "currency", currency: "USD" });

function generateId() {
  requestId.value = globalThis.crypto?.randomUUID?.()
    ?? `quote-${Date.now().toString(36)}-${Math.random().toString(36).slice(2)}`;
}

function setStatus(element, message, error = false) {
  element.textContent = message;
  element.classList.toggle("error", error);
}

async function requestQuoteApi(url, options, status, render) {
  setStatus(status, "Loading…");
  let response;
  try {
    response = await fetch(url, options);
  } catch {
    setStatus(status, "Network error. The server could not be reached.", true);
    return;
  }
  let body;
  try {
    body = await response.json();
  } catch {
    setStatus(status, `HTTP ${response.status} · The response did not contain valid JSON.`, true);
    return;
  }
  if (!response.ok) {
    const message = body?.code && body?.message
      ? `${body.code} · ${body.message}`
      : "The server could not complete the request.";
    setStatus(status, `HTTP ${response.status} · ${message}`, true);
    return;
  }
  const detail = render(body);
  setStatus(status, `HTTP ${response.status}${detail ? ` · ${detail}` : ""}`);
}

function showQuote(quote) {
  const details = [
    ["Subtotal", money.format(quote.subtotal)],
    ["Discount", money.format(quote.discount)],
    ["Fees", money.format(quote.fees)],
    ["Tax", money.format(quote.tax)],
    ["Total", money.format(quote.total)],
    ["Weight", `${quote.weightKg} kg`],
    ["Quote ID", quote.quoteId],
    ["Request ID", quote.requestId],
    ["Customer ID", quote.customerId],
    ["Created (UTC)", quote.createdAt]
  ];
  for (const [label, value] of details) {
    const row = document.createElement("div");
    if (label === "Total") row.className = "total";
    const term = document.createElement("dt");
    term.textContent = label;
    const description = document.createElement("dd");
    description.textContent = value;
    row.append(term, description);
    breakdown.append(row);
  }
  breakdown.hidden = false;
}

function showHistory(quotes) {
  if (quotes.length === 0) return "No quotes for this customer.";
  for (const quote of quotes) {
    const row = historyRows.insertRow();
    for (const value of [quote.quoteId, quote.requestId, quote.createdAt, money.format(quote.total)]) {
      row.insertCell().textContent = value;
    }
  }
  historyTable.hidden = false;
}

byId("new-id").addEventListener("click", generateId);
byId("cart-form").addEventListener("submit", async (event) => {
  event.preventDefault();
  breakdown.hidden = true;
  breakdown.replaceChildren();
  const button = byId("generate-quote");
  button.disabled = true;

  const items = Array.from(document.querySelectorAll("[data-item]"))
    .filter((input) => input.value !== "" && input.valueAsNumber !== 0)
    .map((input) => ({ itemId: input.dataset.item, quantity: input.valueAsNumber }));
  const payload = {
    requestId: requestId.value,
    customerId: customerId.value,
    items,
    promoCode: byId("promo-code").value,
    giftWrap: byId("gift-wrap").checked,
    expressShipping: byId("express-shipping").checked
  };
  try {
    await requestQuoteApi("/api/carts/quotes", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload)
    }, byId("quote-status"), showQuote);
  } finally {
    button.disabled = false;
  }
});

byId("load-history").addEventListener("click", async (event) => {
  const button = event.currentTarget;
  historyTable.hidden = true;
  historyRows.replaceChildren();
  button.disabled = true;
  try {
    await requestQuoteApi(`/api/quotes?customerId=${encodeURIComponent(customerId.value)}`,
      {}, byId("history-status"), showHistory);
  } finally {
    button.disabled = false;
  }
});

generateId();
