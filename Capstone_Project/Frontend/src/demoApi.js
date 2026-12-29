// DEMO ONLY. Used by the public GitHub Pages build (VITE_DEMO=true), where there is no server.
// It imitates the backend inside the browser with made-up data. The real app never loads this file.
const KEY = "bank-demo-data";
const now = () => new Date().toISOString();
const code = (prefix) => prefix + crypto.randomUUID().replaceAll("-", "").slice(0, 12).toUpperCase();

function seed() {
  const data = {
    users: [
      { id: 1, username: "admin", role: "ADMIN" },
      { id: 2, username: "asha", role: "CUSTOMER" },
      { id: 3, username: "ravi", role: "CUSTOMER" },
    ],
    customers: [
      { id: 2, fullName: "Asha Demo", email: "asha@example.com", phone: "9000000001", address: "Vijayawada" },
      { id: 3, fullName: "Ravi Demo", email: "ravi@example.com", phone: "9000000002", address: "Guntur" },
    ],
    accounts: [
      { accountNumber: "100000000001", customerId: 2, ownerName: "asha", type: "SAVINGS", status: "ACTIVE", balance: 25000 },
      { accountNumber: "100000000002", customerId: 3, ownerName: "ravi", type: "SAVINGS", status: "ACTIVE", balance: 8000 },
    ],
    beneficiaries: [{ id: 1, customerId: 2, nickname: "Ravi", accountNumber: "100000000002", holderName: "ravi" }],
    transactions: [],
    transfers: [],
    notifications: [],
    nextId: 10,
  };
  entry(data, data.accounts[0], "DEPOSIT", 25000, code("DEP"), null);
  entry(data, data.accounts[1], "DEPOSIT", 8000, code("DEP"), null);
  return data;
}

const load = () => JSON.parse(sessionStorage.getItem(KEY) || "null") || seed();

function fail(message) {
  throw new Error(message);
}

function entry(data, account, type, amount, reference, counterparty) {
  data.transactions.unshift({
    id: data.nextId++, reference, accountNumber: account.accountNumber, customerId: account.customerId,
    type, amount, balanceAfter: account.balance, counterparty, time: now(),
  });
  const what = { DEPOSIT: "deposited to", WITHDRAWAL: "withdrawn from", TRANSFER_OUT: "sent from", TRANSFER_IN: "received in" }[type];
  data.notifications.unshift({
    id: data.nextId++, customerId: account.customerId, createdAt: now(),
    message: `₹${amount.toFixed(2)} ${what} XXXX${account.accountNumber.slice(-4)}. Ref ${reference}`,
  });
}

function positive(amount) {
  if (!(amount >= 1)) fail("amount: must be at least 1");
  return Math.round(amount * 100) / 100;
}

function money(value) {
  return Math.round(value * 100) / 100;
}

