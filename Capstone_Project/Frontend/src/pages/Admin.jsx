import { useState } from "react";
import { api, rupees, when } from "../api.js";
import { useLoad } from "../useLoad.js";
import Notice from "../components/Notice.jsx";
import Table from "../components/Table.jsx";

export default function Admin() {
  const summary = useLoad("/accounts/admin/summary", null);
  const report = useLoad("/transactions/admin/report");
  const accounts = useLoad("/accounts/admin/all");
  const customers = useLoad("/customers");
  const transfers = useLoad("/transfers/admin/all");
  const [problem, setProblem] = useState("");

  async function setStatus(number, status) {
    setProblem("");
    try {
      await api(`/accounts/${number}/status`, { method: "PUT", body: { status } });
      accounts.reload();
      summary.reload();
    } catch (e) {
      setProblem(e.message);
    }
  }

  const s = summary.data;
  return (
    <>
      <h1>Admin dashboard</h1>
      <Notice error={problem || summary.error || report.error || accounts.error || customers.error || transfers.error} />
      {s && (
        <div className="grid">
          {[["Customers", customers.data.length], ["Accounts", s.accounts], ["Frozen", s.frozen],
            ["Total deposits held", rupees(s.totalBalance)]].map(([label, value]) => (
            <section className="card" key={label}>
              <p className="muted">{label}</p>
              <p className="balance">{value}</p>
            </section>
          ))}
        </div>
      )}
      <h2>Transaction report</h2>
      <Table head={["Type", "Count", "Total"]} rows={report.data.map((r) => ({
        key: r.type, cells: [r.type === "TRANSFER_OUT" ? "TRANSFER" : r.type, r.count, rupees(r.total)],
      }))} />
      <h2>Accounts</h2>
      <Table head={["Account", "Owner", "Type", "Balance", "Status", ""]} rows={accounts.data.map((a) => ({
        key: a.accountNumber,
        cells: [a.accountNumber, a.ownerName, a.type, rupees(a.balance), a.status,
          a.status !== "CLOSED" && (
            <button className="link" onClick={() => setStatus(a.accountNumber, a.status === "ACTIVE" ? "FROZEN" : "ACTIVE")}>
              {a.status === "ACTIVE" ? "Freeze" : "Unfreeze"}
            </button>
          )],
      }))} />
      <h2>Customers</h2>
      <Table head={["Id", "Name", "Email", "Phone"]} rows={customers.data.map((c) => ({
        key: c.id, cells: [c.id, c.fullName, c.email, c.phone],
      }))} />
      <h2>Fund transfers</h2>
      <Table head={["Date", "Reference", "From", "To", "Amount", "Status"]} rows={transfers.data.map((t) => ({
        key: t.reference,
        cells: [when(t.createdAt), t.reference, t.fromAccount, t.toAccount, rupees(t.amount),
          t.status + (t.failureReason ? ": " + t.failureReason : "")],
      }))} />
    </>
  );
}
