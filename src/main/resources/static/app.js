
const $ = (id) => document.getElementById(id);

function toast(message, type = "success") {
  const t = $("toast");
  t.textContent = message;
  t.className = "toast " + type;
  clearTimeout(toast._timer);
  toast._timer = setTimeout(() => t.classList.add("hidden"), 4000);
}

function formToObject(form) {
  return Object.fromEntries(new FormData(form).entries());
}

async function api(url, options = {}) {
  const res = await fetch(url, {
    headers: { "Content-Type": "application/json" },
    ...options,
  });
  let body = null;
  try { body = await res.json(); } catch (_) { /* no body */ }

  if (!res.ok) {
    throw new Error(body?.message || `Request failed (${res.status})`);
  }
  return body;
}

const money = (n) =>
  Number(n).toLocaleString("en-IN", { style: "currency", currency: "INR" });

// ---------- customers ----------
$("customerForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const data = formToObject(e.target);
  // send empty optional fields as null so validation doesn't reject them
  data.email = data.email || null;
  data.phone = data.phone || null;
  try {
    const c = await api("/api/customers", { method: "POST", body: JSON.stringify(data) });
    $("customerResult").textContent = JSON.stringify(c, null, 2);
    toast(`Customer created (ID ${c.customerId})`);
    e.target.reset();
  } catch (err) { toast(err.message, "error"); }
});

$("customerLookupForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const { customerId } = formToObject(e.target);
  try {
    const c = await api(`/api/customers/${encodeURIComponent(customerId)}`);
    $("customerResult").textContent = JSON.stringify(c, null, 2);
  } catch (err) { toast(err.message, "error"); }
});

// ---------- accounts ----------
function renderAccounts(accounts) {
  const list = Array.isArray(accounts) ? accounts : [accounts];
  $("accountResult").innerHTML = list.length
    ? list.map((a) => `
        <div class="account-card">
          <div>
            <strong>${a.accountId}</strong>
            <span class="badge ${a.status}">${a.status}</span><br />
            <small>${a.customerName} (customer #${a.customerId})</small>
          </div>
          <div class="balance">${money(a.balance)}</div>
        </div>`).join("")
    : "<p>No accounts found.</p>";
}

$("accountForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const d = formToObject(e.target);
  const body = {
    accountId: d.accountId.trim(),
    customerId: Number(d.customerId),
    initialBalance: d.initialBalance,
  };
  try {
    const a = await api("/api/accounts", { method: "POST", body: JSON.stringify(body) });
    renderAccounts(a);
    toast(`Account ${a.accountId} created`);
    e.target.reset();
  } catch (err) { toast(err.message, "error"); }
});

$("accountLookupForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const { accountId } = formToObject(e.target);
  try {
    renderAccounts(await api(`/api/accounts/${encodeURIComponent(accountId.trim())}`));
  } catch (err) { toast(err.message, "error"); }
});

$("customerAccountsForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const { customerId } = formToObject(e.target);
  try {
    renderAccounts(await api(`/api/accounts/customer/${encodeURIComponent(customerId)}`));
  } catch (err) { toast(err.message, "error"); }
});

// ---------- transactions ----------
const ENDPOINTS = {
  DEPOSIT: "/api/transactions/deposit",
  WITHDRAWAL: "/api/transactions/withdrawal",
  TRANSFER: "/api/transactions/transfer",
};

function newTxnId() {
  return "TXN-" + Date.now() + "-" + Math.floor(Math.random() * 1000);
}

// Show only the account fields that make sense for the chosen type
function updateTxnFields() {
  const type = $("txnType").value;
  const src = $("sourceAccount");
  const dst = $("destinationAccount");
  src.disabled = type === "DEPOSIT";
  dst.disabled = type === "WITHDRAWAL";
  if (src.disabled) src.value = "";
  if (dst.disabled) dst.value = "";
  src.required = type !== "DEPOSIT";
  dst.required = type !== "WITHDRAWAL";
}

$("txnType").addEventListener("change", updateTxnFields);
$("newIdBtn").addEventListener("click", () => ($("txnId").value = newTxnId()));

function addHistoryRow(time, id, type, amount, ok, text) {
  const tr = document.createElement("tr");
  tr.innerHTML = `
    <td>${time}</td><td>${id}</td><td>${type}</td>
    <td>${money(amount)}</td>
    <td class="${ok ? "ok" : "bad"}">${ok ? "✔" : "✘"} ${text}</td>`;
  $("historyTable").querySelector("tbody").prepend(tr);
}

$("txnForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const d = formToObject(e.target);
  const body = {
    transactionId: d.transactionId.trim(),
    type: d.type,
    amount: d.amount,
    sourceAccount: d.sourceAccount?.trim() || null,
    destinationAccount: d.destinationAccount?.trim() || null,
  };
  const time = new Date().toLocaleTimeString();

  try {
    const r = await api(ENDPOINTS[d.type], { method: "POST", body: JSON.stringify(body) });
    $("txnResult").textContent = JSON.stringify(r, null, 2);
    toast(r.message);
    addHistoryRow(time, body.transactionId, d.type, d.amount, true, r.message);
    $("txnId").value = newTxnId(); // fresh ID for the next transaction
  } catch (err) {
    $("txnResult").textContent = err.message;
    toast(err.message, "error");
    addHistoryRow(time, body.transactionId, d.type, d.amount, false, err.message);
  }
});

// ---------- init ----------
$("txnId").value = newTxnId();
updateTxnFields();