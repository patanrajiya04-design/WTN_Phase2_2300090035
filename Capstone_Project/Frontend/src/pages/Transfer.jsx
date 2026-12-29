import { useRef, useState } from "react";
import { api, rupees } from "../api.js";
import { useLoad } from "../useLoad.js";
import Notice from "../components/Notice.jsx";

export default function Transfer() {
  const accounts = useLoad("/accounts");
  const beneficiaries = useLoad("/beneficiaries");
  const [form, setForm] = useState({ fromAccount: "", toAccount: "", amount: "", remark: "" });
  const [error, setError] = useState("");
  const [receipt, setReceipt] = useState(null);
  const [busy, setBusy] = useState(false);
  // the same request id is sent again on a retry, so the money can never move twice
  const requestId = useRef(crypto.randomUUID());

  const active = accounts.data.filter((a) => a.status === "ACTIVE");
  const from = form.fromAccount || active[0]?.accountNumber || "";

  const change = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value });
    requestId.current = crypto.randomUUID(); // a changed form is a new transfer
  };

  async function send(event) {
    event.preventDefault();
    setError("");
    setReceipt(null);
    setBusy(true);
    try {
      const result = await api("/transfers", {
        method: "POST",
        body: { ...form, fromAccount: from, amount: Number(form.amount), requestId: requestId.current },
      });
      setReceipt(result);
      setForm({ ...form, amount: "", remark: "" });
      requestId.current = crypto.randomUUID();
      accounts.reload();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <h1>Transfer money</h1>
      <Notice error={error || accounts.error} />
      {receipt && (
        <section className="card receipt" role="status">
          <span className="seal" aria-hidden="true">✓</span>
          <h2>Transfer successful</h2>
          <p>{rupees(receipt.amount)} sent to account {receipt.toAccount}</p>
          <p>Reference number <strong>{receipt.reference}</strong></p>
        </section>
      )}
      <form className="card" onSubmit={send}>
        <label>From account
          <select name="fromAccount" value={from} onChange={change} required>
            {active.map((a) => (
              <option key={a.accountNumber} value={a.accountNumber}>
                {a.type} {a.accountNumber}: {rupees(a.balance)}
              </option>
            ))}
          </select>
        </label>
        <label>Saved beneficiary
          <select name="toAccount" value={form.toAccount} onChange={change}>
            <option value="">Type the number below</option>
            {beneficiaries.data.map((b) => (
              <option key={b.id} value={b.accountNumber}>{b.nickname} ({b.accountNumber})</option>
            ))}
          </select>
        </label>
        <label>To account number
          <input name="toAccount" value={form.toAccount} onChange={change} pattern="\d{12}" required />
        </label>
        <label>Amount (₹)
          <input name="amount" type="number" min="1" max="200000" step="0.01" value={form.amount} onChange={change} required />
        </label>
        <label>Remark<input name="remark" maxLength="100" value={form.remark} onChange={change} /></label>
        <button disabled={busy || !from}>{busy ? "Sending…" : "Send money"}</button>
      </form>
    </>
  );
}
