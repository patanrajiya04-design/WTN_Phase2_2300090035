import { useState } from "react";
import { api, rupees } from "../api.js";
import { useLoad } from "../useLoad.js";
import Notice from "../components/Notice.jsx";

export default function Accounts() {
  const { data: accounts, error, reload } = useLoad("/accounts");
  const [message, setMessage] = useState({});

  async function run(action, success) {
    setMessage({});
    try {
      await action();
      setMessage({ success });
      await reload();
    } catch (e) {
      setMessage({ error: e.message });
    }
  }

  function openAccount(event) {
    event.preventDefault();
    const type = new FormData(event.target).get("type");
    run(() => api("/accounts", { method: "POST", body: { type } }), "Account opened.");
  }

  function money(event) {
    event.preventDefault();
    const form = event.target;
    const { number, amount, action } = Object.fromEntries(new FormData(form, event.nativeEvent.submitter));
    run(async () => {
      await api(`/accounts/${number}/${action}`, { method: "POST", body: { amount: Number(amount) } });
      form.reset();
    }, `${action === "deposit" ? "Deposited" : "Withdrew"} ${rupees(amount)}.`);
  }

  const close = (number) =>
    run(() => api(`/accounts/${number}/status`, { method: "PUT", body: { status: "CLOSED" } }), "Account closed.");

  return (
    <>
      <h1>My accounts</h1>
      <Notice error={message.error || error} success={message.success} />
      <div className="grid">
        {accounts.map((a) => (
          <section className="card" key={a.accountNumber}>
            <h2>{a.type} <span className="badge">{a.status}</span></h2>
            <p className="muted">A/c {a.accountNumber}</p>
            <p className="balance">{rupees(a.balance)}</p>
            {a.status === "ACTIVE" && (
              <form className="row" onSubmit={money}>
                <input type="hidden" name="number" value={a.accountNumber} />
                <input name="amount" type="number" min="1" step="0.01" placeholder="Amount" required
                  aria-label={"Amount for " + a.accountNumber} />
                <button name="action" value="deposit">Deposit</button>
                <button name="action" value="withdraw" className="secondary">Withdraw</button>
              </form>
            )}
            {a.status === "ACTIVE" && a.balance === 0 && (
              <button className="link" onClick={() => close(a.accountNumber)}>Close account</button>
            )}
          </section>
        ))}
      </div>
      <form className="card row" onSubmit={openAccount}>
        <label>New account
          <select name="type">
            <option value="SAVINGS">Savings</option>
            <option value="CURRENT">Current</option>
          </select>
        </label>
        <button>Open account</button>
      </form>
    </>
  );
}