function handle(data, path, method, body, me) {
  const [route, query] = path.split("?");
  const [area, a, b] = route.split("/").filter(Boolean);

  if (area === "auth") {
    const name = String(body.username).trim().toLowerCase();
    let user = data.users.find((u) => u.username === name);
    if (a === "register") {
      if (user) fail("Username is already taken");
      user = { id: data.nextId++, username: name, role: "CUSTOMER" };
      data.users.push(user); // the password is never stored in the demo
      data.customers.push({ id: user.id, fullName: body.fullName, email: body.email, phone: body.phone });
      data.notifications.unshift({ id: data.nextId++, customerId: user.id, createdAt: now(), message: `Welcome ${body.fullName}!` });
    }
    if (!user) fail("No such demo user. Use a demo button or register.");
    return { token: "demo", username: user.username, role: user.role, userId: user.id };
  }

  if (!me) fail("Please sign in");
  const admin = me.role === "ADMIN";
  const id = me.userId;
  const mine = (list) => list.filter((x) => x.customerId === id);
  const needAdmin = () => admin || fail("Only the bank can do that");
  const account = (number) => data.accounts.find((x) => x.accountNumber === number) || fail(`Account ${number} not found`);
  const active = (x) => x.status === "ACTIVE" || fail(`Account ${x.accountNumber} is ${x.status.toLowerCase()}`);

  if (area === "accounts") {
    if (a === "admin") {
      needAdmin();
      if (b === "all") return data.accounts;
      const count = (status) => data.accounts.filter((x) => x.status === status).length;
      return {
        accounts: data.accounts.length, active: count("ACTIVE"), frozen: count("FROZEN"), closed: count("CLOSED"),
        totalBalance: money(data.accounts.reduce((sum, x) => sum + x.balance, 0)),
      };
    }
    if (!a) {
      if (method !== "POST") return mine(data.accounts);
      const opened = { accountNumber: String(100000000000 + data.nextId++), customerId: id, ownerName: me.username, type: body.type, status: "ACTIVE", balance: 0 };
      data.accounts.push(opened);
      return opened;
    }
    const target = account(a);
    if (b === "status") {
      if (!admin && !(target.customerId === id && body.status === "CLOSED" && target.balance === 0)) fail("Only the bank can do that");
      target.status = body.status;
      return target;
    }
    if (!admin && target.customerId !== id) fail(`Account ${a} not found`);
    if (b === "deposit" || b === "withdraw") {
      active(target);
      const amount = positive(body.amount);
      if (b === "withdraw" && amount > target.balance) fail("Insufficient balance");
      target.balance = money(target.balance + (b === "deposit" ? amount : -amount));
      entry(data, target, b === "deposit" ? "DEPOSIT" : "WITHDRAWAL", amount, code(b === "deposit" ? "DEP" : "WDL"), null);
    }
    return target;
  }

  if (area === "transfers") {
    if (a === "admin") return needAdmin() && data.transfers;
    if (method !== "POST") return mine(data.transfers);
    const repeated = mine(data.transfers).find((t) => t.requestId === body.requestId);
    if (repeated) return repeated;
    const from = account(body.fromAccount);
    const to = account(body.toAccount);
    if (from === to) fail("Choose two different accounts");
    if (from.customerId !== id) fail("You can only send money from your own account");
    active(from);
    active(to);
    const amount = positive(body.amount);
    if (amount > from.balance) fail("Insufficient balance");
    from.balance = money(from.balance - amount);
    to.balance = money(to.balance + amount);
    const reference = code("TXN");
    entry(data, from, "TRANSFER_OUT", amount, reference, to.accountNumber);
    entry(data, to, "TRANSFER_IN", amount, reference, from.accountNumber);
    const transfer = { reference, customerId: id, requestId: body.requestId, fromAccount: from.accountNumber, toAccount: to.accountNumber, amount, status: "SUCCESS", createdAt: now() };
    data.transfers.unshift(transfer);
    return transfer;
  }

  if (area === "transactions") {
    if (a === "admin") {
      needAdmin();
      return ["DEPOSIT", "WITHDRAWAL", "TRANSFER_OUT"].map((type) => {
        const of = data.transactions.filter((t) => t.type === type);
        return { type, count: of.length, total: money(of.reduce((sum, t) => sum + t.amount, 0)) };
      });
    }
    const number = new URLSearchParams(query).get("accountNumber");
    return mine(data.transactions).filter((t) => !number || t.accountNumber === number);
  }

  if (area === "beneficiaries") {
    if (!a && method !== "POST") return mine(data.beneficiaries);
    if (!a) {
      if (mine(data.beneficiaries).some((x) => x.accountNumber === body.accountNumber)) fail("That account is already a beneficiary");
      const added = { id: data.nextId++, customerId: id, nickname: body.nickname, accountNumber: body.accountNumber, holderName: account(body.accountNumber).ownerName };
      data.beneficiaries.push(added);
      return added;
    }
    const found = mine(data.beneficiaries).find((x) => x.id === Number(a)) || fail("Beneficiary not found");
    if (method === "DELETE") data.beneficiaries.splice(data.beneficiaries.indexOf(found), 1);
    else found.nickname = body.nickname;
    return found;
  }

  if (area === "customers") {
    if (!a) return needAdmin() && data.customers;
    const profile = data.customers.find((c) => c.id === id);
    if (method === "PUT") Object.assign(profile, body);
    return profile;
  }

  if (area === "notifications") return mine(data.notifications);
  return fail("Not available in the demo");
}

export async function demoApi(path, { method = "GET", body } = {}, user) {
  const data = load();
  const result = handle(data, path, method, body, user);
  sessionStorage.setItem(KEY, JSON.stringify(data)); // saved only when nothing failed
  return structuredClone(result);
}
